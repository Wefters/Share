package dev.wefter.bridge

import android.app.Activity
import android.app.Application
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.core.content.ContextCompat
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONObject

/** Opens the Android share chooser. */
class SharePlugin(context: Context, dispatcher: BridgeDispatcher) :
        WefterPlugin(context, dispatcher) {

    private val activity: Activity?
        get() = context as? Activity

    /** Shares the given title, text and URL through the chooser, titled with `dialogTitle`. */
    @WefterMethod
    fun share(payload: JSONObject, callback: (Result<Any>) -> Unit) {
        val act = activity
        if (act == null) {
            reject(
                    callback,
                    "NO_ACTIVITY",
                    "Activity instance is required to open the share sheet."
            )
            return
        }

        val title = if (payload.isNull("title")) "" else payload.optString("title", "")
        val text = if (payload.isNull("text")) "" else payload.optString("text", "")
        val url = if (payload.isNull("url")) "" else payload.optString("url", "")
        val dialogTitle =
                if (payload.isNull("dialogTitle") || payload.optString("dialogTitle", "").isBlank())
                        "Share"
                else payload.optString("dialogTitle", "Share")

        if (text.isBlank() && url.isBlank()) {
            reject(
                    callback,
                    "INVALID_ARGUMENT",
                    "At least one of 'text' or 'url' must be provided."
            )
            return
        }

        act.runOnUiThread {
            val shareIntent =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        if (title.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, title)
                        val body = buildString {
                            if (text.isNotBlank()) append(text)
                            if (text.isNotBlank() && url.isNotBlank()) append("\n")
                            if (url.isNotBlank()) append(url)
                        }
                        putExtra(Intent.EXTRA_TEXT, body)
                    }

            launchChooserTrackingCompletion(act, shareIntent, dialogTitle, callback)
        }
    }

    /**
     * Opens the chooser and reports whether a target was picked. A picked target is reported by a one-off
     * broadcast; returning to the app without one means the chooser was dismissed.
     */
    private fun launchChooserTrackingCompletion(
            act: Activity,
            shareIntent: Intent,
            dialogTitle: String,
            callback: (Result<Any>) -> Unit
    ) {
        val requestId = chosenRequestCounter.incrementAndGet()
        val action = "$CHOSEN_ACTION_PREFIX.$requestId"
        val app = act.application
        var settled = false

        lateinit var chosenReceiver: BroadcastReceiver
        lateinit var lifecycleCallbacks: Application.ActivityLifecycleCallbacks

        /** Reports the outcome once and stops listening. */
        fun settle(completed: Boolean) {
            if (settled) return
            settled = true
            try {
                context.unregisterReceiver(chosenReceiver)
            } catch (e: Exception) {}
            app.unregisterActivityLifecycleCallbacks(lifecycleCallbacks)
            resolve(callback, JSONObject().put("completed", completed))
        }

        chosenReceiver =
                object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context?, intent: Intent?) {
                        settle(true)
                    }
                }

        lifecycleCallbacks =
                object : Application.ActivityLifecycleCallbacks {
                    override fun onActivityResumed(resumedActivity: Activity) {
                        if (resumedActivity === act) settle(false)
                    }
                    override fun onActivityCreated(a: Activity, savedInstanceState: Bundle?) {}
                    override fun onActivityStarted(a: Activity) {}
                    override fun onActivityPaused(a: Activity) {}
                    override fun onActivityStopped(a: Activity) {}
                    override fun onActivitySaveInstanceState(a: Activity, outState: Bundle) {}
                    override fun onActivityDestroyed(a: Activity) {}
                }

        try {
            val piFlags =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE
                    else 0
            val pendingIntent =
                    PendingIntent.getBroadcast(
                            context,
                            requestId,
                            Intent(action).setPackage(context.packageName),
                            piFlags
                    )

            ContextCompat.registerReceiver(
                    context,
                    chosenReceiver,
                    IntentFilter(action),
                    ContextCompat.RECEIVER_NOT_EXPORTED
            )
            app.registerActivityLifecycleCallbacks(lifecycleCallbacks)

            val chooser = Intent.createChooser(shareIntent, dialogTitle, pendingIntent.intentSender)
            act.startActivity(chooser)
        } catch (e: Exception) {
            settled = true
            try {
                context.unregisterReceiver(chosenReceiver)
            } catch (ex: Exception) {}
            app.unregisterActivityLifecycleCallbacks(lifecycleCallbacks)
            reject(callback, "SHARE_FAILED", e.message ?: "Failed to open the share sheet.")
        }
    }

    /** Whether any installed app can receive shared text. */
    @WefterMethod
    fun canShare(payload: JSONObject, callback: (Result<Any>) -> Unit) {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain" }
            val activities =
                    context.packageManager.queryIntentActivities(
                            intent,
                            PackageManager.MATCH_DEFAULT_ONLY
                    )
            val canShare = activities.isNotEmpty()
            resolve(callback, JSONObject().put("value", canShare))
        } catch (e: Exception) {
            reject(callback, "CAN_SHARE_FAILED", e.message ?: "Failed to check share capability.")
        }
    }

    companion object {
        private const val CHOSEN_ACTION_PREFIX = "dev.wefter.plugins.share.CHOSEN"
        private val chosenRequestCounter = AtomicInteger(0)
    }
}
