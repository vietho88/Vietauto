package net.prototux.aare.launch

internal fun shouldRetryDisplay(retry: Boolean, keep: Boolean, valid: Boolean, on: Boolean, held: Boolean) =
    retry && keep && valid && (!on || !held)
