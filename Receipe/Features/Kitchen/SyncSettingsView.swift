import SwiftUI

struct SyncSettingsView: View {
    let syncService: SyncService

    @Environment(\.dismiss) private var dismiss
    @State private var baseURL: String
    @State private var token: String

    init(syncService: SyncService) {
        self.syncService = syncService
        _baseURL = State(initialValue: syncService.baseURL)
        _token = State(initialValue: syncService.token)
    }

    private var canSave: Bool {
        !baseURL.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
        !token.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Server") {
                    TextField("http://192.168.1.2:8787", text: $baseURL)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .keyboardType(.URL)
                }

                Section("Token") {
                    SecureField("Shared token", text: $token)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                }

                Section {
                    Text("Use the Mac mini's LAN address and the same token as the Android app. Both devices must be on the same Wi-Fi network.")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Sync Settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        syncService.save(baseURL: baseURL, token: token)
                        dismiss()
                    }
                    .disabled(!canSave)
                }
            }
        }
    }
}
