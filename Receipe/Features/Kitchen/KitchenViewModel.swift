import Foundation
import SwiftData

@Observable
final class KitchenViewModel {
    func delete(at offsets: IndexSet, from recipes: [Recipe], in context: ModelContext) {
        for index in offsets {
            let recipe = recipes[index]
            recipe.deleted = true
            recipe.updatedAt = .now
            recipe.pending = true
        }

        do {
            try context.save()
        } catch {
            context.rollback()
        }
    }
}
