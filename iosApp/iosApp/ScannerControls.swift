import UIKit

final class ScannerControls: UIView {
    var onCancel: () -> Void = {}
    var onUndo: () -> Void = {}
    var onAddOpening: () -> Void = {}
    var onDone: () -> Void = {}
    var onBack: () -> Void = {}
    var onSkip: () -> Void = {}
    var onShoot: () -> Void = {}

    var canUndo = false {
        didSet { undoButton.isEnabled = canUndo }
    }

    var canAddOpening = false {
        didSet { showButtons() }
    }

    var canFinish = false {
        didSet { doneButton.isEnabled = canFinish }
    }

    var isTakingPhoto = false {
        didSet { showButtons() }
    }

    var canShoot = false {
        didSet { shootButton.isEnabled = canShoot }
    }

    var prompt: String? {
        didSet {
            promptLabel.text = prompt
            promptPanel.isHidden = prompt == nil
        }
    }

    private let promptLabel = UILabel()
    private let promptPanel = UIVisualEffectView(effect: UIBlurEffect(style: .systemThickMaterial))

    private lazy var undoButton = button("Undo", .overCamera) { [weak self] in self?.onUndo() }
    private lazy var addOpeningButton = button("Add opening", .overCamera) { [weak self] in self?.onAddOpening() }
    private lazy var doneButton = button("Done", .filled()) { [weak self] in self?.onDone() }

    private lazy var shootButton = button("Take photo", .filled()) { [weak self] in self?.onShoot() }

    private lazy var tapButtons = row(
        button("Cancel", .overCamera) { [weak self] in self?.onCancel() },
        undoButton,
        doneButton
    )
    private lazy var photoButtons = row(
        button("Back", .overCamera) { [weak self] in self?.onBack() },
        button("Skip", .overCamera) { [weak self] in self?.onSkip() },
        shootButton
    )

    override init(frame: CGRect) {
        super.init(frame: frame)
        layOutPrompt()
        layOutButtons()
    }

    @available(*, unavailable)
    required init?(coder: NSCoder) {
        fatalError("init(coder:) is unavailable")
    }

    override func point(inside point: CGPoint, with event: UIEvent?) -> Bool {
        subviews.contains { !$0.isHidden && $0.frame.contains(point) }
    }

    private func layOutPrompt() {
        promptLabel.font = .preferredFont(forTextStyle: .headline)
        promptLabel.adjustsFontForContentSizeCategory = true
        promptLabel.numberOfLines = 0
        promptLabel.textAlignment = .center
        promptLabel.translatesAutoresizingMaskIntoConstraints = false
        promptPanel.contentView.addSubview(promptLabel)
        promptPanel.layer.cornerRadius = 16
        promptPanel.clipsToBounds = true
        promptPanel.isHidden = true
        promptPanel.translatesAutoresizingMaskIntoConstraints = false
        addSubview(promptPanel)
        NSLayoutConstraint.activate([
            promptLabel.topAnchor.constraint(equalTo: promptPanel.topAnchor, constant: 16),
            promptLabel.bottomAnchor.constraint(equalTo: promptPanel.bottomAnchor, constant: -16),
            promptLabel.leadingAnchor.constraint(equalTo: promptPanel.leadingAnchor, constant: 16),
            promptLabel.trailingAnchor.constraint(equalTo: promptPanel.trailingAnchor, constant: -16),
            promptPanel.topAnchor.constraint(equalTo: safeAreaLayoutGuide.topAnchor, constant: 16),
            promptPanel.leadingAnchor.constraint(equalTo: safeAreaLayoutGuide.leadingAnchor, constant: 16),
            promptPanel.trailingAnchor.constraint(equalTo: safeAreaLayoutGuide.trailingAnchor, constant: -16),
        ])
    }

    private func layOutButtons() {
        let stack = UIStackView(arrangedSubviews: [addOpeningButton, tapButtons, photoButtons])
        stack.axis = .vertical
        stack.alignment = .center
        stack.spacing = 12
        stack.translatesAutoresizingMaskIntoConstraints = false
        addSubview(stack)
        NSLayoutConstraint.activate([
            stack.centerXAnchor.constraint(equalTo: centerXAnchor),
            stack.bottomAnchor.constraint(equalTo: safeAreaLayoutGuide.bottomAnchor, constant: -16),
        ])
        showButtons()
    }

    private func showButtons() {
        addOpeningButton.isHidden = !canAddOpening || isTakingPhoto
        tapButtons.isHidden = isTakingPhoto
        photoButtons.isHidden = !isTakingPhoto
    }

    private func row(_ buttons: UIButton...) -> UIStackView {
        let row = UIStackView(arrangedSubviews: buttons)
        row.spacing = 12
        return row
    }

    private func button(
        _ title: String,
        _ style: UIButton.Configuration,
        action: @escaping () -> Void
    ) -> UIButton {
        var configuration = style
        configuration.title = title
        configuration.buttonSize = .large
        configuration.cornerStyle = .capsule
        return UIButton(configuration: configuration, primaryAction: UIAction { _ in action() })
    }
}

private extension UIButton.Configuration {
    static var overCamera: UIButton.Configuration {
        var configuration = plain()
        configuration.background.visualEffect = UIBlurEffect(style: .systemThickMaterial)
        return configuration
    }
}
