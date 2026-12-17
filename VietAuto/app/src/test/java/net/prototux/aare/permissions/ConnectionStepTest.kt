package net.prototux.aare.permissions

class ConnectionStepTest {
    @org.junit.Test fun resumeAtFirstMissingStep() {
        check(connectionStep(false, true, true) == 1)
        check(connectionStep(true, false, false) == 2)
        check(connectionStep(true, true, false) == 3)
        check(connectionStep(true, true, true) == 4)
    }
}
