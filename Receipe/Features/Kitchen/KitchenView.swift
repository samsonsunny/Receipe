import SwiftUI
import SwiftData

struct KitchenView: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.scenePhase) private var scenePhase
    @Query(
        filter: #Predicate<Recipe> { $0.deleted == false },
        sort: \Recipe.createdAt,
        order: .reverse
    ) private var recipes: [Recipe]

    @State private var viewModel = KitchenViewModel()
    @State private var syncService = SyncService()
    @State private var isAddingRecipe = false
    @State private var isShowingSettings = false

    var body: some View {
        NavigationStack {
            Group {
                if recipes.isEmpty {
                    ContentUnavailableView {
                        Label("My Kitchen", systemImage: "fork.knife")
                    } description: {
                        Text("Add your first recipe to get started.")
                    } actions: {
                        Button("Add Recipe") {
                            isAddingRecipe = true
                        }
                        .buttonStyle(.borderedProminent)
                    }
                } else {
                    List {
                        ForEach(recipes) { recipe in
                            NavigationLink {
                                RecipeDetailView(recipe: recipe)
                            } label: {
                                RecipeRow(recipe: recipe)
                            }
                        }
                        .onDelete { offsets in
                            viewModel.delete(at: offsets, from: recipes, in: modelContext)
                            Task { await syncService.sync(context: modelContext) }
                        }
                    }
                    .refreshable {
                        await syncService.sync(context: modelContext)
                    }
                }
            }
            .navigationTitle("My Kitchen")
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button {
                        isShowingSettings = true
                    } label: {
                        Label("Sync Settings", systemImage: "gear")
                    }
                }
                ToolbarItem(placement: .primaryAction) {
                    Button {
                        isAddingRecipe = true
                    } label: {
                        Label("Add Recipe", systemImage: "plus")
                    }
                }
            }
            .sheet(isPresented: $isAddingRecipe) {
                AddRecipeView()
            }
            .sheet(isPresented: $isShowingSettings) {
                SyncSettingsView(syncService: syncService)
            }
            .task {
                await syncService.sync(context: modelContext)
            }
            .onChange(of: scenePhase) { _, phase in
                if phase == .active {
                    Task { await syncService.sync(context: modelContext) }
                }
            }
            .onChange(of: isAddingRecipe) { _, presenting in
                if !presenting {
                    Task { await syncService.sync(context: modelContext) }
                }
            }
            .onChange(of: isShowingSettings) { _, showing in
                if !showing {
                    Task { await syncService.sync(context: modelContext) }
                }
            }
        }
    }
}

private struct RecipeRow: View {
    let recipe: Recipe

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(recipe.title)
                .font(.headline)
            Text(recipe.createdAt, format: .dateTime.month().day().year())
                .font(.caption)
                .foregroundStyle(.secondary)
        }
        .padding(.vertical, 2)
    }
}

#Preview {
    KitchenView()
        .modelContainer(for: Recipe.self, inMemory: true)
}
