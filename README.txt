BUDA iOS 0.18.2 (build 26) — odwołane lekcje i skutek nieobecności

- Plan rozpoznaje także nieobecność głównego nauczyciela bez zastępcy,
  zgodnie z regułą już obecną w SDK, zamiast ogólnego Zmiana / zastępstwo.
- Szczegóły pokazują Skutek nieobecności oraz osobne skutki nieobecności
  drugiego i trzeciego nauczyciela. Sama nieobecność nauczyciela dodatkowego
  nie oznacza odwołania całej lekcji.
- Zachowane są uwagi, powód, opis i zdarzenie wpisane przy zmianie.
- Odwołane lekcje pozostają w planie, mają przekreślony tytuł i oznaczenie
  Odwołane. Nie są pokazywane jako trwająca lub następna lekcja.
- Szczegóły w siatce tygodnia można przewijać.
- Wydanie zawiera również poprawkę zapisanego hasła z 0.18.1.

Zainstaluj przez AltStore jako aktualizację. Otwórz Plan i odśwież dane;
stara kopia offline może zawierać poprzednie oznaczenia.
Nie usuwaj Budy ani dodatku powiadomień. Serwer Cloudflare: 0.3.1.
Powiadomienia: przerwa między sprawdzeniami konta wynosi teraz 1 minutę,
zamiast 5 minut. Nadal do 2 zakresów na podejście; przy jednym aktywnym
koncie i 2 uczniach pełny cykl to około 10 minut przy regularnym cron
i poprawnych odpowiedziach API. To nie jest gwarancja natychmiastowego odbioru.
Brak ciszy nocnej; osobne banery zdarzeń, pilny priorytet Web Push.
Niedostępny odbiorca ma własne ponawianie (1–5 minut), bez utraty kolejki
ani blokowania innych odbiorców. Odbiór na iPhonie wymaga potwierdzenia.
Walidacja: VALIDATION-0.18.2.txt. Zgłoszenie nie zawierało surowej odpowiedzi
konta użytkownika; poprawkę oparto na pominiętych polach i regule SDK.

ARCHIWUM:
=========

BUDA iOS 0.18.1 (build 25) — poprawka odnawiania wiadomości

Naprawiony błąd:
W 0.18.0 formularz pokazywał zapisany e-mail, lecz wymagał wpisania hasła
i zamykał się natychmiast po naciśnięciu Odnów, także po błędzie.

Teraz:
- Przy zapisanym logowaniu przycisk Odnów zapisanym hasłem odczytuje hasło
  bezpośrednio z Keychain. Hasło nie jest kopiowane do pola formularza.
- Wpisz inne dane pozwala ręcznie zmienić e-mail lub hasło.
- Formularz pozostaje otwarty podczas logowania i sprawdzania skrzynki.
- Zamyka się dopiero po skutecznym pobraniu wiadomości.
- Błąd pozostaje w formularzu; pusty formularz nie pozwala rozpocząć odnowienia.
- Świadoma próba użytkownika nie jest blokowana limitem automatycznych prób.
  Nadal sprawdzane jest przypisanie zapisanego logowania do konta ucznia.
- Rozróżniane są odrzucone dane, wymagana zgoda i niedostępne zapisane hasło.

Instalacja: aktualizacja IPA przez AltStore. Nie usuwaj Budy ani dodatku Web Push.
Wiadomości → Odnów dostęp → Odnów zapisanym hasłem.
Jeśli hasło nie było wcześniej zapisane, wpisz je raz i zaznacz Zapamiętaj logowanie.
Nie są potrzebne eksport ani import sesji. Serwer 0.3.0 pozostaje bez zmian.

Walidacja: patrz VALIDATION-0.18.1.txt. Rzeczywiste konto użytkownika wymaga
sprawdzenia na iPhonie; testy nie potwierdzają ważności jego sesji VULCAN.

ARCHIWUM:
=========
BUDA iOS 0.18.0 (build 24) — logowanie i połączenie bez plików

Nowe:
- Dobrowolne zapamiętanie e-maila i hasła wyłącznie w Keychain iPhone’a.
- Osobny schowek hasła: nie jest częścią eksportu, sesji Cloudflare ani danych offline.
- Automatyczne odnawianie dostępu do wiadomości i jawnie wygasłej sesji API.
- Weryfikacja ucznia/skrzynki, pojedyncze ponowienie odczytu, bez ponawiania wysyłania.
- Maksymalnie jedna automatyczna próba logowania na 10 minut; błędne hasło,
  CAPTCHA lub wymagana zgoda blokują dalsze próby do ręcznej aktualizacji danych.
- Połączenie z serwerem bez wyboru kluczy, eksportowania i importowania plików.
- Świadoma zgoda kluczem dostępu na pierwsze połączenie dziennika i sterowanie
  sprawdzaniem. Dawne uprawnienia historii nie są rozszerzane bez zgody.
- Aktywnie używane połączenie z Cloudflare odnawia ważność (90 dni nieaktywności).
- Ponawianie synchronizacji po odzyskaniu sieci i trzy ograniczone próby po błędzie.
- Stan sesji, liczba odbiorców push oraz wstrzymywanie/wznawianie w Budzie.

Po aktualizacji przez AltStore (nie usuwaj istniejącej Budy):
1. Wiadomości → Włącz automatyczne odnawianie dostępu.
   Podaj dane konta i zaznacz zapamiętanie logowania; zapis nastąpi po weryfikacji.
2. Powiadomienia → Ustawienia → Połączenie powiadomień.
   Jeżeli konto nie jest połączone albo potrzebujesz nowych uprawnień, wybierz
   Połącz z Budą, użyj istniejącego klucza dostępu i zaznacz zgodę na dziennik.
3. Dla nowego iPhone’a nadal trzeba jednorazowo dodać Web Push do ekranu
   początkowego i nadać zgodę na banery. Dotychczasowego dodatku nie usuwaj.

Ograniczenia:
Hasło pozostaje na telefonie, więc ponowne logowanie wymaga uruchomionej Budy
i odblokowanego iPhone’a. Serwer sprawdza samodzielnie tylko ważną sesję.
To nadal Web Push, nie natywne APNs. CAPTCHA, zmiana hasła lub nowa zgoda
eduVULCAN mogą wymagać działania użytkownika. Nie gwarantujemy pracy zawsze.
Częstotliwość serwera bez zmian: pełny cykl 2 uczniów około 50 minut.
Wylogowanie usuwa lokalne hasło i dane, ale nie unieważnia sesji serwera;
tę usuwa Odłącz dziennik w dodatku. Dane szkoły wymagają testu na iPhonie.

Weryfikacja wydania: 111 testów JVM + 55 serwera PASS; testy Swift i kompilacja IPA PASS.
CI: https://github.com/prezaxx/buda-ios-prototype/actions/runs/47087760796
Szczegóły: VALIDATION-0.18.txt.
Serwer wymagany do nowych opcji: buda-push-public 0.3.0.

ARCHIWUM — poniższe instrukcje opisują poprzednie wersje:
======================================================

BUDA iOS 0.17.2 (build 23) - poprawka synchronizacji powiadomien

Co zmieniono:
- Reczne odswiezenie Powiadomien wymusza ponowne przeslanie sesji,
  nawet jesli aplikacja uznawala ja wczesniej za zsynchronizowana.
- Serwer sprawdza dostep do maksymalnie dwoch skrzynek od razu po przeslaniu.
- Samo HTTP 200 nie oznacza juz, ze sesja wiadomosci dziala.
- Blad dostepu znika dopiero po poprawnym odczycie skrzynki na serwerze.
- Historia, zapisane zmiany i kolejka powiadomien pozostaja zachowane.

Instalacja:
Zainstaluj IPA przez AltStore jako aktualizacje istniejacej Budy.
Nie usuwaj aplikacji ani dodatku Web Push. Nie eksportuj ponownie pliku sesji.
Otworz Wiadomosci, a potem Powiadomienia i przeciagnij liste w dol.
Sprawdzenie obu skrzynek moze zajac kilkadziesiat sekund.
Jesli serwer nadal nie odczyta skrzynek, aplikacja pokaze komunikat weryfikacji;
nie traktujemy samego wyslania sesji jako potwierdzenia naprawy konta.

Wazne:
Automatyczna synchronizacja dotyczy juz polaczonego konta powiadomien.
Web Push nadal dostarcza banery; Buda otwiera ich historie i szczegoly.
Logowanie wymagane przez eduVULCAN nadal wymaga dzialania uzytkownika.
Nie zapisujemy ani nie wysylamy hasla eduVULCAN do serwera powiadomien.

Weryfikacja:
45 testow serwera PASS; wdrozony serwer 0.2.3.
CI iOS: https://github.com/prezaxx/buda-ios-prototype/actions/runs/46633118482
Kod aplikacji: f7b0e09 (plus dokumentacja wydania).
Test na rzeczywistym iPhonie i koncie eduVULCAN pozostaje do potwierdzenia.

Poprzednie wydania (historyczne instrukcje eksportu nie dotycza 0.17.2):

BUDA iOS 0.17.0 (build 21)
IPA: Buda-iOS-0.17.0-unsigned.ipa — aktualizacja przez AltStore.

Nowe:
- Dolny pasek: Start, Plan, Powiadomienia, Wiadomosci, Wiecej.
- Powiadomienia: historia serwera w zakladce aplikacji, filtry ucznia i kategorii,
  nieprzeczytane, licznik, grupowanie dni, szczegoly przed/po, kopia w Keychain.
- Plan: tygodniowa siatka z godzinami, odwolane lekcje, zastepstwa, rownolegle
  zajecia, szczegoly po dotknieciu oraz dotychczasowa lista dni.
- Zebrania, informacje szkoly, nauczyciele, jadlospis, lekcje planowane,
  osobne dodatkowe zajecia. Dane z endpointow juz obecnych w SDK.
- Ankiety: otwarcie modulu wskazanego przez szkole (moze wymagac logowania).
  Nie ma natywnego formularza ankiet ani nieudokumentowanego API odpowiedzi.
- Pulpit: oceny z kolorami nauczyciela, dzisiejsza frekwencja, pochwaly i uwagi,
  plan, sprawdziany i zadania. Zapisywana kolejnosc pulpitu i menu.
- Web Push: automatyczna proba otwarcia budadiary://notifications.
  Brak pytania, w ktorej aplikacji otwierac. iOS moze nadal wymagac potwierdzenia.
  Przycisk awaryjny pojawia sie, jesli system nie otworzy Budy.
  To nie APNs aplikacji; dodatek Web Push nadal musi byc zainstalowany.

Po aktualizacji:
Otworz Powiadomienia na dolnym pasku. Jesli historia byla polaczona w 0.16,
pozostaje polaczona. Inaczej uzyj istniejacego klucza dostepu Face ID.
Dostepnosc nowych modulow zalezy od szkoly i konta.
Ostatnie 100 zmian z serwera; dane modulow wymagaja sprawdzenia na koncie szkoly.

Poprzednia wersja:
BUDA iOS 0.16.0 (build 20)
IPA: Buda-iOS-0.16.0-unsigned.ipa (AltStore, aktualizacja).
Centrum zmian > Powiadomienia z banerow: polacz historie istniejacym
kluczem dostepu Cloudflare. Nie tworz drugiego konta.
Historia w aplikacji pokazuje zdarzenia wykryte na serwerze, ucznia,
kategorie, tresc i stan przed zmiana. Dostep tylko do odczytu, 90 dni.
Link z Web Push otwiera ekran z przyciskiem Otworz w Budzie.
iOS moze wymagac dodatkowego dotkniecia i potwierdzenia.
To nadal Web Push, nie natywny APNs. Nie usuwaj dodatku z ekranu.
Zainstalowanie aktualizacji nie wymaga ponownego eksportu sesji.
Po wylogowaniu z Budy polaczenie historii jest usuwane z telefonu.

Poprzednia wersja:
BUDA iOS 0.15.1 (build 19)
IPA: Buda-iOS-0.15.1-unsigned.ipa (AltStore, aktualizacja).
Reczne Sprawdz dziennik teraz dziala takze przy wylaczonych lokalnych
powiadomieniach. Postep i bledy sa widoczne w Centrum zmian.
Limit oczekiwania 35 sekund przy braku odpowiedzi.
Glowny przycisk Web Push prowadzi do nowego dodatku bez ChatGPT:
https://buda-push-pilot.prezaxx-buda.workers.dev
Stary dodatek jest osobno oznaczony jako wymagajacy ChatGPT.

MESSAGES_LOGIN_REQUIRED:
Otworz Wiadomosci w Budzie, wybierz Odnow dostep do wiadomosci,
zaloguj sie tym samym kontem eduVULCAN i sprawdz odbior listy.
Nastepnie pobierz klucz z nowego dodatku Cloudflare, zaszyfruj nim
aktualna sesje w Budzie i wczytaj plik na stronie Cloudflare.
Samo ponowne wczytanie starego pliku nie odnowi wygaslego logowania.
Haslo nie jest przechowywane na serwerze. Gdy dostawca wymaga nowego
logowania, konieczne jest odnowienie przez uzytkownika.
Daty starych wpisow historii nie zmieniaja sie od samego sprawdzenia.

CI PASS:
https://github.com/prezaxx/buda-ios-prototype/actions/runs/45411653354
Source: be8eb9b
Swift tests / Kotlin JVM / Xcode Release PASS.
IPA CRC, version 0.15.1, build 19 PASS.
SHA256: 414b98c4cd3dee2b27e590882d2bebb8f5c5f0f2ae005abbf81e5ba140034b50
Fizyczny test przycisku i odbior push na iPhonie pozostaja do potwierdzenia.

Poprzednie wydania:
BUDA iOS 0.15.0 (build 18) - sesja wiadomosci i wyglad

Instalacja: Buda-iOS-0.15.0-unsigned.ipa przez AltStore jako aktualizacja.

SSO LOGIN REQUIRED
Naprawiono utrate sposobu kodowania ciasteczek przy zapisie sesji.
Po odczycie wiadomosci odswiezone ciasteczka sa zapisywane w peku kluczy.
Najpierw wykorzystywana jest sesja domeny wiadomosci, przed pelnym SSO.
Jesli dostep wygasl:
1. Wejdz w Wiadomosci.
2. Wybierz Odnow dostep do wiadomosci.
3. Podaj e-mail i haslo TEGO SAMEGO konta eduVULCAN.
4. Po poprawnym odczycie zapisz nowa zaszyfrowana sesje i wczytaj ja
   w dodatku powiadomien. Sam eksport starej sesji nie odnowi logowania.
Haslo nie jest zapisywane. Nie usuwamy ocen podczas odnowienia.
Kod naprawiony i testowany; rzeczywiste odnowienie konta wymaga potwierdzenia.

WYGLAD
O aplikacji / Wyglad / Motyw: Jak iPhone, Jasny albo Ciemny.
Nowa paleta indygo, lagodniejsze karty i odswiezony naglowek dnia.
Kolory ocen od nauczycieli pozostaja zachowane.
Weryfikacja wizualna na fizycznym iPhonie pozostaje do wykonania.

PUBLICZNY PILOTAZ BEZ CHATGPT
https://buda-push-pilot.prezaxx-buda.workers.dev
Limit 5 kont, klucze dostepu Face ID/Touch ID/kod urzadzenia.
Pobierz klucz z TEJ strony i nim wykonaj eksport sesji w Budzie.
Istniejacy przycisk strony w aplikacji prowadzi do prywatnego dodatku;
nowy pilotaz otwieraj powyzszym adresem w Safari.
Dodaj go do ekranu poczatkowego i wlacz powiadomienia.
Przed wylaczeniem starego dodatku sprawdz nowy test push.
Dwa dodatki dzialajace jednoczesnie moga wysylac podwojne alerty.
Dla 2 uczniow cykl pilotażu moze zajac ok. 50 minut; nie jest natychmiastowy.
Prywatny dodatek nadal dziala co godzine.
Sesja na nowym serwerze nie zostala automatycznie skopiowana.

Kompilacja i testy:
https://github.com/prezaxx/buda-ios-prototype/actions/runs/45361503142
Kod aplikacji: c3813b6
Szczegoly w VALIDATION.txt.

Archiwum poprzednich wydan:
BUDA iOS 0.14.0 (build 17) - powiadomienia o zmianach w dzienniku

Zakres: oceny, wiadomosci, frekwencja, sprawdziany, zadania, uwagi,
ogloszenia, plan/zajecia dodatkowe i klasyfikacja.
Natywna historia obejmuje kategorie dziennika; odczyty rotuja w budzecie czasu iOS.
Bledy pojedynczego zakresu nie zatrzymuja pozostalych. Okres wybierany wedlug dat.
Nie potwierdzono ostatecznej przyczyny braku konkretnej oceny zgloszonej przez uzytkownika.

Wiadomosci wymagaja NOWEGO eksportu/importu sesji:
1. Zainstaluj IPA przez AltStore jako aktualizacje.
2. Otworz Wiadomosci dla kazdego ucznia i sprawdz dostep.
3. W konfiguracji push wybierz klucz prywatnego dodatku i Zapisz zaszyfrowana sesje.
4. Wczytaj nowy Buda-session.buda w Buda Powiadomienia.
5. Uruchom sprawdzanie i zobacz status Wiadomosci.
Haslo nie jest eksportowane; zaszyfrowany eksport zawiera teraz cookies sesji wiadomosci.
Stary opis w ekranie konfiguracji IPA nadal mowi, ze wiadomosci nie sa wspierane;
to nieaktualny tekst. Implementacja i eksport wiadomosci sa w wersji 0.14.

Dodatek: https://buda-powiadomienia.amberline-0653.chatgpt.site
Harmonogram serwera: co godzine, nie natychmiast.
Pierwszy odczyt nowej kategorii ustala cichy stan poczatkowy.
Push otwiera historie dodatku. Historia dodatku i aplikacji sa osobne.
Natywne sprawdzanie w tle zalezy od iOS; Web Push wymaga dodatku na ekranie glownym.
Testy i kompilacja PASS; odbior wszystkich kategorii na iPhonie wymaga sprawdzenia.
IPA: Buda-iOS-0.14.0-unsigned.ipa
Run: https://github.com/prezaxx/buda-ios-prototype/actions/runs/45146100424

Archiwum wydan:
BUDA iOS 0.13.0 (build 16) - Moj dzien i nowa os zmian

- Pulpit Moj dzien: gradient, delikatne tlo, data i wybrany uczen.
- Karty zastepcze podczas pierwszego ladowania dnia, bez zapetlonej animacji.
- Czytelniejsze karty ocen, wieksze kafelki i szczegoly wysuwane od dolu.
  Kolory ocen nauczyciela oraz tekstowe wartosci pozostaja zachowane.
- Centrum zmian z grupami Dzisiaj, Wczoraj i datami w lokalnej strefie czasowej.
- Os czasu z porownaniem przed/po, opisem i oznaczeniem nieprzeczytanych wpisow.
- Delikatne animacje filtrow historii respektuja systemowe Ogranicz ruch.
- Dotychczasowe funkcje dziennika i konfiguracja Web Push pozostaja dostepne.
- To aktualizacja wygladu; nie zmienia godzinnego harmonogramu dodatku push.
Weryfikacja wygladu i gestow na fizycznym iPhonie pozostaje do potwierdzenia.
IPA: Buda-iOS-0.13.0-unsigned.ipa, do instalacji przez AltStore.
Kompilacja i testy: PASS
https://github.com/prezaxx/buda-ios-prototype/actions/runs/43415329487
Wyniki kompilacji i testow: VALIDATION.txt.

Archiwum opisow wydan:
BUDA iOS 0.12.2 (build 15) - zapis zaszyfrowanej sesji

Kompilacja i testy: PASS
https://github.com/prezaxx/buda-ios-prototype/actions/runs/43235799595
IPA: Buda-iOS-0.12.2-unsigned.ipa; szczegoly: VALIDATION.txt.

- Po wybraniu klucza pojawia sie sekcja Plik sesji jest gotowy.
- Nacisnij osobny przycisk Zapisz zaszyfrowana sesje i zapisz plik .buda.
  Okno zapisu nie jest juz otwierane w callbacku zamykanego wyboru pliku.
- Anulowanie lub blad zapisu zachowuje zaszyfrowany dokument do ponowienia.
- Stan i bledy eksportu sa widoczne na gorze ekranu.
- Bledny klucz i brak zapisanej sesji maja oddzielne komunikaty.
- Weryfikacja na fizycznym iPhonie pozostaje do potwierdzenia.
Instalacja: IPA z workflow Build IPA for AltStore, podpis przez AltStore.
Instrukcje polaczenia i zakres powiadomien opisano ponizej.

Archiwum opisow wydan:
BUDA iOS 0.12.1 (build 14) - poprawka nawigacji i konfiguracja Web Push

Aktualny kod aplikacji: 02fe5477119da046b968694b294cf14e8215f656
Kompilacja i testy:
https://github.com/prezaxx/buda-ios-prototype/actions/runs/43211495778
IPA: Buda-iOS-0.12.1-unsigned.ipa, do podpisania i instalacji przez AltStore.
Wyniki weryfikacji i suma SHA256: VALIDATION.txt.

Zmiany w 0.12.1:
- Centrum zmian, Powiadomienia, O aplikacji i przypomnienia otwierane przez
  jeden router SwiftUI nalezacy do glownego widoku aplikacji.
- Usunieto prezentowanie tych ekranow przez wyszukiwanie aktywnego okna UIKit,
  ktore moglo wskazywac zamykane okno menu Compose.
- Kolejkowanie przejsc podczas zamykania ekranu; obsluga dotkniecia banera.
- Bezposrednie wejscie do konfiguracji Web Push w ustawieniach powiadomien.
- Testy wszystkich ekranow, powtarzanych klikniec i przejsc przy zamykaniu.

Dodane w 0.12.0:
- Opcjonalny prywatny dodatek PWA Buda Powiadomienia:
  https://buda-powiadomienia.amberline-0653.chatgpt.site
- Eksport sesji z aplikacji: RSA-OAEP SHA256 + AES-GCM, bez hasla i cookies
  wiadomosci. Serwer otrzymuje sesje dopiero po wczytaniu zaszyfrowanego pliku.
- Dodatek przechowuje zaszyfrowane dane, historie do 100 zmian i kolejke
  ponawiania wysylki. Dotkniecie Web Push otwiera historie dodatku.
- Obslugiwane: oceny, frekwencja, sprawdziany, zadania, uwagi i ogloszenia.
  Powiadomienia o wiadomosciach nie sa jeszcze obslugiwane.

Aktualny stan powiadomien (stan konfiguracji z 2026-11-12):
- Harmonogram dodatku jest wlaczony: raz na godzine, Europe/Warsaw.
  Platforma odrzucila czestotliwosc 15 minut; minimum to jedna godzina.
- Wymagane sa polaczona sesja, wlaczone sprawdzanie, zapisane urzadzenie
  i zgoda na Web Push. Sam przelacznik lokalnych powiadomien Budy nie wystarcza.
- Przy ostatniej weryfikacji serwer nie mial jeszcze sesji dziennika uzytkownika.
- Import sesji uruchamia pierwsze pobranie od razu. Pierwszy odczyt ustala
  cichy stan poczatkowy; nie wysyla starych ocen jako nowych.
- To nie jest natywny APNs Budy ani wykorzystanie uslugi push eduVULCAN.
  Lokalne sprawdzanie w aplikacji nadal zalezy od decyzji iOS.
- Odbior prawdziwego Web Push oraz poprawione ekrany wymagaja potwierdzenia
  na fizycznym iPhonie. Udana kompilacja nie potwierdza dostarczenia alertu.

Jak polaczyc dodatek:
1. Zainstaluj IPA przez AltStore.
2. Otworz dodatek w Safari, dodaj do ekranu poczatkowego, uruchom z ikony
   i zaloguj sie kontem ChatGPT wlasciciela prywatnej strony.
3. Pobierz klucz polaczenia JSON z dodatku.
4. W Budzie wybierz Powiadomienia -> Polacz sesje z dodatkiem powiadomien;
   zatwierdz eksport, wybierz klucz i zapisz zaszyfrowany plik .buda.
5. Wczytaj plik w dodatku, wlacz powiadomienia i wybierz Wyslij test.
6. Sprawdz odbior na zablokowanym iPhonie.
Usuniecie danych w dodatku usuwa jego kopie sesji. Wylogowanie z samej
aplikacji Buda nie usuwa sesji zapisanej na serwerze dodatku.

ARCHIWUM WYDAN
Ponizsze opisy dotycza historycznych wersji. W szczegolnosci dawne stwierdzenia
o braku zewnetrznego serwera dotycza wersji sprzed opcjonalnego dodatku 0.12.

BUDA iOS 0.11.0 - pulpit i informacje o aplikacji

- Nowy naglowek, menu, zielono-niebieska paleta i zaokraglona nawigacja.
- Numer wersji w naglowku pochodzi z metadanych zainstalowanej aplikacji.
- O aplikacji: wersja, build, nowosci, prywatnosc, diagnostyka do skopiowania.
- Skroty na pulpicie do centrum zmian ocen i planowania przypomnien.
- Karta trwajacej lub najblizszej lekcji: czas do konca/startu i postep.
  Dane wynikaja z pobranego planu. Karta nie potwierdza realnego trwania lekcji.
  Nie pokazuje zajec odwolanych, starych danych, blednych godzin ani danych
  z ostrzezeniem o niepelnym pobraniu planu.
- Kolory ocen nauczyciela pozostaja bez zmian.
- Powiadomienia i historia 0.10 zachowane; nadal brak APNs push.

Historyczne opisy poprzednich wersji:
BUDA iOS 0.10.0 - centrum zmian ocen

Nowe:
- Historia: filtr ucznia, wyszukiwanie, tylko nieprzeczytane, oznaczanie widocznych.
- Szczegoly zmiany: zapis wczesniej/po zmianie, opis, komentarz i lokalny czas wykrycia.
- Dotkniecie nowego banera filtruje historie do partii zmian z tego powiadomienia.
  Starsze banery bez identyfikatora partii otwieraja cala historie.
- Opcjonalny podglad ucznia, przedmiotu i oceny na banerze; domyslnie wylaczony.
- Oznaczenia przeczytania sa lokalne w Keychain, nie zmieniaja dziennika szkolnego.
- Nowe wpisy rozrozniaja konta nawet przy identycznych nazwach uczniow.
  Starsze wpisy 0.9 bez klucza konta sa filtrowane wedlug zapisanej nazwy.
- Historia nadal ma limit 100 zmian; wylogowanie usuwa historie i oznaczenia.
- Lokalne sprawdzanie, nie APNs push. iOS nadal decyduje o uruchomieniach w tle.

Biezace funkcje: logowanie eduVULCAN, uczniowie, oceny, plan, wiadomosci
z tworzeniem/szkicami, dane dziennika, lokalne przypomnienia i ograniczony
cache offline. Szczegoly ograniczen sa opisane w sekcjach kolejnych wersji.
Ponizej zachowano historyczne opisy - stwierdzenia o brakach dotycza danej wersji.

BUDA iOS 0.9.0

Zakres: logowanie eduVULCAN, wybor ucznia i semestru, oceny,
plan z zastepstwami i dodatkowymi zajeciami, frekwencja, sprawdziany,
zadania domowe, uwagi, ogloszenia, srednie szkoly oraz oceny przewidywane
(Entry_1) i koncowe (Entry_2). Inny wpis klasyfikacji jest opisany osobno.
Zalaczniki HTTPS otwieraja sie w przegladarce. Ta wersja tylko odczytuje dane:
nie wysyla rozwiazan zadan, usprawiedliwien ani wiadomosci.
Brak push. To jeszcze nie pelny odpowiednik wszystkich funkcji Etny.

Plan domyslnie obejmuje biezacy tydzien (strzalki zmieniaja tydzien).
Frekwencja: ostatnie 30 dni. Sprawdziany/zadania: 30 dni wstecz i 60 do przodu.
Dotknij zakresu dat, aby wybrac inne daty (maksymalnie 366 dni).
Wpisy sa pobierane stronicami. Blad formatu lub uprawnien jest wyswietlany,
a nie zastepowany informacja o pustej liscie. Czesc planu/podsumowania moze
byc dostepna mimo bledu drugiej czesci; komunikat opisuje ten przypadek.

Zapamietaj sesje: klucz urzadzenia, konta uczniow i sesja wiadomosci w iOS Keychain,
Domyslnie WhenUnlockedThisDeviceOnly; opcjonalne sprawdzanie ocen w tle
zmienia to na AfterFirstUnlockThisDeviceOnly. Haslo nie jest zapisywane. Dane nie sa
synchronizowane do iCloud ani wysylane na wlasny serwer Budy.
Wyloguj usuwa zapis. Sesja moze wygasnac po stronie szkoly.
Przy zmianie podpisu AltStore dostep do starego Keychain moze sie zmienic.
Nie ma pelnego trybu offline. Po wlaczeniu powiadomien lokalnych zapisujemy
w Keychain historie ocen potrzebna do porownywania zmian.

IPA: GitHub Actions, workflow Build IPA for AltStore.
Niepodpisany plik wymaga podpisania i instalacji przez AltStore.
Mac: Xcode + JDK 21; chmod +x gradlew; otworz iosApp/iosApp.xcodeproj.
Testy czesci wspolnej: ./gradlew :composeApp:jvmTest.

Kod API i host Xcode na bazie referencji MIT, zobacz NOTICE.txt i LICENSE-UPSTREAM.
To osobny klient, nie przekonwertowane etna.apk ani oficjalny klient VULCAN.
Uzytkownik potwierdzil dzialanie wersji 0.2 na swoim koncie i urzadzeniu.
Nie jest to niezalezny test kazdej funkcji. Nie gwarantujemy zgodnosci
z kazda szkola ani dostepnosci wszystkich danych w danym planie konta.
Nowe w 0.3: skrzynki wiadomosci, odebrane (po 50), pelna tresc i zalaczniki.
Wybierz skrzynke jawnie; nazwa ucznia nie sluzy do zgadywania skrzynki.
Otwarcie wiadomosci nie oznacza jej jako przeczytanej na serwerze.
Brak wysylania odpowiedzi. HTML wyswietlany jako tekst, bez skryptow/obrazow.
Zalaczniki otwierane tylko przez HTTPS. Brak linku oznacza koniecznosc
otwarcia zalacznika w portalu; nie zgadujemy adresu na podstawie ID.
Przegladarka moze wymagac osobnego logowania do portalu.
Po aktualizacji z 0.2 wyloguj sie i zaloguj ponownie, aby uzyskac sesje
wiadomosci. Haslo nadal nie jest zapisywane. Sesja wiadomosci moze wygasnac
niezaleznie od ocen. Blad wiadomosci nie usuwa konta ucznia.
Odczyt wiadomosci wymaga uprawnien przyznanych kontu przez eduVULCAN.
Wersja 0.3 wymaga jeszcze sprawdzenia wiadomosci na rzeczywistym koncie.

Nowe w 0.4 (build 5):
- Poprawka logowania do wiadomosci: jawne POST -> 302/303 -> GET,
  zachowanie formularza dla 307/308, wzgledne adresy i limit przekierowan.
- Przekierowania/formularze tylko do jawnie dozwolonych hostow HTTPS.
- Kody diagnostyczne bez URL, cookies, hasel i tresci odpowiedzi.
- Plan lekcji wedlug dni, godziny w kolejnosci, wyroznienie DZISIAJ.
  Brak lekcji jest pokazywany tylko bez bledu pobierania.
- Nowa zielona paleta, zaokraglone karty, systemowy tryb jasny/ciemny.
- Wyszukiwanie w pobranych ocenach/wpisach oraz temacie i nadawcy wiadomosci.
- Filtr nieprzeczytanych wiadomosci; dotyczy tylko juz pobranych stron.
Ponowne logowanie nie jest wymagane przez sama aktualizacje 0.3 -> 0.4.
Sesja serwera moze jednak wygasnac. Odczyt na zywym koncie wymaga potwierdzenia.

Nowe w 0.5 (build 6):
- Automatyczna skrzynka ucznia: zapamietany wybor, identyfikator MessageBox
  z konta, a nastepnie jednoznaczna pelna nazwa skrzynki z metadanych konta.
  Brak zgadywania po fragmencie nazwiska lub pierwszej pozycji listy.
- Jesli API nie daje jednoznacznego powiazania, wybierz skrzynke raz.
  Wybor jest zapisany oddzielnie dla ucznia razem z sesja w Keychain
  (gdy Zapamietaj sesje jest wlaczone), a nie wspolnie dla rodzenstwa.
- Zmien ucznia: szybkie menu utrzymuje aktualna zakladke.
- Odczyt folderu Wyslane, stronicowanie i wyszukiwanie; bez wysylania.
- Nowe karty wiadomosci, naglowek szczegolow, kopiowanie tresci przez
  zaznaczenie tekstu, przewijane filtry i ponawianie pobierania przy bledzie.
Uzytkownik potwierdzil pobieranie wiadomosci w 0.4. Nowe zachowanie 0.5
wymaga jeszcze potwierdzenia na jego koncie. Wyslane zalezne od API/uprawnien.

Nowe w 0.6 (build 7):
- Ekran Start po wybraniu ucznia: dzisiejszy plan oraz zadania/sprawdziany
  z terminem w najblizszych 7 dniach. Skroty do glownych funkcji.
  Sekcje pobieraja sie niezaleznie; blad jednej nie ukrywa pozostalych.
- Plan: zwijane grupy dni, wybor dnia lub Dzisiaj, biezacy tydzien,
  godziny po lewej, wyszukiwanie, Rozwin/Zwin dni. Oznaczenie Teraz wynika
  z planu i zegara telefonu; nie potwierdza faktycznego odbywania lekcji.
  Odwolane zajecia i bledne godziny nie sa oznaczane jako trwajace.
- Oceny: grupy przedmiotow lub chronologia; dotkniecie oceny otwiera
  opis i komentarz z mozliwoscia zaznaczenia/kopiowania tekstu.
  Nie wyliczamy srednich z ocen tekstowych ani nie zgadujemy wag.
- Nowy pulpit i karty, systemowy tryb jasny/ciemny; stan wyboru dnia,
  wyszukiwania i zwijania dotyczy biezacego widoku.
Start pokazuje do 8 najblizszych wpisow na sekcje; pelna lista przez Wszystkie.
Nie jest to tryb offline ani implementacja powiadomien push.
Uzytkownik potwierdzil dzialanie 0.5. Nowe widoki wymagaja sprawdzenia na iPhonie.

Nowe w 0.7 (build 8):
- Kolor oceny z Column.Color (kolor nauczyciela) ma pierwszenstwo.
  Bez poprawnego koloru: pomocnicza skala 6 zielona -> 1 czerwona;
  np/zw/bz pozostaja neutralne. Kontrast tekstu dobierany do tla.
- Czytelniejsze kafelki ocen i legenda; kolor zachowany w szczegolach.
- Lokalne powiadomienia o nowych/zmienionych ocenach wszystkich zapisanych
  uczniow. Pierwszy odczyt kazdego konta/semestru zapisuje cicha baze.
  Kolejne odczyty porownuja dane; chwilowo pusta odpowiedz nie zeruje bazy.
- Powiadomienia -> Wlacz -> Sprawdz teraz / Test banera i dzwieku.
  Potrzebne Zapamietaj sesje i zgoda iOS. Baner nie ujawnia nazwiska ani ocen.
- Sprawdzanie po otwarciu i co 5 minut podczas aktywnego uzywania.
  BGAppRefreshTask z earliestBeginDate za 30 minut: to prosba, nie harmonogram.
  iOS decyduje, czy/kiedy uruchomi sprawdzenie; wymuszone zamkniecie,
  oszczedzanie energii i ustawienia systemu moga je ograniczac.
- Po wlaczeniu sesja/historia w Keychain ThisDeviceOnly sa dostepne w tle
  po pierwszym odblokowaniu od restartu. Wylaczenie przywraca WhenUnlocked.
  Haslo nadal nie jest zapisywane; brak zewnetrznego serwera przechowujacego sesje.
- Wylogowanie/wylaczenie zapamietywania sesji wylacza sprawdzanie.
  Wylogowanie usuwa takze historie porownan i dostarczone powiadomienia Budy.
To NIE jest wdrozenie APNs push. Brak nadawcy APNs i podpisu z odpowiednim
uprawnieniem. Test banera sprawdza lokalne wyswietlanie, nie prace w tle.
Wersja nie dodaje jeszcze powiadomien o wiadomosciach i pozostalych wpisach.
Porownanie Etny z Buda0.6: ETNA-AUDIT.txt. Nie mamy pelnej zgodnosci funkcji.

Nowe w 0.8 (build 9):
- Dolna nawigacja Start / Plan / Oceny / Skrzynka / Wiecej, autorskie ikony,
  nowa paleta indygo i jasne/ciemne karty. Kolory nauczycieli bez zmian.
- Pulpit z licznikami lekcji dzis (bez odwolanych) i terminow na 7 dni;
  blad sekcji pokazuje kreske zamiast mylacego zera.
- Dzwonek: niezalezny test lokalnego banera teraz lub za 15 sekund.
  Do testu nie trzeba zapisanej sesji ani wlaczonych sprawdzen ocen.
- Diagnostyka zgody, alertow, dzwieku, odswiezania w tle, oszczedzania
  energii i dostepnosci sesji; zapamietany ostatni wynik i uruchomienie tla.
- Moje przypomnienia: wlasny tytul, data/godzina, lista przyszlych i usuwanie.
  Tytul na blokadzie domyslnie ukryty. Dane sa w lokalnym systemie powiadomien.
  Wylogowanie/wylaczenie zapamietywania usuwa przypomnienia. Wylaczenie
  samych sprawdzen ocen zachowuje wlasne przypomnienia.
- Przejscie aplikacji w stan inactive (np. dialog systemowy) nie przerywa
  automatycznie sprawdzania; przerwanie po przejsciu w tlo jest opisane.
Test pod blokada potwierdza prezentacje, nie wykrycie nowej oceny w tle.
Nie podlaczono serwera eduVULCAN ani APNs. iOS steruje czasem synchronizacji.
Przypomnienia sa lokalne i jednorazowe; zalezne od zgod i trybu skupienia.

Nowe w 0.9 (build 10):
- Historia ostatnich 100 zmian ocen: uczen, semestr, przedmiot, wartosc przed/po,
  opis i komentarz. Dotkniecie banera ocen otwiera historie. Dostep tez w Dzwonku.
  Szczegoly sa zapisywane przed zleceniem banera. Gdy iOS nie przyjmie banera,
  historia pozostaje dostepna; nie ponawiamy go automatycznie.
  Zmiany samych spacji/nowych linii nie wywoluja powiadomienia.
  Stare banery z 0.7/0.8 nie zawieraly historii i nie mozna ich odtworzyc.
- Skrzynka: nowa wiadomosc, lista adresatow z API, wybor wielu odbiorcow,
  potwierdzenie nadawcy/odbiorcow/tematu przed POST. Brak testowych wysylek.
  Odpowiedz to nowa wiadomosc do zweryfikowanego nadawcy, bez watkowania,
  reply-all i zalacznikow. Dostepnosc zalezy od uprawnien/sesji po stronie API.
- Jeden lokalny szkic na ucznia/skrzynke. Zapis po 500 ms od edycji i przy
  zamknieciu. Gdy wynik POST nieznany, szkic pozostaje zablokowany: sprawdz
  Wyslane przed usunieciem szkicu i ewentualna nowa wysylka. Bez auto-retry.
  Poprawne HTTP z pustym/null body lub rozpoznanym ACK oznacza przyjecie
  zadania przez serwer, nie potwierdzenie odczytu przez nauczyciela.
- Offline: ostatnie poprawne widoki ocen, planu, zadan, sprawdzianow i pozostalych
  sekcji dziennika (poza wiadomosciami). Klucz obejmuje ucznia, profil, semestr,
  sekcje i zakres dat; zapis do 20 widokow, calosc limitowana do 750 kB.
  Kopia pokazuje czas UTC, rowniez podczas odswiezania. Czastkowe bledy nie
  nadpisuja ostatniego pelnego zapisu. Inny zakres dat moze nie miec kopii.
- Kopie i szkice w osobnym Keychain ThisDeviceOnly/WhenUnlocked; wymagaja
  Zapamietaj sesje do trwalego zapisu. Bez tego tylko pamiec bieżącej sesji.
  Wylogowanie/wylaczenie zapamietywania usuwa dane lokalne.
- Przypomnij mi przy zadaniu/sprawdzianie (takze na pulpicie): formularz z
  tytulem i proponowana godzina 18:00 dzien przed terminem, jesli przyszla.
  Inaczej propozycja za godzine. Uzytkownik wybiera i zatwierdza termin.
Wysylanie na prawdziwym koncie i nawigacja po dotknieciu banera wymagaja
sprawdzenia na iPhonie. Testy nie wysylaly wiadomosci do szkoly.
Powiadomienia pozostaja lokalne; nie uruchomiono APNs ani integracji push VULCAN.
