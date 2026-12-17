package net.prototux.aare.launch

class DisplayPolicyTest {
    @org.junit.Test fun selectsOnlyVietAutoWithVerifiedOwnerAndProfile() {
        val line = "Association{mId=12, mUserId=0, mPackageName='com.android.shell', mDeviceMacAddress=$STREAMING_ENDPOINT, mDeviceProfile='android.app.role.COMPANION_DEVICE_APP_STREAMING', mSelfManaged=true, mRevoked=false, mPending=false, mTrusted=false}"
        val other = line.replace(STREAMING_ENDPOINT, "02:11:22:33:44:55")
        check(streamingAssociationId(other, 0) == null)
        check(streamingAssociationId(listOf("Max ID: 13", other, line.replace("Id=12", "Id=13"), line).joinToString("\n"), 0) == 12)
        check(runCatching { streamingAssociationId(line, 1) }.isFailure)
        check(runCatching { streamingAssociationId(line.replace("com.android.shell", "other"), 0) }.isFailure)
        check(runCatching { streamingAssociationId("invalid", 0) }.isFailure)
    }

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
