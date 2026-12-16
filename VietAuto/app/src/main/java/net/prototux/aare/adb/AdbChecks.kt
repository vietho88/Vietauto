package net.prototux.aare.adb

import android.content.Context
import net.prototux.aare.audio.IShellAudio
import net.prototux.aare.audio.SuAudioMain
import net.prototux.aare.car.IShellBluetooth
import net.prototux.aare.launch.ILaunchHost
import net.prototux.aare.launch.LaunchMain
import net.prototux.aare.privileged.HelperBinding
import net.prototux.aare.setup.IShellSetup
import net.prototux.aare.transport.wireless.IShellWifi

internal fun wifiTransport(context: Context) = AdbHelperTransport(context,
    AdbWifiMain::class.java.name, AdbWifiMain.ACTION, IShellWifi.Stub::asInterface)

internal fun bluetoothTransport(context: Context) = AdbHelperTransport(context,
    AdbBluetoothMain::class.java.name, AdbBluetoothMain.ACTION, IShellBluetooth.Stub::asInterface)

// Exercise the real process and Binder handoff, without changing any settings or starting capture.
internal fun checkHelper(context: Context, helper: AdbHelper): Boolean {
    val transport = when (helper) {
        AdbHelper.LAUNCHER -> AdbHelperTransport(context, LaunchMain::class.java.name,
            LaunchMain.ACTION_HOST, ILaunchHost.Stub::asInterface)
        AdbHelper.AUDIO -> AdbHelperTransport(context, SuAudioMain::class.java.name,
            SuAudioMain.ACTION, IShellAudio.Stub::asInterface)
        AdbHelper.SETUP -> AdbHelperTransport(context, AdbSetupMain::class.java.name,
            AdbSetupMain.ACTION, IShellSetup.Stub::asInterface)
        AdbHelper.WIFI -> wifiTransport(context)
        AdbHelper.BLUETOOTH -> bluetoothTransport(context)
    }
    val binding = HelperBinding(transport)
    return try {
        binding.connect(8_000)?.asBinder()?.pingBinder() == true
    } finally {
        binding.release()
    }
}
