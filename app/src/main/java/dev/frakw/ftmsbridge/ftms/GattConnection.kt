package dev.frakw.ftmsbridge.ftms

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattConnectionSettings
import android.content.Context
import android.os.Build
import java.util.UUID

/** Descriptor that switches the notifications of a characteristic on. */
internal val CCCD: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

@SuppressLint("MissingPermission")
@Suppress("DEPRECATION")
internal fun BluetoothDevice.connectLowEnergy(context: Context, callback: BluetoothGattCallback): BluetoothGatt? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
    val settings =
        BluetoothGattConnectionSettings.Builder()
            .setAutoConnectEnabled(false)
            .setTransport(BluetoothDevice.TRANSPORT_LE)
            .build()
    connectGatt(settings, context.mainExecutor, callback)
} else {
    connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE)
}
