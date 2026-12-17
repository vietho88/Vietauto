package net.prototux.aare.display

class ShadePolicyTest {
    @org.junit.Test fun delayAfterDoubleTapDefaultsToFifteenSeconds() {
        check(rearmSeconds(15) == 15)
        check(rearmSeconds(30) == 30)
        check(rearmSeconds(-1) == 15)
    }

    @org.junit.Test fun onlyShadeAnUnlockedPhoneInAnOptedInNonMirrorSession() {
        for (bits in 0..63) {
            fun flag(mask: Int) = bits and mask != 0
            check(allowShade(flag(1), flag(2), flag(4), flag(8), flag(16), flag(32)) == (bits == 27))
        }
    }
}
