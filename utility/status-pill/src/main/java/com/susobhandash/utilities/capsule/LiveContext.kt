package com.susobhandash.utilities.capsule

enum class LiveType(val label: String) {
    NAVIGATION("Navigation"), RIDE("Ride"), DELIVERY("Delivery"), TRANSFER("Transfer"),
    AUDIO("Bluetooth audio"), CHARGE("Charging"), OTHER("Live update")
}

enum class Maneuver { LEFT, RIGHT, U_TURN, STRAIGHT, UNKNOWN }

data class LiveInfo(
    val type: LiveType,
    val metric: String? = null,
    val turn: Maneuver = Maneuver.UNKNOWN,
    val imminent: Boolean = false
)

internal object LiveContext {
    private val rides = setOf("com.ubercab", "com.olacabs.customer", "com.rapido.passenger")
    private val distance = Regex("""(?i)\b(\d+(?:[.,]\d+)?)\s*(km|m|mi|ft|yd|metres?|meters?)\b""")
    private val time = Regex("""(?i)\b\d+\s*(?:min(?:ute)?s?|hr?s?|secs?)\b""")
    private val battery = Regex("""(?<!\d)(?:100|[1-9]?\d)\s*%""")
    private val headset = Regex("""(?i)\b(?:earbuds?|headphones?|headset|pixel buds|galaxy buds|airpods)\b""")
    private val left = Regex("""(?i)\b(?:turn|keep|bear|slight|sharp|exit|take a)\s+left\b""")
    private val right = Regex("""(?i)\b(?:turn|keep|bear|slight|sharp|exit|take a)\s+right\b""")
    private val uTurn = Regex("""(?i)\bu[- ]?turn\b""")
    private val straight = Regex("""(?i)\b(?:continue straight|go straight|head straight)\b""")
    private val transfer = Regex("""(?i)\b(?:downloading|uploading|transferring|copying|sending files?)\b""")

    fun resolve(
        pkg: String, text: String, critical: String?, navigation: Boolean, delivery: Boolean,
        progress: Boolean, fraction: Float?, ongoing: Boolean, promoted: Boolean
    ): LiveInfo? {
        val hint = critical?.trim()?.takeIf { it.isNotEmpty() }
        if (navigation && ongoing) {
            val match = distance.find(hint.orEmpty()) ?: distance.find(text)
            val amount = match?.groupValues?.get(1)?.replace(',', '.')?.toDoubleOrNull()
            val metres = amount?.times(when (match!!.groupValues[2].lowercase()) {
                "km" -> 1000.0
                "mi" -> 1609.344
                "ft" -> 0.3048
                "yd" -> 0.9144
                else -> 1.0
            })
            val turn = when {
                uTurn.containsMatchIn(text) -> Maneuver.U_TURN
                left.containsMatchIn(text) -> Maneuver.LEFT
                right.containsMatchIn(text) -> Maneuver.RIGHT
                straight.containsMatchIn(text) -> Maneuver.STRAIGHT
                else -> Maneuver.UNKNOWN
            }
            val value = match?.value?.replace(Regex("(?i)metres?|meters?"), "m")?.replace(" ", "")
            return LiveInfo(LiveType.NAVIGATION, value ?: hint, turn,
                turn != Maneuver.UNKNOWN && metres != null && metres <= 150)
        }
        if (delivery) return LiveInfo(if (pkg in rides) LiveType.RIDE else LiveType.DELIVERY,
            hint ?: time.find(text)?.value?.replace(" ", ""))
        if (ongoing && headset.containsMatchIn(text) && battery.containsMatchIn(text)) {
            return LiveInfo(LiveType.AUDIO, battery.findAll(text).map { it.value }.singleOrNull())
        }
        if (progress && (!promoted || transfer.containsMatchIn(text))) {
            return LiveInfo(LiveType.TRANSFER, fraction?.let { "${(it * 100).toInt().coerceIn(0, 100)}%" } ?: hint)
        }
        return if (promoted || progress) LiveInfo(LiveType.OTHER, hint) else null
    }
}
