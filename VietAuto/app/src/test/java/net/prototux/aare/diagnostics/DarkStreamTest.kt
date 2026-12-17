package net.prototux.aare.diagnostics

class DarkStreamTest {
    @org.junit.Test fun measuresOneEncoderGeneration() {
        val s = ProjectionOffSample(100, 1, 80, 78, false)
        val end = ProjectionOffSample(226, 1, 202, 198, false)
        val report = describeDarkStream(s, end, 4200)
        check("30 fps" in report && "120 ACK" in report && "122 lượt gửi" in report)
        check("fps" !in describeDarkStream(s, end.copy(generation = 2), 4200))
        check("fps" !in describeDarkStream(end, s, 4200))
        check("fps" !in describeDarkStream(s, end, 0))
    }
}
