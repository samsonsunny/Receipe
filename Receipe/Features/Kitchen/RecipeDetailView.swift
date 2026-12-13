import SwiftUI
import SwiftData

struct RecipeDetailView: View {
    let recipe: Recipe

    private var ingredientLines: [String] {
        recipe.ingredients
            .components(separatedBy: .newlines)
            .map { $0.trimmingCharacters(in: .whitespaces) }
            .filter { !$0.isEmpty }
    }

    var body: some View {
        List {
            if !ingredientLines.isEmpty {
                Section("Ingredients") {
                    ForEach(ingredientLines, id: \.self) { ingredient in
                        Text(ingredient)
                    }
                }
            }

            if !recipe.instructions.isEmpty {
                Section("Instructions") {
                    Text(recipe.instructions)
                }
            }
        }
        .navigationTitle(recipe.title)
        .navigationBarTitleDisplayMode(.inline)
    }
}
