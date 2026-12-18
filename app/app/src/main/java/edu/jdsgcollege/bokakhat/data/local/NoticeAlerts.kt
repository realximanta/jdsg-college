package edu.jdsgcollege.bokakhat.data.local

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import edu.jdsgcollege.bokakhat.MainActivity

/** Local, opt-in alerts after the app checks notices. This is not a push service. */
internal object NoticeAlerts {
    private const val CHANNEL = "campus_notice_updates"
    private const val EVENT_ID = 1503
    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("campus_notice_alerts", Context.MODE_PRIVATE)
    fun enabled(context: Context): Boolean = prefs(context).getBoolean("enabled", false)
    fun setEnabled(context: Context, enabled: Boolean) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (enabled && manager != null) makeChannel(manager) else manager?.cancel(EVENT_ID)
        prefs(context).edit().putBoolean("enabled", enabled).apply()
    }
    private fun makeChannel(manager: NotificationManager) = manager.createNotificationChannel(
        NotificationChannel(CHANNEL, "College notice updates", NotificationManager.IMPORTANCE_DEFAULT)
    )
    fun canPost(context: Context): Boolean {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) &&
            manager.areNotificationsEnabled() && manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }
    fun post(context: Context, count: Int) {
        if (count < 1 || !enabled(context) || !canPost(context)) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        makeChannel(manager)
        val open = PendingIntent.getActivity(context, EVENT_ID,
            Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(if (count == 1) "One new college notice" else "$count new college notices")
            .setContentText("Open the app to check the notice board.")
            .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).setContentIntent(open).build()
        // Recheck: the user may revoke the platform permission between checks.
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        try { manager.notify(EVENT_ID, notification) } catch (_: SecurityException) { /* User revoked permission. */ }
    }
}
