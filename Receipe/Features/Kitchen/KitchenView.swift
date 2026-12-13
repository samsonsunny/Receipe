import SwiftUI
import SwiftData

struct KitchenView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \Recipe.createdAt, order: .reverse) private var recipes: [Recipe]

    @State private var viewModel = KitchenViewModel()
    @State private var isAddingRecipe = false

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
                        }
                    }
                }
            }
            .navigationTitle("My Kitchen")
            .toolbar {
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
