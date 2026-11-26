import Foundation
import UIKit

/// Presents the system share sheet (`UIActivityViewController`).
final class SharePlugin: WefterPlugin {

    /// Shares the given title, text and URL, and reports whether the user completed the share.
    // @WefterMethod
    func share(payload: [String: Any], callback: @escaping (Result<Any, Error>) -> Void) throws {
        let title = payload["title"] as? String
        let text = payload["text"] as? String ?? ""
        let url = payload["url"] as? String ?? ""

        let textEmpty = text.trimmingCharacters(in: .whitespaces).isEmpty
        let urlEmpty = url.trimmingCharacters(in: .whitespaces).isEmpty

        guard !textEmpty || !urlEmpty else {
            reject(callback, code: "INVALID_ARGUMENT", message: "At least one of 'text' or 'url' must be provided.")
            return
        }

        var items: [Any] = []
        let body = [text, url]
            .filter { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
            .joined(separator: "\n")
        if !body.isEmpty { items.append(body) }

        DispatchQueue.main.async {
            guard let rootVC = UIApplication.shared.connectedScenes
                .compactMap({ $0 as? UIWindowScene })
                .flatMap({ $0.windows })
                .first(where: { $0.isKeyWindow })?.rootViewController else {
                self.reject(callback, code: "NO_VIEW_CONTROLLER", message: "Could not find a root view controller to present the share sheet.")
                return
            }

            let activityVC = UIActivityViewController(activityItems: items, applicationActivities: nil)
            if let subject = title, !subject.isEmpty {
                activityVC.setValue(subject, forKey: "subject")
            }

            activityVC.completionWithItemsHandler = { _, completed, _, _ in
                self.resolve(callback, data: ["completed": completed])
            }

            if let popover = activityVC.popoverPresentationController {
                popover.sourceView = rootVC.view
                popover.sourceRect = CGRect(
                    x: rootVC.view.bounds.midX,
                    y: rootVC.view.bounds.midY,
                    width: 0, height: 0
                )
                popover.permittedArrowDirections = []
            }

            rootVC.present(activityVC, animated: true)
        }
    }

    /// Sharing is always available on iOS.
    // @WefterMethod
    func canShare(payload: [String: Any], callback: @escaping (Result<Any, Error>) -> Void) throws {
        resolve(callback, data: ["value": true])
    }
}
