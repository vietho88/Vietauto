package net.prototux.aare.workspace

import android.content.Context
import android.content.Intent
import androidx.core.graphics.drawable.toBitmap

internal fun List<WorkspaceApp>.mapChoices(auto: Boolean): List<WorkspaceApp> {
    val mobile = firstOrNull { it.pkg == WorkspaceConfig.MAPS_MOBILE }
    return buildList {
        if (auto) add(WorkspaceApp(WorkspaceConfig.MAPS_AUTO, "Google Maps Auto", mobile?.icon))
        for (app in this@mapChoices) add(if (app === mobile) app.copy(label = "Google Maps Mobile") else app)
    }
}

/** Launcher activities, not just apps already added to the car allow-list. Local device data only. */
fun queryWorkspaceApps(context: Context): List<WorkspaceApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0).mapNotNull { it.activityInfo?.packageName }
        .filter { it != context.packageName }.distinct().mapNotNull { pkg ->
            val info = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: return@mapNotNull null
            WorkspaceApp(pkg, runCatching { pm.getApplicationLabel(info).toString() }.getOrDefault(pkg),
                runCatching { pm.getApplicationIcon(info).toBitmap(64, 64) }.getOrNull())
        }.sortedBy { it.label.lowercase() }
}
