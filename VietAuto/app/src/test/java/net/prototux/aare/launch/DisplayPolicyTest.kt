package net.prototux.aare.launch

class DisplayPolicyTest {
    @org.junit.Test fun recoverOnlyAnOptedInStalledOutputOnce() {
        check(shouldRetryDisplay(true,true,true,false,true))
        check(shouldRetryDisplay(true,true,true,true,false))
        check(!shouldRetryDisplay(true,true,true,true,true))
        check(!shouldRetryDisplay(false,true,true,false,false))
        check(!shouldRetryDisplay(true,false,true,false,false))
        check(!shouldRetryDisplay(true,true,false,false,false))
    }
}
