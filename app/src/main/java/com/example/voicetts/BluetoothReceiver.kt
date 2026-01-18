package com.example.voicetts

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresPermission

class BluetoothReceiver : BroadcastReceiver() {
    @RequiresPermission(value="android.permission.BLUETOOTH_CONNECT")
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }

        when (action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                Log.d("BluetoothReceiver", "Device connected: ${device?.name}")

                val serviceIntent = Intent(context, BluetoothConnectionService::class.java).apply {
                    putExtra("ACTION", "CONNECTED")
                    putExtra("DEVICE_NAME", device?.name ?: "Unknown")
                }
                context.startForegroundService(serviceIntent)
            }
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                Log.d("BluetoothReceiver", "Device disconnected: ${device?.name}")
                val serviceIntent = Intent(context, BluetoothConnectionService::class.java).apply {
                    putExtra("ACTION", "DISCONNECTED")
                }
                context.startForegroundService(serviceIntent)
            }
        }
    }
}
