import SwiftUI
import UserNotifications
import Shared

final class DaioNotificationDelegate: NSObject, UNUserNotificationCenterDelegate {
    static let shared = DaioNotificationDelegate()

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound, .badge])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        if let uri = response.notification.request.content.userInfo["deepLinkUri"] as? String {
            _ = DeepLinkBridgeKt.handleIncomingDeepLink(uri: uri)
        }
        completionHandler()
    }
}

@main
struct iOSApp: App {
    init() {
        UNUserNotificationCenter.current().delegate = DaioNotificationDelegate.shared
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .onOpenURL { url in
                    _ = DeepLinkBridgeKt.handleIncomingDeepLink(uri: url.absoluteString)
                }
        }
    }
}