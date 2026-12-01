import SwiftUI

/// Settings › AI › My prompts: the user's own summary styles. Add, edit, swipe to
/// delete, or start from a copy of a built-in style (the built-ins stay as they are).
@MainActor func showMyPrompts() {
    Overlays.launch { done in MyPromptsSheet(done: done) }
}

/// Settings › AI › Summary style › "New prompt…": written there and used right away.
@MainActor func showNewPrompt() {
    Overlays.launch { done in
        NavigationStack {
            PromptEditor(title: "New prompt", name: "", instruction: "") { name, instruction in
                let prompt = SummaryPrompt(id: SummaryPrompts.newId(), name: name, instruction: instruction)
                app.settings.setAiPrompts(app.settings.value.aiPrompts + [prompt])
                app.settings.setAiSummaryPrompt(prompt.id)
                done()
            } cancel: { done() }
        }
    }
}

private enum PromptPage: Hashable {
    case edit(String)
    case new
    case copy(String)
}

private struct MyPromptsSheet: View {
    let done: () -> Void
    @State private var path: [PromptPage] = []

    var body: some View {
        let prompts = app.settings.value.aiPrompts
        NavigationStack(path: $path) {
            List {
                Section {
                    if prompts.isEmpty {
                        Text("None yet. Write one, or copy a built-in style below and change it.")
                            .foregroundStyle(.secondary)
                    }
                    ForEach(prompts) { p in
                        NavigationLink(value: PromptPage.edit(p.id)) { PromptRow(prompt: p) }
                    }
                    .onDelete { offsets in
                        let gone = Set(offsets.map { prompts[$0].id })
                        app.settings.setAiPrompts(prompts.filter { !gone.contains($0.id) })
                    }
                    Button("New prompt", systemImage: "plus") { path.append(.new) }
                } footer: {
                    Text("Your prompts are summary styles: pick one in Summary style. They're kept in backups.")
                }
                Section("Start from a built-in style") {
                    ForEach(SummaryPrompts.builtIns) { p in
                        NavigationLink(value: PromptPage.copy(p.id)) { PromptRow(prompt: p) }
                    }
                }
            }
            .navigationTitle("My prompts")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) { Button("Done", action: done) }
            }
            .navigationDestination(for: PromptPage.self) { page in
                switch page {
                case let .edit(id):
                    if let p = prompts.first(where: { $0.id == id }) {
                        PromptEditor(title: "Edit prompt", name: p.name, instruction: p.instruction) { name, instruction in
                            var edited = p
                            edited.name = name
                            edited.instruction = instruction
                            app.settings.setAiPrompts(SummaryPrompts.upsert(app.settings.value.aiPrompts, edited))
                            path.removeLast()
                        }
                    }
                case .new:
                    PromptEditor(title: "New prompt", name: "", instruction: "") { name, instruction in
                        add(name, instruction)
                    }
                case let .copy(id):
                    let base = SummaryPrompts.builtIns.first { $0.id == id }
                    PromptEditor(title: "New prompt", name: "\(base?.name ?? "") (mine)", instruction: base?.instruction ?? "") { name, instruction in
                        add(name, instruction)
                    }
                }
            }
        }
    }

    private func add(_ name: String, _ instruction: String) {
        let prompt = SummaryPrompt(id: SummaryPrompts.newId(), name: name, instruction: instruction)
        app.settings.setAiPrompts(app.settings.value.aiPrompts + [prompt])
        path.removeLast()
    }
}

private struct PromptRow: View {
    let prompt: SummaryPrompt

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(prompt.name)
            Text(prompt.instruction).font(.caption).foregroundStyle(.secondary).lineLimit(2)
        }
    }
}

/// A prompt's name and instructions. Save needs both.
private struct PromptEditor: View {
    let title: String
    @State var name: String
    @State var instruction: String
    let save: (String, String) -> Void
    var cancel: (() -> Void)?

    init(title: String, name: String, instruction: String, save: @escaping (String, String) -> Void, cancel: (() -> Void)? = nil) {
        self.title = title
        _name = State(initialValue: name)
        _instruction = State(initialValue: instruction)
        self.save = save
        self.cancel = cancel
    }

    var body: some View {
        Form {
            Section("Name") {
                TextField("e.g. Pros and cons", text: $name)
            }
            Section {
                TextField("e.g. List the main arguments for and against, then a one-line verdict.", text: $instruction, axis: .vertical)
                    .lineLimit(4...12)
            } header: {
                Text("Instructions")
            } footer: {
                Text("Told to the AI with each summary, after \"You summarize Reddit threads accurately and neutrally\". The summary language setting still applies.")
            }
        }
        .navigationTitle(title)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            if let cancel {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel", action: cancel) }
            }
            ToolbarItem(placement: .confirmationAction) {
                Button("Save") { save(name.trimmed, instruction.trimmed) }
                    .disabled(name.isBlank || instruction.isBlank)
            }
        }
    }
}
