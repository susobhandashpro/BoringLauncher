package com.susobhandash.boringlink.data.discovery

import android.content.Context
import android.net.Network
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.susobhandash.utilities.link.LinkContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

data class DiscoveredLanPeer(
    val deviceId: String,
    val name: String,
    val host: String,
    val port: Int,
    val serviceName: String
)

/**
 * Local mDNS (_boringlink._tcp.) advertisement and discovery using Android 14+ NsdManager callbacks.
 */
class NsdDiscoveryManager(
    context: Context,
    private val localDeviceId: String
) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(NsdManager::class.java)
    private val wifiManager = appContext.getSystemService(WifiManager::class.java)
    private val executor = Executors.newSingleThreadExecutor()

    private var multicastLock: WifiManager.MulticastLock? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val serviceInfoCallbacks = ConcurrentHashMap<String, NsdManager.ServiceInfoCallback>()

    private val _discoveredPeers = MutableStateFlow<Map<String, DiscoveredLanPeer>>(emptyMap())
    val discoveredPeers: StateFlow<Map<String, DiscoveredLanPeer>> = _discoveredPeers.asStateFlow()

    @Synchronized
    fun start(deviceName: String, port: Int) {
        stop()
        val mgr = nsdManager ?: return
        runCatching {
            val lock = wifiManager?.createMulticastLock("BoringLinkMdns")?.apply {
                setReferenceCounted(false)
                acquire()
            }
            multicastLock = lock
        }

        val info = NsdServiceInfo().apply {
            serviceName = "BoringLink-${localDeviceId.take(8)}"
            serviceType = LinkContract.SERVICE_TYPE_MDNS
            setPort(port)
            setAttribute("v", LinkContract.PROTOCOL_VERSION.toString())
            setAttribute("id", localDeviceId)
            setAttribute("name", deviceName.take(40))
        }

        val regListener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = regListener
        runCatching {
            mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, executor, regListener)
        }

        val discListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit
            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                val svcName = serviceInfo.serviceName ?: return
                if (serviceInfoCallbacks.containsKey(svcName)) return
                val cb = object : NsdManager.ServiceInfoCallback {
                    override fun onServiceInfoCallbackRegistrationFailed(errorCode: Int) {
                        serviceInfoCallbacks.remove(svcName)
                    }

                    override fun onServiceUpdated(resolved: NsdServiceInfo) {
                        val attrs = resolved.attributes
                        val id = attrs["id"]?.let { String(it, StandardCharsets.UTF_8) } ?: return
                        if (id == localDeviceId) return
                        val peerName = attrs["name"]?.let { String(it, StandardCharsets.UTF_8) }
                            ?.takeIf { it.isNotBlank() } ?: svcName
                        val host = resolved.hostAddresses.firstOrNull()?.hostAddress ?: return
                        val peerPort = resolved.port.takeIf { it in 1024..65535 } ?: return
                        _discoveredPeers.value = _discoveredPeers.value + (
                            id to DiscoveredLanPeer(
                                deviceId = id,
                                name = peerName,
                                host = host,
                                port = peerPort,
                                serviceName = svcName
                            )
                        )
                    }

                    override fun onServiceLost() {
                        removeByServiceName(svcName)
                    }

                    override fun onServiceInfoCallbackUnregistered() {
                        serviceInfoCallbacks.remove(svcName)
                    }
                }
                serviceInfoCallbacks[svcName] = cb
                runCatching {
                    mgr.registerServiceInfoCallback(serviceInfo, executor, cb)
                }.onFailure {
                    serviceInfoCallbacks.remove(svcName)
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                val svcName = serviceInfo.serviceName ?: return
                serviceInfoCallbacks.remove(svcName)?.let { cb ->
                    runCatching { mgr.unregisterServiceInfoCallback(cb) }
                }
                removeByServiceName(svcName)
            }
        }
        discoveryListener = discListener
        runCatching {
            mgr.discoverServices(
                LinkContract.SERVICE_TYPE_MDNS,
                NsdManager.PROTOCOL_DNS_SD,
                null as Network?,
                executor,
                discListener
            )
        }
    }

    @Synchronized
    fun stop() {
        val mgr = nsdManager
        if (mgr != null) {
            registrationListener?.let { listener ->
                runCatching { mgr.unregisterService(listener) }
            }
            discoveryListener?.let { listener ->
                runCatching { mgr.stopServiceDiscovery(listener) }
            }
            serviceInfoCallbacks.values.forEach { cb ->
                runCatching { mgr.unregisterServiceInfoCallback(cb) }
            }
        }
        registrationListener = null
        discoveryListener = null
        serviceInfoCallbacks.clear()
        _discoveredPeers.value = emptyMap()
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
    }

    private fun removeByServiceName(svcName: String) {
        val current = _discoveredPeers.value
        val filtered = current.filterValues { it.serviceName != svcName }
        if (filtered.size != current.size) {
            _discoveredPeers.value = filtered
        }
    }
}
