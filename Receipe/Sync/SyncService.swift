import Foundation
import SwiftData

struct RecipeSyncDTO: Codable {
    let id: String
    let title: String
    let ingredients: String
    let instructions: String
    let createdAt: String
    let updatedAt: String
    let deleted: Bool

    var createdDate: Date { ISO8601.receipeParse(createdAt) ?? .distantPast }
    var updatedDate: Date { ISO8601.receipeParse(updatedAt) ?? .distantPast }
}

struct RecipeListDTO: Codable {
    let cursor: Int
    let recipes: [RecipeSyncDTO]
}

struct RecipeWriteRequest: Encodable {
    let title: String
    let ingredients: String
    let instructions: String
    let createdAt: String
    let updatedAt: String
    let deleted: Bool
}

enum ISO8601 {
    static let fractional: ISO8601DateFormatter = {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        return formatter
    }()

    static let plain: ISO8601DateFormatter = {
        let formatter = ISO8601DateFormatter()
        formatter.formatOptions = [.withInternetDateTime]
        return formatter
    }()

    static func receipeParse(_ string: String) -> Date? {
        fractional.date(from: string) ?? plain.date(from: string)
    }

    static func receipeString(_ date: Date) -> String {
        fractional.string(from: date)
    }
}

enum SyncError: Error {
    case badResponse
}

final class SyncService {
    private let defaults: UserDefaults
    private let session: URLSession
    private var isSyncing = false

    init(defaults: UserDefaults = .standard, session: URLSession = .shared) {
        self.defaults = defaults
        self.session = session
    }

    var baseURL: String {
        defaults.string(forKey: Keys.baseURL) ?? ""
    }

    var token: String {
        defaults.string(forKey: Keys.token) ?? ""
    }

    var cursor: Int {
        defaults.integer(forKey: Keys.cursor)
    }

    var isConfigured: Bool {
        !normalizedBaseURL.isEmpty && !token.isEmpty
    }

    private var normalizedBaseURL: String {
        normalize(baseURL)
    }

    func save(baseURL: String, token: String) {
        let previous = normalizedBaseURL
        defaults.set(normalize(baseURL), forKey: Keys.baseURL)
        defaults.set(token.trimmingCharacters(in: .whitespacesAndNewlines), forKey: Keys.token)
        if normalizedBaseURL != previous {
            defaults.set(0, forKey: Keys.cursor)
        }
    }

    @MainActor
    func sync(context: ModelContext) async {
        guard !isSyncing, isConfigured else { return }
        isSyncing = true
        defer { isSyncing = false }

        let base = normalizedBaseURL

        guard let pull = try? await fetchList(base: base, since: cursor) else { return }
        apply(pull.recipes, context: context)
        saveContext(context)
        defaults.set(pull.cursor, forKey: Keys.cursor)

        let pendingDescriptor = FetchDescriptor<Recipe>(predicate: #Predicate { $0.pending == true })
        let pending = (try? context.fetch(pendingDescriptor)) ?? []
        for recipe in pending {
            let success: Bool
            if recipe.deleted {
                success = (try? await sendDelete(base: base, id: recipe.uuid)) != nil
            } else {
                success = (try? await sendPut(base: base, recipe: recipe)) != nil
            }
            if success {
                recipe.pending = false
            }
        }
        saveContext(context)

        guard let second = try? await fetchList(base: base, since: cursor) else { return }
        apply(second.recipes, context: context)
        saveContext(context)
        defaults.set(second.cursor, forKey: Keys.cursor)
    }

    private func apply(_ dtos: [RecipeSyncDTO], context: ModelContext) {
        for dto in dtos {
            let id = dto.id
            let descriptor = FetchDescriptor<Recipe>(predicate: #Predicate { $0.uuid == id })
            let existing = ((try? context.fetch(descriptor)) ?? []).first
            let serverUpdated = dto.updatedDate

            if let existing {
                if dto.deleted {
                    context.delete(existing)
                } else if serverUpdated >= existing.updatedAt {
                    existing.title = dto.title
                    existing.ingredients = dto.ingredients
                    existing.instructions = dto.instructions
                    existing.createdAt = dto.createdDate
                    existing.updatedAt = serverUpdated
                    existing.deleted = false
                    existing.pending = false
                }
            } else if !dto.deleted {
                let recipe = Recipe(
                    title: dto.title,
                    ingredients: dto.ingredients,
                    instructions: dto.instructions,
                    createdAt: dto.createdDate,
                    uuid: dto.id,
                    updatedAt: serverUpdated,
                    deleted: false,
                    pending: false
                )
                context.insert(recipe)
            }
        }
    }

    private func fetchList(base: String, since: Int) async throws -> RecipeListDTO {
        var components = URLComponents(string: "\(base)/recipes")
        components?.queryItems = [URLQueryItem(name: "since", value: String(since))]
        guard let url = components?.url else { throw SyncError.badResponse }

        var request = URLRequest(url: url)
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")

        let (data, response) = try await session.data(for: request)
        try validate(response)
        return try JSONDecoder().decode(RecipeListDTO.self, from: data)
    }

    private func sendPut(base: String, recipe: Recipe) async throws {
        guard let url = URL(string: "\(base)/recipes/\(recipe.uuid)") else {
            throw SyncError.badResponse
        }
        var request = URLRequest(url: url)
        request.httpMethod = "PUT"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")

        let body = RecipeWriteRequest(
            title: recipe.title,
            ingredients: recipe.ingredients,
            instructions: recipe.instructions,
            createdAt: ISO8601.receipeString(recipe.createdAt),
            updatedAt: ISO8601.receipeString(recipe.updatedAt),
            deleted: recipe.deleted
        )
        request.httpBody = try JSONEncoder().encode(body)

        let (_, response) = try await session.data(for: request)
        try validate(response)
    }

    private func sendDelete(base: String, id: String) async throws {
        guard let url = URL(string: "\(base)/recipes/\(id)") else {
            throw SyncError.badResponse
        }
        var request = URLRequest(url: url)
        request.httpMethod = "DELETE"
        request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization")

        let (_, response) = try await session.data(for: request)
        try validate(response)
    }

    private func validate(_ response: URLResponse) throws {
        guard let http = response as? HTTPURLResponse, (200..<300).contains(http.statusCode) else {
            throw SyncError.badResponse
        }
    }

    private func saveContext(_ context: ModelContext) {
        do {
            try context.save()
        } catch {
            context.rollback()
        }
    }

    private func normalize(_ input: String) -> String {
        var value = input.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !value.isEmpty else { return "" }
        if !value.lowercased().hasPrefix("http://") && !value.lowercased().hasPrefix("https://") {
            value = "http://" + value
        }
        while value.hasSuffix("/") {
            value.removeLast()
        }
        return value
    }

    private enum Keys {
        static let baseURL = "receipe.sync.baseURL"
        static let token = "receipe.sync.token"
        static let cursor = "receipe.sync.cursor"
    }
}
