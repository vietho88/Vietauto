package net.prototux.aare.launch

class DisplayPolicyTest {
    @org.junit.Test fun measuredGroups() {
        check(!independentGroup(0, 0))
        check(!independentGroup(null, 0))
        check(!independentGroup(7, null))
        check(independentGroup(7, 0))
    }

    @org.junit.Test fun wakeOnlyVerifiedIndependentScreen() {
        check(canWakePane(8, 3, 0, true, true, true))
        check(!canWakePane(0, 3, 0, true, true, true))
        check(!canWakePane(8, 3, 3, true, true, true))
        check(!canWakePane(8, null, 0, true, true, true))
        check(!canWakePane(8, 3, null, true, true, true))
        check(!canWakePane(8, 0, 1, true, true, true))
        check(!canWakePane(8, 3, 0, false, true, true))
        check(!canWakePane(8, 3, 0, true, false, true))
        check(!canWakePane(8, 3, 0, true, true, false))
    }

    @org.junit.Test fun recoverOnlyAnOptedInStalledOutputOnce() {
        check(shouldRetryDisplay(true,true,true,false,true))
        check(shouldRetryDisplay(true,true,true,true,false))
        check(!shouldRetryDisplay(true,true,true,true,true))
        check(!shouldRetryDisplay(false,true,true,false,false))
        check(!shouldRetryDisplay(true,false,true,false,false))
        check(!shouldRetryDisplay(true,true,false,false,false))
    }
}
