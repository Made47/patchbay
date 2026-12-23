# Patchbay (NeoForge 1.21.1)

*[English version: README.md](README.md)*

Jeden system sterowania dla fabryk złożonych z wielu modów technicznych: sondy odczytują maszyny, szafa sterownicza
wykonuje reguły, a przekaźniki włączają i wyłączają maszyny. Cały kod i grafiki są autorskie.

> **Stworzone z pomocą AI.** Mod powstaje przy pomocy sztucznej inteligencji (Claude od Anthropic) pod kierunkiem autora.

> **Wczesna wersja.** Działają bloki i łączenie. Sondy niczego jeszcze nie odczytują i nie ma reguł,
> więc przekaźniki nigdy się nie włączają, a monitory są puste.

## Zawartość

| Przedmiot | Rola |
|---|---|
| **Szafa sterownicza** | przechowuje do 32 podłączonych urządzeń; prawy klik pokazuje ich liczbę |
| **Sonda** | płytka na maszynie, będzie odczytywać przedmioty, płyny i energię |
| **Przekaźnik** | płytka na maszynie, daje sygnał redstone tylko tej maszynie |
| **Monitor** | płytka, która pokaże wartości i ostrzeżenia |
| **Łącznik** | podłącza urządzenia do szafy |

### Łączenie
1. Kliknij szafę prawym przyciskiem, trzymając łącznik, żeby ją wybrać.
2. Kliknij urządzenie, żeby je podłączyć; ponowne kliknięcie odłącza.
3. Shift + prawy klik w powietrze czyści wybór.

Połączenia są bezprzewodowe, do 64 bloków w jednym wymiarze. Urządzenie należy naraz do jednej szafy.
Patchbay nigdy sam nie ładuje chunków.

## Plan
- [x] Bloki, łącznik, połączenia
- [ ] Odczyt przedmiotów, płynów i energii, silnik reguł
- [ ] Edytor reguł
- [ ] Monitor
- [ ] Adapter Create i pierwsza alfa

## Budowanie
Wymaga **JDK 21**.

| Polecenie | Efekt |
|---|---|
| `./gradlew build` | jar w `build/libs/` |
| `./gradlew runClient` | gra z modem |
| `./gradlew runGameTestServer` | testy w grze |
| `python3 tools/gen_assets.py` | ponowne wygenerowanie zasobów i danych (wymaga Pillow) |

GitHub Actions buduje i testuje każdy push; jar jest w zakładce **Actions → (ostatni run) → Artifacts**.
