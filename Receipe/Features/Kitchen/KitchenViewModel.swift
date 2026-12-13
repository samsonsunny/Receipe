import Foundation
import SwiftData

@Observable
final class KitchenViewModel {
    func delete(at offsets: IndexSet, from recipes: [Recipe], in context: ModelContext) {
        for index in offsets {
            context.delete(recipes[index])
        }

        do {
            try context.save()
        } catch {
            context.rollback()
        }
    }
}
