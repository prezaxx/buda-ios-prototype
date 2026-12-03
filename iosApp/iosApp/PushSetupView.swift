import SwiftUI

@MainActor struct PushSetupView: View {
    @ObservedObject private var service = CloudNotifications.shared
    private let site = URL(string: CloudNotifications.origin)!
    var body: some View {
        List {
            Section {
                Label("Połącz raz. Korzystaj w Budzie.", systemImage: "bell.badge.fill")
                    .font(.title2.bold()).foregroundStyle(.teal)
                Text("Sesja dziennika jest szyfrowana i przesyłana bezpośrednio do Twojego konta powiadomień. Nie wybierasz kluczy ani nie eksportujesz plików.")
                Button(service.connected ? "Połącz ponownie / zmień konto" : "Połącz z Budą — bez plików") {
                    service.pair()
                }.disabled(service.busy)
                Text("W oknie logowania użyj klucza dostępu dodatku (Face ID), zaznacz zgodę na połączenie dziennika i wróć do Budy.")
                    .font(.footnote)
            }
            Section("Stan połączenia") {
                Text(service.connectionSummary)
                if service.busy { ProgressView("Synchronizacja…") }
                if !service.sessionSyncMessage.isEmpty { Text(service.sessionSyncMessage).foregroundStyle(.orange) }
                if !service.message.isEmpty { Text(service.message).foregroundStyle(.orange) }
                Button("Sprawdź połączenie") { Task { await service.refresh(forceSessionSync: true) } }.disabled(service.busy)
                if let c = service.connection, c.hasSession {
                    Button(c.enabled ? "Wstrzymaj sprawdzanie" : "Włącz automatyczne sprawdzanie") {
                        Task { await service.setChecking(!c.enabled) }
                    }.disabled(service.busy)
                }
                NavigationLink("Historia i szczegóły zmian") { CloudNotificationView(batch: nil) }
            }
            Section("Jednorazowa zgoda iPhone’a") {
                Text("Przy instalacji przez bezpłatne AltStore banery odbiera dodatek Web Push. Dodaj go do ekranu początkowego, uruchom z jego ikony i włącz powiadomienia. iOS wymaga tej czynności — Buda nie może wyrazić zgody za Ciebie.")
                Link("Otwórz dodatek powiadomień", destination: site)
                Text("Zaloguj się do tego samego konta co podczas łączenia Budy. Późniejsze odnowienia sesji nie wymagają plików ani ponownego importu.").font(.footnote)
            }
            Section("Zapamiętanie logowania") {
                Text("Na ekranie logowania lub przy odnawianiu wiadomości zaznacz zapamiętanie hasła. Hasło pozostaje w pęku kluczy iPhone’a; serwer powiadomień otrzymuje tylko zaszyfrowaną sesję. Wylogowanie usuwa hasło z Budy.")
                Text("Przy wygaśnięciu sesji Buda podejmuje ograniczone próby odnowienia, gdy działa na odblokowanym telefonie. Zmiana hasła, CAPTCHA lub zgoda eduVULCAN może wymagać Twojej reakcji.")
            }
            Section("Jak działają alerty") {
                Text("Serwer sprawdza dziennik również po zamknięciu Budy, dopóki sesja jest ważna. Pierwszy odczyt ustala stan początkowy bez powiadomień o starych wpisach. Pełny cykl dla dwóch uczniów może potrwać około 50 minut.")
                Text("Banery pokazują szczegóły zdarzeń. Dotknięcie próbuje otworzyć zakładkę Powiadomienia w Budzie. Odbiór zależy od zgody, sieci i ustawień iOS.")
                Text("Wylogowanie z Budy nie usuwa sesji przekazanej wcześniej na serwer. Dostęp serwera usuniesz przez Odłącz dziennik w dodatku.").font(.footnote)
            }
        }
        .navigationTitle("Połączenie powiadomień")
        .task { await service.refresh() }
    }
}
