import UIKit
import UniformTypeIdentifiers

final class ShareViewController: UIViewController {
    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        copySharedTextToPasteboard()
    }

    private func copySharedTextToPasteboard() {
        guard let extensionItem = extensionContext?.inputItems.first as? NSExtensionItem,
              let provider = extensionItem.attachments?.first(where: { $0.hasItemConformingToTypeIdentifier(UTType.plainText.identifier) }) else {
            completeRequest()
            return
        }

        provider.loadItem(forTypeIdentifier: UTType.plainText.identifier, options: nil) { [weak self] item, _ in
            if let text = item as? String, !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                UIPasteboard.general.string = text
            }

            DispatchQueue.main.async {
                self?.completeRequest()
            }
        }
    }

    private func completeRequest() {
        extensionContext?.completeRequest(returningItems: nil)
    }
}
