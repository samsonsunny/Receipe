import Foundation
import SwiftData

@Observable
final class AddRecipeViewModel {
    var title = ""
    var ingredients = ""
    var instructions = ""

    var canSave: Bool {
        !title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
    }

    func save(in context: ModelContext) -> Bool {
        guard canSave else { return false }

        let recipe = Recipe(
            title: title.trimmingCharacters(in: .whitespacesAndNewlines),
            ingredients: ingredients.trimmingCharacters(in: .whitespacesAndNewlines),
            instructions: instructions.trimmingCharacters(in: .whitespacesAndNewlines)
        )

        context.insert(recipe)

        do {
            try context.save()
            return true
        } catch {
            context.rollback()
            return false
        }
    }
}
