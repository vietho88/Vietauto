package net.prototux.aare.display

internal fun allowShade(connected: Boolean, enabled: Boolean, mirroring: Boolean, permission: Boolean,
                        awake: Boolean, locked: Boolean) =
    connected && enabled && !mirroring && permission && awake && !locked

internal fun rearmSeconds(value: Int) = if (value == 30) 30 else 15
