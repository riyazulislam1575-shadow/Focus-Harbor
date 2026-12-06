package com.focusharbor.service.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class FocusNotificationListenerService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // TODO(Task 4.2a): Suppress notifications per NotificationSilenceRule and active Focus Session/Profile.
    }
}
