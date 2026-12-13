import SwiftUI
import SwiftData

@main
struct ReceipeApp: App {
    private let modelContainer: ModelContainer

    init() {
        do {
            modelContainer = try ModelContainer(
                for: Recipe.self,
                migrationPlan: RecipeMigrationPlan.self
            )
        } catch {
            fatalError("Failed to create the recipe store: \(error)")
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
        .modelContainer(modelContainer)
    }
}
