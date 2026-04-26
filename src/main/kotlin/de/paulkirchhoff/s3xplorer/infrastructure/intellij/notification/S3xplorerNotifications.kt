package de.paulkirchhoff.s3xplorer.infrastructure.intellij.notification

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.project.Project

/**
 * Thin facade over IntelliJ's notification system so the rest of the plugin does
 * not have to know the registered group ID. The matching `<notificationGroup>`
 * entry is declared in plugin.xml.
 */
internal object S3xplorerNotifications {

    private const val GROUP_ID = "S3xplorer"

    fun error(project: Project?, title: String, message: String) {
        notify(project, title, message, NotificationType.ERROR)
    }

    fun info(project: Project?, title: String, message: String) {
        notify(project, title, message, NotificationType.INFORMATION)
    }

    private fun notify(project: Project?, title: String, message: String, type: NotificationType) {
        NotificationGroupManager.getInstance()
            .getNotificationGroup(GROUP_ID)
            .createNotification(title, message, type)
            .notify(project)
    }
}
