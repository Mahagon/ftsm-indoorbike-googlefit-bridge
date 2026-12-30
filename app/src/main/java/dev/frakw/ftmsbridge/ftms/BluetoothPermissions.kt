package dev.frakw.ftmsbridge.ftms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/** Android throws a SecurityException for any Bluetooth work without these. */
internal val BLUETOOTH_PERMISSIONS = listOf(
    Manifest.permission.BLUETOOTH_SCAN,
    Manifest.permission.BLUETOOTH_CONNECT,
)

internal fun Context.hasBluetoothPermissions(): Boolean = BLUETOOTH_PERMISSIONS.all {
    ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
}
