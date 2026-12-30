package net.prototux.aare.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import net.prototux.aare.R
import net.prototux.aare.Settings
import net.prototux.aare.audio.CaptureMethods
import net.prototux.aare.audio.CaptureStatus
import net.prototux.aare.permissions.Capability
import net.prototux.aare.service.ProjectionService

/** Playback capture needs RECORD_AUDIO as well as the separate MediaProjection consent. */
@Composable
internal fun rememberPlaybackCaptureRequest(fullScreen: Boolean = false, onResult: () -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val result by rememberUpdatedState(onResult)
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { response ->
        if (response.resultCode == Activity.RESULT_OK) response.data?.let {
            ProjectionService.giveAudioConsent(context, response.resultCode, it)
        }
        result()
    }
    val requestConsent = {
        val intent = if (fullScreen && Build.VERSION.SDK_INT >= 34) {
            context.getSystemService(MediaProjectionManager::class.java)
                ?.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        } else Capability.SCREEN_CAPTURE.fixIntent(context)
        intent?.let(consent::launch)
        Unit
    }
    val microphone = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) requestConsent()
        else Toast.makeText(context, R.string.audio_why_no_record_audio, Toast.LENGTH_LONG).show()
        result()
    }
    return {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) requestConsent()
        else microphone.launch(Manifest.permission.RECORD_AUDIO)
    }
}

/** Keep recovery reachable in Lite even when the old consent is still held but produces no sound. */
@Composable
internal fun LiteAudioSetup(settings: Settings, state: ProjectionService.State, refresh: Int) {
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    val privileged = rememberPrivileged()
    val live by CaptureStatus.live.collectAsState()
    val setup = remember(context, refresh, revision, state.audioCapture, privileged) {
        CaptureMethods.setup(context, state.audioCapture, privileged)
    }
    val report = CaptureStatus.report(setup, live, settings.captureRefusals, settings.forcedCaptureMethod)
    val request = rememberPlaybackCaptureRequest { revision++ }
    Column {
        Text(stringResource(R.string.audio_lite_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(when {
            !settings.carAudio -> R.string.audio_lite_disabled
            !setup.recordAudio -> R.string.audio_why_no_record_audio
            report.active != null -> R.string.audio_lite_ready
            else -> R.string.audio_lite_needs_setup
        }), style = MaterialTheme.typography.bodySmall)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            OutlinedButton(onClick = {
                settings.forcedCaptureMethod = null
                settings.carAudio = true
                revision++
                request()
            }) {
                Text(stringResource(if (state.audioCapture) R.string.audio_lite_retry else R.string.audio_lite_setup))
            }
            Text(stringResource(R.string.audio_lite_capture_hint), style = MaterialTheme.typography.bodySmall)
        }
        if (!setup.recordAudio) TextButton(onClick = {
            context.startSafely(Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")))
        }) { Text(stringResource(R.string.audio_open_app_permissions)) }
    }
}
