import Foundation
import SwiftData

enum RecipeSchemaV1: VersionedSchema {
    static var versionIdentifier: Schema.Version { Schema.Version(1, 0, 0) }

    static var models: [any PersistentModel.Type] {
        [Recipe.self]
    }

    @Model
    final class Recipe {
        var title: String
        var ingredients: String
        var instructions: String
        var createdAt: Date

        init(
            title: String,
            ingredients: String = "",
            instructions: String = "",
            createdAt: Date = .now
        ) {
            self.title = title
            self.ingredients = ingredients
            self.instructions = instructions
            self.createdAt = createdAt
        }
    }
}

typealias Recipe = RecipeSchemaV1.Recipe

enum RecipeMigrationPlan: SchemaMigrationPlan {
    static var schemas: [any VersionedSchema.Type] {
        [RecipeSchemaV1.self]
    }

    static var stages: [MigrationStage] {
        []
    }
}
