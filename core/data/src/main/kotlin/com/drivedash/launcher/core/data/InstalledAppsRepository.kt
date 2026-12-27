package com.drivedash.launcher.core.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InstalledApp(
  val packageName: String,
  val activityName: String,
  val label: String,
  val icon: Drawable?,
)

class InstalledAppsRepository(
  private val context: Context,
  private val scope: CoroutineScope,
) {
  private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
  val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

  fun refresh() {
    scope.launch {
      val loaded = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
          addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        resolveInfos
          .filter { it.activityInfo.packageName != context.packageName }
          .distinctBy { it.activityInfo.packageName }
          .map { info ->
            InstalledApp(
              packageName = info.activityInfo.packageName,
              activityName = info.activityInfo.name,
              label = info.loadLabel(pm).toString(),
              icon = runCatching { info.loadIcon(pm) }.getOrNull(),
            )
          }
          .sortedBy { it.label.lowercase() }
      }
      _apps.value = loaded
    }
  }

  fun launchApp(packageName: String): Boolean {
    return runCatching {
      val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
      context.startActivity(launchIntent)
      true
    }.getOrDefault(false)
  }
}
