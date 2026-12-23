# Patchbay (NeoForge 1.21.1)

*[English version: README.md](README.md)*

Jeden system sterowania dla fabryk złożonych z wielu modów technicznych: sondy odczytują maszyny, szafa sterownicza
wykonuje reguły, a przekaźniki włączają i wyłączają maszyny. Cały kod i grafiki są autorskie.

> **Stworzone z pomocą AI.** Mod powstaje przy pomocy sztucznej inteligencji (Claude od Anthropic) pod kierunkiem autora.

> **Alfa.** Przetestowana z Create 6.0.11; z innymi modami technicznymi jeszcze nie. Przed użyciem zrób kopię świata.

## Zawartość

| Przedmiot | Rola |
|---|---|
| **Szafa sterownicza** | przechowuje do 32 podłączonych urządzeń; prawy klik otwiera edytor reguł |
| **Sonda** | płytka na maszynie, odczytuje przedmioty, płyny i energię przez ściankę, na której wisi |
| **Przekaźnik** | płytka na maszynie, daje sygnał redstone tylko tej maszynie |
| **Monitor** | płytka z ekranem, pokazuje wartości i liczbę reguł bez danych |
| **Łącznik** | podłącza urządzenia do szafy |

### Łączenie
1. Kliknij szafę prawym przyciskiem, trzymając łącznik, żeby ją wybrać.
2. Kliknij urządzenie, żeby je podłączyć; ponowne kliknięcie odłącza.
3. Shift + prawy klik w powietrze czyści wybór.

Połączenia są bezprzewodowe, do 64 bloków w jednym wymiarze. Urządzenie należy naraz do jednej szafy.
Patchbay nigdy sam nie ładuje chunków.

### Reguły
Kliknij szafę prawym przyciskiem, wybierz **Dodaj regułę**, wskaż sondę, wartość i przekaźnik, a potem wpisz próg.
Wyszukiwarka znajduje też przedmioty, których maszyna teraz nie ma. Kliknij regułę na liście, żeby ją edytować;
jej trzecia linia wyjaśnia, co reguła robi albo dlaczego nie ma danych.

Szafa wykonuje do 16 reguł, raz na sekundę: *gdy wartość jest poniżej/powyżej progu, włącz lub wyłącz przekaźnik;
przestań przy drugim progu*. Wartości to ilości albo procent pojemności.
- O przekaźniku decyduje najwyższa spełniona reguła. Gdy żadna nie jest spełniona, przekaźnik jest wyłączony.
- Gdy reguła nie ma danych (brak sondy, niezaładowany chunk), jej przekaźnik się wyłącza, chyba że decyduje wyższa reguła.
- Gdy niezaładowany jest chunk samej szafy, przekaźniki zostają w ostatnim stanie.

### Monitor
Podłączony monitor pokazuje wartości używane w regułach. Kliknij go prawym przyciskiem, żeby samemu wybrać do 4 wartości.
Zielony oznacza, że działa reguła oparta na tej wartości, czerwony brak danych, a pasek pokazuje zapełnienie maszyny.

### Create (opcjonalnie)
Sonda na wale, kole zębatym albo maszynie Create odczytuje:
- **prędkość** w RPM, bez względu na kierunek; przeciążona sieć stoi, więc pokazuje 0,
- **obciążenie sieci** w SU; w procentach powyżej 100% oznacza przeciążenie.

Magazyny i zbiorniki Create działają jak zwykłe pojemniki. Przekaźnik na sprzęgle zatrzymuje wszystko za nim.
Wymaga Create 6.0 lub nowszego.

### Adaptery dla innych modów
Każdy mod udostępniający standardowe capabilities NeoForge (przedmioty, płyny, energia) działa bez adaptera.
Dla innych danych zaimplementuj `ProbeAdapter` z `pl.geesio.patchbay.api` i zarejestruj go przez
`ProbeAdapters.register` w konstruktorze moda. Adapter, który rzuci wyjątek, trafia do logu i zostaje wyłączony
do restartu, a pozostałe działają dalej.

## Plan
- [x] Bloki, łącznik, połączenia
- [x] Odczyt przedmiotów, płynów i energii, silnik reguł
- [x] Edytor reguł
- [x] Monitor
- [x] Adapter Create i pierwsza alfa

## Budowanie
Wymaga **JDK 21**.

| Polecenie | Efekt |
|---|---|
| `./gradlew build` | jar w `build/libs/` |
| `./gradlew runClient` | gra z modem |
| `./gradlew runGameTestServer` | testy w grze |
| `./gradlew runGameTestServer -PwithCreate` | testy w grze razem z Create (działa też z `runClient`) |
| `python3 tools/gen_assets.py` | ponowne wygenerowanie zasobów i danych (wymaga Pillow) |

GitHub Actions buduje i testuje każdy push; jar jest w zakładce **Actions → (ostatni run) → Artifacts**.
