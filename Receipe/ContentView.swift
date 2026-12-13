import SwiftUI

struct ContentView: View {
    var body: some View {
        KitchenView()
    }
}

#Preview {
    ContentView()
        .modelContainer(for: Recipe.self, inMemory: true)
}
