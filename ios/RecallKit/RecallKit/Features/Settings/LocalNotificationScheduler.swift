import Foundation
import UserNotifications

enum LocalNotificationScheduler {
    private static let dailyReminderIdentifier = "recallkit.daily.study.reminder"

    static func syncDailyReminder(isEnabled: Bool, minutesAfterMidnight: Int, language: AppLanguage) async throws {
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers: [dailyReminderIdentifier])

        guard isEnabled else {
            return
        }

        let granted = try await center.requestAuthorization(options: [.alert, .badge, .sound])
        guard granted else {
            return
        }

        let clampedMinutes = max(0, min(minutesAfterMidnight, 23 * 60 + 59))
        let strings = RecallKitStrings(language)
        let content = UNMutableNotificationContent()
        content.title = "RecallKit"
        content.body = strings.text("A small review session is ready when you are.", "一小轮复习已经准备好了，随时可以开始。")
        content.sound = .default

        var dateComponents = DateComponents()
        dateComponents.hour = clampedMinutes / 60
        dateComponents.minute = clampedMinutes % 60

        let trigger = UNCalendarNotificationTrigger(dateMatching: dateComponents, repeats: true)
        let request = UNNotificationRequest(
            identifier: dailyReminderIdentifier,
            content: content,
            trigger: trigger
        )

        try await center.add(request)
    }
}
