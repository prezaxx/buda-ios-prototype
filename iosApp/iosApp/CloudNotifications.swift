import SwiftUI
import AuthenticationServices
import CryptoKit
import Security
import Network
import ComposeApp

@MainActor final class CloudNotificationRoute: ObservableObject {
    static let shared = CloudNotificationRoute()
    @Published var batch: String?
}
@MainActor final class CloudNotifications: NSObject, ObservableObject, ASWebAuthenticationPresentationContextProviding {
    static let shared = CloudNotifications()
    static let origin = "https://buda-push-pilot.prezaxx-buda.workers.dev"
    @Published var entries: [CloudChange] = []
    @Published var readIDs: Set<String> = []
    private let readsVault = KeychainVault(account: "cloud-history-reads-v1")
    private let cacheVault = KeychainVault(account: "cloud-history-cache-v1")
    var unreadCount: Int { entries.filter { !readIDs.contains($0.id) }.count }
    func markRead(_ changes: [CloudChange]) {
        let next = readIDs.union(changes.map(\.id)).intersection(Set(entries.map(\.id)))
        guard let data = try? JSONEncoder().encode(CloudReadState(ids: next)),
              let text = String(data: data, encoding: .utf8), readsVault.write(value: text) else {
            message = "Nie udało się zapisać oznaczenia przeczytania."; return
        }
        readIDs = next; updateBadge()
    }
    private func updateBadge() { NativeNavigation.shared.setUnreadCount(count: Int32(unreadCount)) }
    private func clearHistory() {
        entries = []; readIDs = []; _ = readsVault.clear(); _ = cacheVault.clear(); updateBadge()
    }
    @Published var busy = false
    @Published var message = ""
    @Published var connected = false
    @Published var lastCheck: String?
    @Published var connection: CloudConnection?
    @Published var needsPairingConsent = false
    private let networkMonitor = NWPathMonitor()
    private var retryTask: Task<Void, Never>?
    private var retryCount = 0
    private var wasOffline = false
    var connectionSummary: String {
        guard connected else { return "Połącz Budę z kontem powiadomień." }
        guard let c = connection else { return "Sprawdzam połączenie z serwerem…" }
        if !c.hasSession { return "Dziennik nie jest jeszcze połączony." }
        if !c.enabled { return "Automatyczne sprawdzanie jest wstrzymane." }
        if c.subscriptions == 0 { return "Brak aktywnego odbiorcy push. Włącz powiadomienia z ikony dodatku." }
        return "Dziennik połączony • aktywne urządzenia: \(c.subscriptions)"
    }
    private func scheduleRetry() {
        guard retryTask == nil, retryCount < 3, connected else { return }
        let delay: UInt64 = [15, 45, 120][retryCount]
        retryCount += 1
        let attempt = generation
        retryTask = Task { @MainActor in
            do { try await Task.sleep(nanoseconds: delay * 1_000_000_000) } catch { return }
            self.retryTask = nil
            guard self.generation == attempt else { return }
            await self.refresh(forceSessionSync: true)
        }
    }
    private func requestSessionRecovery() {
        NativeNavigation.shared.renewSession()
    }
    func setChecking(_ enabled: Bool) async {
        guard !busy, let token = validToken else { return }
        busy = true
        let attempt = generation
        do {
            var request = URLRequest(url: URL(string: Self.origin + "/api/native/enabled")!)
            request.httpMethod = "POST"
            request.setValue("Bearer " + token, forHTTPHeaderField: "Authorization")
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = try JSONSerialization.data(withJSONObject: ["enabled": enabled])
            request.timeoutInterval = 20
            let (_, response) = try await URLSession.shared.data(for: request)
            guard generation == attempt else { return }
            if (response as? HTTPURLResponse)?.statusCode == 403 {
                needsPairingConsent = true
                message = "Połącz ponownie i zezwól Budzie na zarządzanie sprawdzaniem."
                busy = false; return
            } else if (response as? HTTPURLResponse)?.statusCode != 200 { throw URLError(.badServerResponse) }
            busy = false
            await refresh()
        } catch {
            if generation == attempt { busy = false; message = "Nie udało się zmienić sprawdzania. Ponów po odzyskaniu internetu." }
        }
    }
    private let vault = KeychainVault(account: "cloud-history-token-v1")
    private var authentication: ASWebAuthenticationSession?
    private var generation = UUID()
    @Published var sessionSyncMessage = ""
    private var sessionSyncing = false
    private var sessionSyncPending = false
    private var sessionForcePending = false
    private var sessionSyncTask: Task<Void, Never>?
    private let sessionSyncVault = KeychainVault(account: "cloud-session-sync-v1")
    func sessionDidChange() {
        if sessionSyncing { sessionSyncPending = true; return }
        sessionSyncTask?.cancel()
        sessionSyncTask = Task { @MainActor in
            do { try await Task.sleep(nanoseconds: 1_000_000_000) } catch { return }
            sessionSyncTask = nil
            let force = sessionForcePending; sessionForcePending = false
            await synchronizeSession(force: force)
        }
    }
    private func synchronizeSession(force: Bool = false) async {
        if sessionSyncing {
            if force { sessionSyncPending = true; sessionForcePending = true }
            return
        }
        guard let token = validToken else { return }
        guard let raw = KeychainVault().read(), raw != "KEYCHAIN_UNAVAILABLE" else { return }
        let stamp = encode(Data(SHA256.hash(data: Data((token + raw).utf8))))
        guard force || sessionSyncVault.read() != stamp else { return }
        sessionSyncing = true
        let attempt = generation
        defer {
            sessionSyncing = false
            if sessionSyncPending { sessionSyncPending = false; sessionDidChange() }
        }
        do {
            var keyRequest = URLRequest(url: URL(string: Self.origin + "/api/native/session-key")!)
            keyRequest.setValue("Bearer " + token, forHTTPHeaderField: "Authorization")
            keyRequest.timeoutInterval = 20
            keyRequest.cachePolicy = .reloadIgnoringLocalCacheData
            let (key, keyResponse) = try await URLSession.shared.data(for: keyRequest)
            guard generation == attempt, validToken == token else { return }
            guard (keyResponse as? HTTPURLResponse)?.statusCode == 200 else { throw URLError(.badServerResponse) }
            let encrypted = try PushSessionExport.encrypt(session: raw, keyFile: key)
            var request = URLRequest(url: URL(string: Self.origin + "/api/native/session?verify=1")!)
            request.httpMethod = "POST"
            request.setValue("Bearer " + token, forHTTPHeaderField: "Authorization")
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = encrypted; request.timeoutInterval = 35
            let (responseData, response) = try await URLSession.shared.data(for: request)
            guard generation == attempt, validToken == token else { return }
            guard (response as? HTTPURLResponse)?.statusCode == 200 else {
                if (response as? HTTPURLResponse)?.statusCode == 409 {
                    struct ServerError: Decodable { let error: String }
                    let code = (try? JSONDecoder().decode(ServerError.self, from: responseData))?.error
                    needsPairingConsent = code == "SESSION_LINK_REQUIRED" || code == "SESSION_NOT_LINKED"
                    sessionSyncMessage = needsPairingConsent
                        ? "Połącz ponownie i potwierdź zgodę na automatyczne połączenie dziennika. Plik nie jest potrzebny."
                        : "To konto powiadomień ma inny dziennik. Połącz właściwe konto; nie zastąpimy jego danych automatycznie."
                    return
                }
                throw URLError(.badServerResponse)
            }
            struct Verification: Decodable { let checked: Int; let failed: Int; let pending: Int }
            struct SyncResult: Decodable { let verification: Verification? }
            let result = try JSONDecoder().decode(SyncResult.self, from: responseData)
            if let verification = result.verification, verification.failed == 0 && verification.pending == 0 {
                _ = sessionSyncVault.write(value: stamp)
                sessionSyncMessage = ""; needsPairingConsent = false
            } else {
                _ = sessionSyncVault.clear()
                sessionSyncMessage = "Sesja przesłana, lecz skrzynka wymaga odnowienia. Buda użyje zapamiętanego logowania, jeśli je włączono; inaczej odnów dostęp w Wiadomościach."
                requestSessionRecovery()
            }
            if KeychainVault().read() != raw { sessionDidChange() }
        } catch {
            if generation == attempt && !Task.isCancelled {
                sessionSyncMessage = "Sesja zapisana na telefonie. Ponowię synchronizację po odzyskaniu połączenia."
                scheduleRetry()
            }
        }
    }
    override init() {
        super.init()
        connected = validToken != nil
        networkMonitor.pathUpdateHandler = { [weak self] path in
            let online = path.status == .satisfied
            Task { @MainActor in
                guard let self else { return }
                if !online { self.wasOffline = true }
                else if self.wasOffline {
                    self.wasOffline = false; self.retryCount = 0
                    self.retryTask?.cancel(); self.retryTask = nil
                    await self.refresh(forceSessionSync: true)
                }
            }
        }
        networkMonitor.start(queue: DispatchQueue(label: "buda.connection"))

        if connected {
            if let raw = readsVault.read(), let state = try? JSONDecoder().decode(CloudReadState.self, from: Data(raw.utf8)) { readIDs = state.ids }
            if let raw = cacheVault.read(), let state = try? JSONDecoder().decode(CloudHistory.self, from: Data(raw.utf8)) { entries = state.history; lastCheck = state.lastCheck }
        }
        updateBadge()
    }
    private var validToken: String? {
        guard let t = vault.read(), t.count == 43, t != "KEYCHAIN_UNAVAILABLE" else { return nil }
        return t
    }
    func presentationAnchor(for session: ASWebAuthenticationSession) -> ASPresentationAnchor {
        UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows).first(where: \.isKeyWindow) ?? ASPresentationAnchor()
    }
    private func random() -> String {
        var bytes = [UInt8](repeating: 0, count: 32)
        guard SecRandomCopyBytes(kSecRandomDefault, bytes.count, &bytes) == errSecSuccess else { return "" }
        return encode(Data(bytes))
    }
    private func encode(_ data: Data) -> String {
        data.base64EncodedString().replacingOccurrences(of: "+", with: "-").replacingOccurrences(of: "/", with: "_").replacingOccurrences(of: "=", with: "")
    }
    func pair() {
        guard !busy else { return }
        let verifier = random(), state = random()
        guard !verifier.isEmpty, !state.isEmpty else { message = "Nie udało się rozpocząć połączenia."; return }
        let challenge = encode(Data(SHA256.hash(data: Data(verifier.utf8))))
        let url = URL(string: Self.origin + "/?native=1&setup=1&challenge=" + challenge + "&state=" + state)!
        busy = true; message = ""
        let attempt = generation
        let session = ASWebAuthenticationSession(url: url, callbackURLScheme: "budadiary") { [weak self] url, error in
            Task { @MainActor in
                guard let self, self.generation == attempt else { return }
                self.authentication = nil
                guard let url, url.host == "paired",
                      let parts = URLComponents(url: url, resolvingAgainstBaseURL: false),
                      parts.queryItems?.first(where: { $0.name == "state" })?.value == state,
                      let code = parts.queryItems?.first(where: { $0.name == "code" })?.value else {
                    self.busy = false; self.message = "Łączenie anulowano. Możesz spróbować ponownie."; return
                }
                do {
                    var request = URLRequest(url: URL(string: Self.origin + "/api/native/token")!)
                    request.httpMethod = "POST"
                    request.setValue("application/json", forHTTPHeaderField: "Content-Type")
                    request.httpBody = try JSONSerialization.data(withJSONObject: ["code": code, "verifier": verifier])
                    let (data, response) = try await URLSession.shared.data(for: request)
                    guard self.generation == attempt else { return }
                    struct Grant: Decodable { let token: String }
                    guard (response as? HTTPURLResponse)?.statusCode == 200 else { throw URLError(.userAuthenticationRequired) }
                    let grant = try JSONDecoder().decode(Grant.self, from: data)
                    guard grant.token.count == 43, self.vault.write(value: grant.token) else { throw URLError(.cannotWriteToFile) }
                    self.clearHistory(); self.connected = true; self.busy = false
                    self.needsPairingConsent = false; self.retryCount = 0
                    _ = self.sessionSyncVault.clear()
                    await self.refresh()
                } catch {
                    self.busy = false; self.message = "Nie udało się połączyć historii. Spróbuj ponownie po odblokowaniu iPhone’a."
                }
            }
        }
        session.presentationContextProvider = self
        session.prefersEphemeralWebBrowserSession = false
        authentication = session
        if !session.start() { busy = false; authentication = nil; message = "Nie udało się otworzyć logowania." }
    }
    func refresh(forceSessionSync: Bool = false) async {
        guard !busy else { return }
        guard let token = validToken else { connected = false; return }
        busy = true
        let attempt = generation
        defer { if generation == attempt { busy = false } }
        // A foreground refresh must not read stale history while a Keychain-triggered
        // upload is still verifying the mailboxes.
        while sessionSyncing {
            do { try await Task.sleep(nanoseconds: 100_000_000) } catch { return }
            guard generation == attempt, validToken == token else { return }
        }
        await synchronizeSession(force: forceSessionSync || !message.isEmpty)
        guard generation == attempt, validToken == token else { return }
        do {
            var request = URLRequest(url: URL(string: Self.origin + "/api/native/history")!)
            request.setValue("Bearer " + token, forHTTPHeaderField: "Authorization")
            request.timeoutInterval = 25
            request.cachePolicy = .reloadIgnoringLocalCacheData
            let (data, response) = try await URLSession.shared.data(for: request)
            guard generation == attempt else { return }
            if (response as? HTTPURLResponse)?.statusCode == 401 {
                _ = vault.clear(); connected = false; clearHistory(); message = "Dostęp wygasł. Połącz historię ponownie."; return
            }
            guard (response as? HTTPURLResponse)?.statusCode == 200 else { throw URLError(.badServerResponse) }
            let result = try JSONDecoder().decode(CloudHistory.self, from: data)
            entries = result.history; lastCheck = result.lastCheck; message = result.lastError ?? ""; connected = true
            connection = result.connection
            if result.lastError?.localizedCaseInsensitiveContains("wiadomo") == true { requestSessionRecovery() }
            if sessionSyncMessage.isEmpty { retryCount = 0; retryTask?.cancel(); retryTask = nil }
            if let encoded = try? JSONEncoder().encode(result), let text = String(data: encoded, encoding: .utf8) {
                if !cacheVault.write(value: text) { message = "Historia pobrana, ale zapis offline się nie udał." }
            }
            updateBadge()
        } catch {
            if generation == attempt && !Task.isCancelled { message = "Nie udało się odświeżyć historii. Ponowię połączenie automatycznie."; scheduleRetry() }
        }
    }
    func disconnect() {
        let old = validToken
        retryTask?.cancel(); retryTask = nil; retryCount = 0; connection = nil; needsPairingConsent = false
        sessionSyncTask?.cancel(); sessionSyncTask = nil; sessionSyncPending = false; sessionForcePending = false
        _ = sessionSyncVault.clear(); sessionSyncMessage = ""
        generation = UUID(); authentication?.cancel(); authentication = nil
        _ = vault.clear(); clearHistory(); connected = false; busy = false; message = ""; lastCheck = nil
        if let old {
            Task {
                var request = URLRequest(url: URL(string: Self.origin + "/api/native/revoke")!)
                request.httpMethod = "POST"; request.setValue("Bearer " + old, forHTTPHeaderField: "Authorization")
                request.timeoutInterval = 15
                _ = try? await URLSession.shared.data(for: request)
            }
        }
    }
}
@MainActor struct CloudNotificationView: View {
    @ObservedObject private var service = CloudNotifications.shared
    @ObservedObject private var route = CloudNotificationRoute.shared
    @Environment(\.scenePhase) private var phase
    @State var batch: String?
    @State private var query = ""
    @State private var student = ""
    @State private var category = ""
    @State private var unreadOnly = false
    @State private var filters = false
    private var filtered: [CloudChange] {
        filteredCloudChanges(service.entries, student: student, category: category, query: query, unreadOnly: unreadOnly, readIDs: service.readIDs, batch: batch)
    }
    private var groups: [(String,[CloudChange])] {
        Dictionary(grouping: filtered) { cloudDate($0.at, time: false) }.map { ($0.key,$0.value) }.sorted { ($0.1.first?.at ?? "") > ($1.1.first?.at ?? "") }
    }
    var body: some View {
        List {
            if !service.connected {
                Section {
                    Label("Połącz powiadomienia", systemImage: "bell.badge.fill").font(.headline)
                    Button("Połącz z Budą — bez plików") { service.pair() }.disabled(service.busy)
                    Text("Użyj istniejącego klucza dostępu (Face ID) dodatku powiadomień. To nie jest plik JSON.").font(.footnote)
                }
            }
            if service.busy { ProgressView("Odświeżanie…") }
            if !service.message.isEmpty { Text(service.message).font(.footnote).foregroundStyle(.orange) }
            if !service.sessionSyncMessage.isEmpty { Text(service.sessionSyncMessage).font(.footnote).foregroundStyle(.orange) }
            if service.connected {
                Section {
                    HStack {
                        Label("\(service.unreadCount) nowych", systemImage: "bell.badge").foregroundStyle(.indigo)
                        Spacer()
                        Button("Przeczytane") { service.markRead(filtered) }.disabled(filtered.isEmpty)
                    }
                    Text(service.connectionSummary).font(.footnote)
                    if service.needsPairingConsent { Button("Potwierdź połączenie dziennika") { service.pair() }.disabled(service.busy) }
                    if let c = service.connection, c.hasSession {
                        Button(c.enabled ? "Wstrzymaj sprawdzanie" : "Włącz automatyczne sprawdzanie") {
                            Task { await service.setChecking(!c.enabled) }
                        }.disabled(service.busy)
                    }
                    if let at = service.lastCheck { Text("Odczyt dziennika: " + cloudDate(at)).font(.caption).foregroundStyle(.secondary) }
                    if batch != nil { Button("Pokaż wszystkie powiadomienia") { batch = nil; route.batch = nil } }
                }
                if filters {
                    Section("Filtry") {
                        Picker("Uczeń", selection: $student) {
                            Text("Wszyscy").tag("")
                            ForEach(Array(Set(service.entries.map(\.student))).sorted(), id: \.self) { Text($0).tag($0) }
                        }
                        Picker("Rodzaj", selection: $category) {
                            Text("Wszystkie").tag("")
                            ForEach(Array(Set(service.entries.map(\.category))).sorted(), id: \.self) { Text($0).tag($0) }
                        }
                        Toggle("Tylko nieprzeczytane", isOn: $unreadOnly)
                        Button("Wyczyść filtry") { student = ""; category = ""; query = ""; unreadOnly = false; batch = nil; route.batch = nil }
                    }
                }
                if filtered.isEmpty && !service.busy {
                    Text(batch == nil ? "Brak zdarzeń pasujących do filtrów." : "To powiadomienie nie znajduje się w ostatnich 100 zmianach połączonego konta. Pokaż całą historię.").foregroundStyle(.secondary)
                }
                ForEach(groups, id: \.0) { group in
                    Section(group.0) {
                        ForEach(group.1) { entry in
                            NavigationLink {
                                CloudChangeDetail(entry: entry).onAppear { service.markRead([entry]) }
                            } label: {
                                HStack(alignment: .top, spacing: 12) {
                                    Image(systemName: cloudIcon(entry.category)).font(.title3).foregroundStyle(.indigo)
                                        .frame(width: 40, height: 40).background(Color.indigo.opacity(0.12), in: Circle())
                                    VStack(alignment: .leading, spacing: 5) {
                                        HStack {
                                            Text(entry.category).font(.headline)
                                            if !service.readIDs.contains(entry.id) { Circle().fill(Color.indigo).frame(width: 7, height: 7) }
                                            Spacer()
                                        }
                                        Text((entry.before == nil ? "Nowe: " : "Zmiana: ") + [entry.after.title, entry.after.details].compactMap { $0 }.joined(separator: " • ")).lineLimit(3)
                                        Text(entry.student + " • " + cloudDate(entry.at)).font(.caption).foregroundStyle(.secondary)
                                    }
                                }.padding(.vertical, 5)
                            }
                        }
                    }
                }
            }
            Section("Historia i ustawienia") {
                NavigationLink("Zmiany wykryte na iPhonie") { GradeHistoryView() }
                NavigationLink("Ustawienia powiadomień") { NotificationSettingsView() }
                if service.connected { Button("Odłącz historię na tym iPhonie", role: .destructive) { service.disconnect() } }
                Text("Historia obejmuje ostatnie 100 zmian serwera. Odłączenie historii nie wyłącza Web Push.").font(.caption)
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle("Powiadomienia").navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) {
                Button { filters.toggle() } label: { Image(systemName: "line.3.horizontal.decrease.circle") }.accessibilityLabel("Filtry powiadomień")
            }
        }
        .searchable(text: $query, prompt: "Uczeń, przedmiot lub temat")
        .task { await service.refresh() }
        .refreshable { await service.refresh(forceSessionSync: true) }
        .onChange(of: route.batch) { value in batch = value; student = ""; category = ""; unreadOnly = false; query = "" }
        .onChange(of: phase) { value in if value == .active { Task { await service.refresh() } } }
    }
}
private func cloudDate(_ raw: String, time: Bool = true) -> String {
    let parser = ISO8601DateFormatter(); parser.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
    guard let date = parser.date(from: raw) ?? ISO8601DateFormatter().date(from: raw) else { return raw }
    return date.formatted(date: .abbreviated, time: time ? .shortened : .omitted)
}
private func cloudIcon(_ category: String) -> String {
    let value = category.lowercased()
    if value.contains("ocen") { return "graduationcap" }
    if value.contains("wiadomo") { return "envelope" }
    if value.contains("plan") || value.contains("zaj") { return "calendar" }
    if value.contains("frekw") { return "person.badge.clock" }
    if value.contains("sprawdz") { return "checklist" }
    return "bell"
}
private struct CloudChangeDetail: View {
    let entry: CloudChange
    var body: some View {
        List {
            Section(entry.category) {
                Text(entry.student).font(.headline)
                Text(entry.after.title ?? "").font(.title3.bold())
                Text(entry.after.details ?? "").textSelection(.enabled)
                if let date = entry.after.date, !date.isEmpty { Text("Termin / data wpisu: " + date).font(.footnote) }
            }
            if let before = entry.before {
                Section("Przed zmianą") {
                    Text(before.title ?? "")
                    Text(before.details ?? "").textSelection(.enabled)
                }
            }
            Section { Text("Wykryto: " + cloudDate(entry.at)) }
        }.navigationTitle("Szczegóły").navigationBarTitleDisplayMode(.inline)
    }
}
