package net.prototux.aare.launch

internal fun shouldRetryDisplay(retry: Boolean, keep: Boolean, valid: Boolean, on: Boolean, held: Boolean) =
    retry && keep && valid && (!on || !held)

// Only an explicitly enabled, live, non-default screen in a verified independent power group.
internal fun canWakePane(id: Int, group: Int?, phoneGroup: Int?, optedIn: Boolean, valid: Boolean,
                        asleep: Boolean): Boolean =
    optedIn && valid && asleep && id > 0 && independentGroup(group, phoneGroup)

internal fun independentGroup(group: Int?, phoneGroup: Int?) =
    group != null && group > 0 && phoneGroup != null && phoneGroup >= 0 && group != phoneGroup

// Locally administered identifier reserved for this app's streaming endpoint.
internal const val STREAMING_ENDPOINT = "02:56:49:45:54:06"

internal fun streamingAssociationId(output: String, user: Int): Int? {
    val lines = output.lineSequence().filter { it.isNotBlank() && !it.trim().matches(Regex("Max ID: [0-9]+")) }.toList()
    check(lines.all { it.trim().startsWith("Association{") && it.trim().endsWith("}") })
    val matching = lines.filter { "mDeviceMacAddress=$STREAMING_ENDPOINT," in it }
    if (matching.isEmpty()) return null
    return matching.map { line ->
        check("mUserId=$user," in line && "mPackageName='com.android.shell'," in line &&
            "mDeviceProfile='android.app.role.COMPANION_DEVICE_APP_STREAMING'," in line &&
            "mSelfManaged=true," in line && "mPending=false," in line && "mRevoked=false," in line)
        line.substringAfter("mId=").substringBefore(',').toInt().also { check(it > 0) }
    }.minOrNull()
}
