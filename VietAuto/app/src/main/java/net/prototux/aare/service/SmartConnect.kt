package net.prototux.aare.service

/** Only choose among connected, bonded Android Auto head units. Successful handshakes
 * are stored oldest first. Never let a stale or blocked address trigger a connection. */
internal fun preferredCar(connected: List<String>, history: Collection<String>, allowed: (String) -> Boolean): String? {
    val eligible = connected.filter(allowed)
    for (remembered in history.toList().asReversed()) {
        eligible.firstOrNull { it.equals(remembered, ignoreCase = true) }?.let { return it }
    }
    return eligible.firstOrNull()
}
