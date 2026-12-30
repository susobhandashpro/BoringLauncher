package com.susobhandash.utilities.link

/**
 * Zero-permission IPC contract shared between BoringLauncher (:app) and BoringLink (:boring-link).
 */
object LinkContract {
    const val BORING_LAUNCHER_PACKAGE = "com.susobhandash.boringlauncher"
    const val BORING_LINK_PACKAGE = "com.susobhandash.boringlink"

    const val LINK_SYNC_PERMISSION = "com.susobhandash.boringlauncher.permission.LINK_SYNC"
    const val PROVIDER_AUTHORITY = "com.susobhandash.boringlauncher.link"
    const val BACKUP_URI_STRING = "content://$PROVIDER_AUTHORITY/backup"

    const val METHOD_STATUS = "status"
    const val METHOD_LAST_IMPORT_REPORT = "last_import_report"

    const val EXTRA_AVAILABLE = "available"
    const val EXTRA_SYNC_ENABLED = "syncEnabled"
    const val EXTRA_VERSION_CODE = "versionCode"
    const val EXTRA_VERSION_NAME = "versionName"
    const val EXTRA_REPORT_SUMMARY = "reportSummary"
    const val EXTRA_REPORT_ERROR = "reportError"
    const val EXTRA_REPORT_TIMESTAMP_MS = "reportTimestampMs"

    const val SERVICE_TYPE_MDNS = "_boringlink._tcp."
    const val DEFAULT_PORT = 48155
    const val PROTOCOL_VERSION = 1
    const val MAX_HEADER_BYTES = 1_048_576
    const val MAX_PAIRING_PAYLOAD_BYTES = 16_384
}
