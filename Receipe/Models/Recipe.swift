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

enum RecipeSchemaV2: VersionedSchema {
    static var versionIdentifier: Schema.Version { Schema.Version(2, 0, 0) }

    static var models: [any PersistentModel.Type] {
        [Recipe.self]
    }

    @Model
    final class Recipe {
        var uuid: String = ""
        var title: String
        var ingredients: String
        var instructions: String
        var createdAt: Date
        var updatedAt: Date = Date.distantPast
        var deleted: Bool = false
        var pending: Bool = true

        init(
            title: String,
            ingredients: String = "",
            instructions: String = "",
            createdAt: Date = .now,
            uuid: String = UUID().uuidString,
            updatedAt: Date? = nil,
            deleted: Bool = false,
            pending: Bool = true
        ) {
            self.uuid = uuid
            self.title = title
            self.ingredients = ingredients
            self.instructions = instructions
            self.createdAt = createdAt
            self.updatedAt = updatedAt ?? createdAt
            self.deleted = deleted
            self.pending = pending
        }
    }
}

typealias Recipe = RecipeSchemaV2.Recipe

enum RecipeMigrationPlan: SchemaMigrationPlan {
    static var schemas: [any VersionedSchema.Type] {
        [RecipeSchemaV1.self, RecipeSchemaV2.self]
    }

    static var stages: [MigrationStage] {
        [migrateV1toV2]
    }

    static let migrateV1toV2 = MigrationStage.custom(
        fromVersion: RecipeSchemaV1.self,
        toVersion: RecipeSchemaV2.self,
        willMigrate: nil,
        didMigrate: { context in
            let recipes = try context.fetch(FetchDescriptor<RecipeSchemaV2.Recipe>())
            for recipe in recipes {
                if recipe.uuid.isEmpty {
                    recipe.uuid = UUID().uuidString
                }
                if recipe.updatedAt == .distantPast {
                    recipe.updatedAt = recipe.createdAt
                }
            }
            try context.save()
        }
    )
}
