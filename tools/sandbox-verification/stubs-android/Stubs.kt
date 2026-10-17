// TYPE-CHECK-ONLY STUBS (never shipped). Minimal signatures of AndroidX / Hilt / Play services /
// Retrofit APIs used by the files under test, written from their public documentation.
@file:Suppress("unused", "UNUSED_PARAMETER")
package androidx.core.app
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
class NotificationCompat {
    abstract class Style
    class BigTextStyle : Style() { fun bigText(t: CharSequence?): BigTextStyle = this }
    class Builder(context: Context, channelId: String) {
        fun setSmallIcon(i: Int): Builder = this
        fun setContentTitle(t: CharSequence?): Builder = this
        fun setContentText(t: CharSequence?): Builder = this
        fun setStyle(s: Style?): Builder = this
        fun setOngoing(b: Boolean): Builder = this
        fun setOnlyAlertOnce(b: Boolean): Builder = this
        fun setPriority(p: Int): Builder = this
        fun setCategory(c: String?): Builder = this
        fun setForegroundServiceBehavior(b: Int): Builder = this
        fun setContentIntent(i: PendingIntent?): Builder = this
        fun build(): Notification = throw UnsupportedOperationException()
    }
    companion object {
        const val PRIORITY_LOW = -1
        const val CATEGORY_SERVICE = "service"
        const val FOREGROUND_SERVICE_IMMEDIATE = 1
    }
}
object ServiceCompat {
    const val STOP_FOREGROUND_REMOVE = 1
    @JvmStatic fun startForeground(service: Service, id: Int, notification: Notification, foregroundServiceType: Int) {}
    @JvmStatic fun stopForeground(service: Service, flags: Int) {}
}
