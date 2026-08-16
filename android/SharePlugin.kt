package dev.wefter.bridge

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import org.json.JSONObject

class SharePlugin(context: Context, dispatcher: BridgeDispatcher) : WefterPlugin(context, dispatcher) {

    private val activity: Activity?
        get() = context as? Activity

    @WefterMethod
    fun share(payload: JSONObject, callback: (Result<Any>) -> Unit) {
        val act = activity
        if (act == null) {
            reject(callback, "NO_ACTIVITY", "Activity instance is required to open the share sheet.")
            return
        }

        val title = if (payload.isNull("title")) "" else payload.optString("title", "")
        val text = if (payload.isNull("text")) "" else payload.optString("text", "")
        val url = if (payload.isNull("url")) "" else payload.optString("url", "")
        val dialogTitle = if (payload.isNull("dialogTitle") || payload.optString("dialogTitle", "").isBlank()) "Share" else payload.optString("dialogTitle", "Share")

        if (text.isBlank() && url.isBlank()) {
            reject(callback, "INVALID_ARGUMENT", "At least one of 'text' or 'url' must be provided.")
            return
        }

        act.runOnUiThread {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    if (title.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, title)
                    val body = buildString {
                        if (text.isNotBlank()) append(text)
                        if (text.isNotBlank() && url.isNotBlank()) append("\n")
                        if (url.isNotBlank()) append(url)
                    }
                    putExtra(Intent.EXTRA_TEXT, body)
                }

                val chooser = Intent.createChooser(shareIntent, dialogTitle)
                act.startActivity(chooser)
                resolve(callback, JSONObject().put("completed", true))
            } catch (e: Exception) {
                reject(callback, "SHARE_FAILED", e.message ?: "Failed to open the share sheet.")
            }
        }
    }

    @WefterMethod
    fun canShare(payload: JSONObject, callback: (Result<Any>) -> Unit) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
            val activities = context.packageManager.queryIntentActivities(
                intent,
                PackageManager.MATCH_DEFAULT_ONLY
            )
            val canShare = activities.isNotEmpty()
            resolve(callback, JSONObject().put("value", canShare))
        } catch (e: Exception) {
            reject(callback, "CAN_SHARE_FAILED", e.message ?: "Failed to check share capability.")
        }
    }
}

