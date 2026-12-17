package net.prototux.aare.launch

internal fun shouldRetryDisplay(retry: Boolean, keep: Boolean, valid: Boolean, on: Boolean, held: Boolean) =
    retry && keep && valid && (!on || !held)

// Only an explicitly enabled, live, non-default screen in a verified independent power group.
internal fun canWakePane(id: Int, group: Int?, phoneGroup: Int?, optedIn: Boolean, valid: Boolean,
                        asleep: Boolean): Boolean =
    optedIn && valid && asleep && id > 0 && independentGroup(group, phoneGroup)

internal fun independentGroup(group: Int?, phoneGroup: Int?) =
    group != null && group > 0 && phoneGroup != null && phoneGroup >= 0 && group != phoneGroup
