import BackgroundTasks
import UIKit
import UserNotifications

/// Background polling of the Reddit inbox + local notifications.
///
/// No push service: `BGTaskScheduler` wakes us (roughly every 15 minutes at best:
/// iOS ultimately decides when, and whether, it runs), we fetch `/message/unread`, and
/// fire a local notification for any item we haven't already told the user about.
/// Works for both auth modes (OAuth and the website-session fallback) through the
/// app's RedditClient.
@MainActor enum InboxNotifications {
    // Same task as the Flutter build, so a check it already scheduled lands here.
    // Also in Info.plist's BGTaskSchedulerPermittedIdentifiers.
    static let taskId = "luli.inbox.poll"

    // A notification's userInfo, read back by InboxModule.handleNotificationTap.
    static let extraTarget = "ilay.inbox.target"
    static let extraSubreddit = "ilay.inbox.subreddit"
    static let extraPostId = "ilay.inbox.postId"
    static let extraCommentId = "ilay.inbox.commentId"
    static let extraMessage = "ilay.inbox.message"
    static let targetPost = "post"
    static let targetMessage = "message"
    static let targetApp = "app"
    // One of Reddit's own notifications, forwarded by the instant-notifications Worker.
    static let targetLink = "link"
    static let extraLink = "ilay.inbox.link"

    // An inbox notification's buttons (#178): Mark as read, and Reply typed into the
    // notification itself. The Worker's pushes carry the same category and userInfo.
    static let category = "inbox"
    static let actionMarkRead = "ilay.inbox.MARK_READ"
    static let actionReply = "ilay.inbox.REPLY"
    static let extraFullname = "ilay.inbox.action.fullname"
    static let extraAccount = "ilay.inbox.action.account"

    /// The delegate must be set, and the task registered, before launch finishes.
    /// Once, from `IlayApp.init` (registering twice would crash).
    static func start() {
        UNUserNotificationCenter.current().delegate = NotificationDelegate.shared
        UNUserNotificationCenter.current().setNotificationCategories([UNNotificationCategory(identifier: category, actions: [
            UNNotificationAction(identifier: actionMarkRead, title: "Mark as read", options: []),
            // A reply posts as the user: a locked phone asks to be unlocked first.
            UNTextInputNotificationAction(
                identifier: actionReply, title: "Reply", options: [.authenticationRequired],
                textInputButtonTitle: "Send", textInputPlaceholder: "Reply"
            ),
        ], intentIdentifiers: [], options: [])])
        BGTaskScheduler.shared.register(forTaskWithIdentifier: taskId, using: .main) { task in
            MainActor.assumeIsolated {
                let job = Task {
                    // Also the Digest's chance to build ahead of its daily reminder.
                    let s = app.settings.value
                    let digest = s.digestEnabled && s.digestNotify
                    let inbox = app.prefs.getBool(InboxModule.notifyInboxPref) == true
                    // Turned off but the request survived (e.g. restored backup): stop polling.
                    guard inbox || digest else {
                        cancelPolling()
                        task.setTaskCompleted(success: true)
                        return
                    }
                    registerPolling() // A request runs once: ask for the next one.
                    // With instant notifications running, the Worker notifies: this only keeps count.
                    if inbox { _ = await app.inbox.pollInbox(notify: !(await InstantPush.shared.healthy())) }
                    if digest { _ = await app.digest.refreshIfStale() }
                    // Success anyway unless time ran out; we retry next tick.
                    task.setTaskCompleted(success: !Task.isCancelled)
                }
                task.expirationHandler = { job.cancel() }
            }
        }
    }

    /// Whether a notification would actually show (adding one succeeds silently either way).
    static func canPost() async -> Bool {
        switch await UNUserNotificationCenter.current().notificationSettings().authorizationStatus {
        case .authorized, .provisional, .ephemeral: true
        default: false
        }
    }

    /// Posts `item`'s notification, for `account`'s inbox; false if Ilay can't post
    /// notifications. Mark as read and Reply work from the notification itself (#178).
    static func show(_ item: UnreadItem, account: String) async -> Bool {
        guard await canPost() else { return false }
        let content = UNMutableNotificationContent()
        content.title = item.title
        if let context = item.context { content.subtitle = context }
        content.body = item.body
        content.sound = .default
        if let post = item.post {
            content.userInfo = [
                extraTarget: targetPost, extraSubreddit: post.subreddit,
                extraPostId: post.postId, extraCommentId: post.commentId,
            ]
        } else if let message = item.messageFullname {
            content.userInfo = [extraTarget: targetMessage, extraMessage: message]
        } else {
            content.userInfo = [extraTarget: targetApp]
        }
        content.userInfo[extraFullname] = item.fullname
        content.userInfo[extraAccount] = account
        content.categoryIdentifier = category
        let request = UNNotificationRequest(identifier: "inbox_\(item.fullname)", content: content, trigger: nil)
        return (try? await UNUserNotificationCenter.current().add(request)) != nil
    }

    /// Takes down the notifications of `fullnames`: read in Ilay, or found read when the
    /// inbox loaded (#366). The Cloudflare Worker's pushes carry the same identifier
    /// (their apns-collapse-id), so they go too.
    static func clear(_ fullnames: [String]) {
        if fullnames.isEmpty { return }
        UNUserNotificationCenter.current().removeDeliveredNotifications(withIdentifiers: fullnames.map { "inbox_\($0)" })
    }

    /// Takes down every inbox notification but `unread`'s (all of them when it's empty):
    /// read since, in Ilay or elsewhere (#366).
    static func clearAllBut(_ unread: [String]) async {
        let center = UNUserNotificationCenter.current()
        let shown = await center.deliveredNotifications().map(\.request.identifier)
        let stale = idsToClear(shown, unread: unread)
        if !stale.isEmpty { center.removeDeliveredNotifications(withIdentifiers: stale) }
    }

    /// Of the shown notifications `shown`, the inbox ones not for an item in `unread`.
    nonisolated static func idsToClear(_ shown: [String], unread: [String]) -> [String] {
        let keep = Set(unread.map { "inbox_\($0)" })
        return shown.filter { $0.hasPrefix("inbox_") && !keep.contains($0) }
    }

    /// "15 minutes", "1 hour"…
    static func intervalLabel(_ minutes: Int) -> String {
        minutes < 60 ? "\(minutes) minutes" : minutes == 60 ? "1 hour" : "\(minutes / 60) hours"
    }

    /// Asks for the next check, no sooner than Settings' interval (#188; iOS picks the moment).
    /// Replaces a pending one, so it's safe to repeat.
    static func registerPolling() {
        let request = BGAppRefreshTaskRequest(identifier: taskId)
        let minutes = max(app.settings.value.inboxCheckMinutes, 15)
        request.earliestBeginDate = Date(timeIntervalSinceNow: TimeInterval(minutes * 60))
        // Fails where background refresh isn't available (off in Settings, the simulator):
        // nothing to do, and Notification activity still has Check now.
        try? BGTaskScheduler.shared.submit(request)
    }

    @MainActor static func cancelPolling() {
        // The Digest's daily notification builds in the same background time: keep it for that.
        let s = app.settings.value
        if s.digestEnabled && s.digestNotify { return }
        BGTaskScheduler.shared.cancel(taskRequestWithIdentifier: taskId)
    }
}

private final class NotificationDelegate: NSObject, UNUserNotificationCenterDelegate {
    static let shared = NotificationDelegate()

    /// Show it while Ilay is open too, as on Android.
    func userNotificationCenter(_ center: UNUserNotificationCenter, willPresent notification: UNNotification) async -> UNNotificationPresentationOptions {
        [.banner, .list, .sound]
    }

    /// A tap opens the item. The buttons (#178) act for the account the notification is
    /// for; after an account switch they say so instead of acting as the other one. Done,
    /// the notification goes; failed, it says what went wrong (and keeps a reply's text).
    @MainActor func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse) async {
        let info = response.notification.request.content.userInfo
        if response.actionIdentifier == UNNotificationDefaultActionIdentifier {
            app.inbox.handleNotificationTap(info)
            return
        }
        guard [InboxNotifications.actionMarkRead, InboxNotifications.actionReply].contains(response.actionIdentifier),
              let fullname = info[InboxNotifications.extraFullname] as? String else { return }
        let account = info[InboxNotifications.extraAccount] as? String ?? ""
        let reply = response.actionIdentifier == InboxNotifications.actionReply
            ? ((response as? UNTextInputNotificationResponse)?.userText.trimmed ?? "") : nil
        var why: String?
        if (await app.secureStore.username() ?? "") != account {
            why = "Switch to u/\(account) in Ilay first"
        } else if reply?.isEmpty == true {
            why = "The reply was empty"
        } else {
            do {
                // A comment reply, or a reply in a private message's conversation: same call.
                if let reply { try await app.repository.sendReply(fullname, text: reply) }
                try await app.repository.markRead(fullname)
            } catch {
                why = friendlyError(error)
            }
        }
        guard let why else {
            // Sent above, where a failure can be told: here only the app's row and badge follow.
            app.inbox.markRead(fullname, sent: true)
            return
        }
        // Puts the failure where the notification was; tapping it opens the item.
        let failed = UNMutableNotificationContent()
        failed.title = reply != nil ? "Couldn't send your reply" : "Couldn't mark it as read"
        failed.body = if let reply, !reply.isEmpty { "\(why). Your reply: \(reply)" } else { why }
        failed.userInfo = info
        try? await center.add(UNNotificationRequest(identifier: "inbox_\(fullname)", content: failed, trigger: nil))
    }
}
