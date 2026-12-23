# Patchbay (NeoForge 1.21.1)

*[English version: README.md](README.md)*

Jeden system sterowania dla fabryk złożonych z wielu modów technicznych: sondy odczytują maszyny, szafa sterownicza
wykonuje reguły, a przekaźniki włączają i wyłączają maszyny. Cały kod i grafiki są autorskie.

> **Stworzone z pomocą AI.** Mod powstaje przy pomocy sztucznej inteligencji (Claude od Anthropic) pod kierunkiem autora.

> **Alfa.** Przetestowana w grze jednoosobowej z modami z sekcji [Integracje](#integracje), jeszcze nie na serwerze
> dla wielu graczy. Przed użyciem zrób kopię świata.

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
Podłączony monitor pokazuje wartości używane w regułach. Kliknij go prawym przyciskiem, żeby samemu wybrać
wartości, do 4 na blok.
Zielony oznacza, że działa reguła oparta na tej wartości, czerwony brak danych, a pasek pokazuje zapełnienie maszyny.

Monitory postawione obok siebie na tej samej powierzchni łączą się w jeden ekran, gdy tworzą pełny prostokąt,
najwyżej 8 × 6 bloków.
- Połączony ekran pokazuje do 16 wartości i powiększa tekst, na ile się da.
- Dla szafy to jedno urządzenie: podłączasz i klikasz dowolną jego część.
- Trzymaj Shift przy stawianiu monitora, żeby nie łączył się z sąsiadami, na przykład gdy zaczynasz drugi ekran.
- Monitory podłączone do różnych szaf się nie łączą.
- Po rozbiciu części ekranu połączenie i wartości zachowuje największa z pozostałych.
- Monitory postawione przed wersją 0.1.0-alpha.3 połączą się, gdy rozbijesz jeden z nich i postawisz go ponownie.

## Integracje
Wszystkie są opcjonalne. Patchbay działa bez żadnego z tych modów.

| Mod | Co dodaje | Testowana wersja |
|---|---|---|
| Create | prędkość i obciążenie sieci kinetycznej | 6.0.11 |
| Mekanism | chemikalia i temperatura | 10.7.20 |
| Applied Energistics 2 | przedmioty, płyny i energia całej sieci | 19.2.20 |
| Refined Storage 2 | przedmioty, płyny i energia całej sieci | 2.0.10 |
| JEI / REI / EMI | przeciąganie przedmiotu lub płynu do reguły albo monitora | 19.76.1 / 16.0.799 / 1.1.24 |
| Jade | stan szaf, sond, przekaźników i monitorów | 15.10.6 |
| KubeJS | własne wartości dla sond, reagowanie na reguły | 2101.7.2 |

### Create
Sonda na wale, kole zębatym albo maszynie Create odczytuje:
- **prędkość** w RPM, bez względu na kierunek; przeciążona sieć stoi, więc pokazuje 0,
- **obciążenie sieci** w SU; w procentach powyżej 100% oznacza przeciążenie.

Magazyny i zbiorniki Create działają jak zwykłe pojemniki. Przekaźnik na sprzęgle zatrzymuje wszystko za nim.
Wymaga Create 6.0 lub nowszego.

### Mekanism
Sonda odczytuje każdy chemikal w maszynie i jej **temperaturę** w kelwinach. Przedmioty, płyny i energia (w FE) działają
jak w innych modach. Sonda działa też na ściance zamkniętej w ustawieniach stron maszyny.

### AE2 i Refined Storage
Powieś sondę na dowolnym bloku sieci, na przykład na napędzie albo kontrolerze. Odczyta ilość przedmiotu lub płynu
w **całej sieci** oraz energię sieci. Odmiany przedmiotu, np. nazwane albo uszkodzone, liczą się razem.
Sieć bez prądu ma **brak danych**, a nie zero, więc reguła „żelaza poniżej 1000” nie włączy przez pomyłkę maszyny.
Po powrocie prądu sieć Refined Storage nie ma danych jeszcze przez około 2 sekundy, aż wrócą jej magazyny.
Lista wartości pokazuje 200 największych pozycji; resztę znajduje wyszukiwarka.

### JEI, REI i EMI
Przeciągnij przedmiot lub płyn z listy na przycisk wartości w edytorze reguł albo na otwartą listę wartości
w edytorze reguł lub monitorze.

### KubeJS
```js
// kubejs/startup_scripts/patchbay.js
PatchbayEvents.adapters(event => {
  event.create('composter')
    .block('minecraft:composter')
    .metric('level', 'Compost', block => [Number(block.properties.level), 8])
})
```
```js
// kubejs/server_scripts/patchbay.js
PatchbayEvents.ruleChanged(event => {
  if (event.state == 'active') {
    console.info(`Rule ${event.number} is active, value: ${event.value}`)
  }
})
```
Funkcja wartości zwraca liczbę, `[ilość, pojemność]` albo `null`, gdy nie ma danych. Stany to `disabled`, `idle`,
`active`, `overridden` i `error` (brak danych). Zdarzenie ma też pola `level`, `block` (szafa), `metric`, `metricName`,
`oldState` i `reason`. `Patchbay.read(level, pos, adapter, key)` zwraca wartość odczytaną przez sondę na pozycji `pos`
albo `null`, a `Patchbay.metrics(level, pos)` wymienia wszystko, co ta sonda odczytuje. Skrypty startowe wymagają restartu gry.

### Adaptery dla innych modów
Każdy mod udostępniający standardowe capabilities NeoForge (przedmioty, płyny, energia) działa bez adaptera.
Dla innych danych zaimplementuj `ProbeAdapter` z `pl.geesio.patchbay.api` i zarejestruj go przez
`ProbeAdapters.register` w konstruktorze moda. Adapter, który rzuci wyjątek, trafia do logu i zostaje wyłączony
do restartu, a pozostałe działają dalej.
`RuleChangedEvent` na szynie zdarzeń NeoForge zgłasza każdą zmianę stanu reguły.

## Plan
- [x] Bloki, łącznik, połączenia
- [x] Odczyt przedmiotów, płynów i energii, silnik reguł
- [x] Edytor reguł
- [x] Monitor
- [x] Adapter Create i pierwsza alfa
- [x] Mekanism, AE2, Refined Storage, JEI, REI, EMI, Jade, KubeJS
- [x] Łączenie monitorów

## Budowanie
Wymaga **JDK 21**.

| Polecenie | Efekt |
|---|---|
| `./gradlew build` | jar w `build/libs/` |
| `./gradlew runClient` | gra z modem |
| `./gradlew runGameTestServer` | testy w grze |
| `./gradlew runGameTestServer -Pwith=create,ae2` | testy z innymi modami: `create`, `mekanism`, `ae2`, `refinedstorage`, `kubejs`, `jade`, `jei`, `rei`, `emi` (działa też z `runClient`) |
| `python3 tools/gen_assets.py` | ponowne wygenerowanie zasobów i danych (wymaga Pillow) |

GitHub Actions buduje i testuje każdy push; jar jest w zakładce **Actions → (ostatni run) → Artifacts**.
