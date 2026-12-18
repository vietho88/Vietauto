package net.prototux.aare.diagnostics

import net.prototux.aare.adb.AdbBridgeState
import net.prototux.aare.adb.AdbHelper
import net.prototux.aare.adb.AdbPhase

internal enum class DiagnosticLevel { READY, ATTENTION, IDLE, UNKNOWN }
internal enum class DiagnosticTarget { ADB, CONNECTION, AUDIO, PERMISSIONS, NOTIFICATIONS, BATTERY, OLED }
internal data class DiagnosticCheck(
    val title: String, val detail: String, val level: DiagnosticLevel,
    val target: DiagnosticTarget,
)
internal data class DiagnosticFacts(
    val bridge: AdbBridgeState,
    val connected: Boolean,
    val findingCar: Boolean,
    val audioCapture: Boolean,
    val notificationAccess: Boolean?,
    val runtimePermissions: Boolean?,
    val overlay: Boolean?,
    val batteryUnrestricted: Boolean?,
    val interactive: Boolean?,
    val sessionError: Boolean,
)

/** A disconnected car is idle. A live ADB transport alone never proves its helpers work. */
internal fun diagnosticChecks(f: DiagnosticFacts): List<DiagnosticCheck> = buildList {
    val connected = f.bridge.phase == AdbPhase.CONNECTED
    add(DiagnosticCheck("Cầu nối ADB", when (f.bridge.phase) {
        AdbPhase.UNPAIRED -> "Chưa có phiên ADB. Mở thiết lập để kiểm tra ghép đôi đã lưu."
        AdbPhase.PAIRED -> "Đã lưu ghép đôi, chưa kết nối. Mở ADB và chọn kết nối lại."
        AdbPhase.PAIRING -> "Đang ghép đôi với điện thoại."
        AdbPhase.CONNECTING -> "Đang kết nối với điện thoại."
        AdbPhase.CONNECTED -> "Phiên ADB đã kết nối. Dịch vụ mở ứng dụng và âm thanh được kiểm tra riêng bên dưới."
    }, if (connected) DiagnosticLevel.READY else DiagnosticLevel.ATTENTION, DiagnosticTarget.ADB))
    for (helper in listOf(AdbHelper.LAUNCHER, AdbHelper.AUDIO)) {
        val ready = connected && helper in f.bridge.helpers
        val checked = connected && helper in f.bridge.checked
        add(DiagnosticCheck(helper.label, when {
            ready -> "Dịch vụ ADB đã xác minh và sẵn sàng."
            checked -> "Dịch vụ chưa sẵn sàng. Thử kết nối lại ADB rồi mở lại ô ứng dụng."
            connected -> "Chưa có kết quả xác minh dịch vụ."
            else -> "Cần kết nối ADB để kiểm tra dịch vụ này."
        }, when { ready -> DiagnosticLevel.READY; checked -> DiagnosticLevel.ATTENTION
            else -> DiagnosticLevel.UNKNOWN }, DiagnosticTarget.ADB))
    }
    add(DiagnosticCheck("Kết nối xe", when {
        f.connected -> "Phiên chiếu đang kết nối."
        f.findingCar -> "Đang tìm và kết nối với xe."
        f.sessionError -> "Phiên trước gặp lỗi. Kiểm tra cáp, mạng xe và nhật ký sự cố."
        else -> "Chưa kết nối xe. Đây là trạng thái bình thường khi không chiếu."
    }, when { f.connected -> DiagnosticLevel.READY; f.sessionError && !f.findingCar -> DiagnosticLevel.ATTENTION
        else -> DiagnosticLevel.IDLE }, DiagnosticTarget.CONNECTION))
    add(DiagnosticCheck("Thu âm thanh", when {
        f.audioCapture -> "Đang thu âm thanh cho phiên chiếu. Trạng thái này chưa xác nhận loa xe đã phát tiếng."
        f.connected -> "Chưa thu âm thanh. Nếu cần nghe nhạc trên xe, kiểm tra phương thức và công tắc âm thanh."
        else -> "Kiểm tra lại sau khi kết nối xe và bật âm thanh."
    }, if (f.audioCapture) DiagnosticLevel.READY else DiagnosticLevel.IDLE, DiagnosticTarget.AUDIO))
    fun permission(title: String, granted: Boolean?, hint: String, target: DiagnosticTarget) {
        add(DiagnosticCheck(title, when (granted) { true -> "Đã cho phép."
            false -> hint; null -> "Không đọc được trạng thái. Mở thiết lập để kiểm tra." },
            when (granted) { true -> DiagnosticLevel.READY; false -> DiagnosticLevel.ATTENTION
                null -> DiagnosticLevel.UNKNOWN }, target))
    }
    permission("Quyền của ứng dụng", f.runtimePermissions, "Còn quyền chưa cấp. Kiểm tra trong Thông tin ứng dụng.", DiagnosticTarget.PERMISSIONS)
    permission("Truy cập thông báo", f.notificationAccess, "Cần quyền này cho thông tin nhạc và thông báo trên xe.", DiagnosticTarget.NOTIFICATIONS)
    permission("Hiện trên ứng dụng khác", f.overlay, "Cần quyền này để phủ màn hình đen OLED ngoài VietAuto.", DiagnosticTarget.OLED)
    permission("Pin không hạn chế", f.batteryUnrestricted, "Android có thể hạn chế VietAuto chạy nền. Kiểm tra cài đặt pin.", DiagnosticTarget.BATTERY)
    add(DiagnosticCheck("Màn hình điện thoại", when (f.interactive) {
        true -> "Điện thoại đang hoạt động."
        false -> "Điện thoại đang ngủ. Trạng thái này chưa xác nhận hình trong từng ô trên xe."
        null -> "Không đọc được trạng thái màn hình."
    }, DiagnosticLevel.IDLE, DiagnosticTarget.OLED))
}
