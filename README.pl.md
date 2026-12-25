# Patchbay (NeoForge i Fabric, 1.20.1 – 26.4.1)

*[English version: README.md](README.md)*

Jeden system sterowania dla fabryk złożonych z wielu modów technicznych: sondy odczytują maszyny, szafa sterownicza
wykonuje reguły, a przekaźniki włączają i wyłączają maszyny. Cały kod i grafiki są autorskie.

> **Stworzone z pomocą AI.** Mod powstaje przy pomocy sztucznej inteligencji (Claude od Anthropic) pod kierunkiem autora.

> **Alfa.** Przetestowana w grze jednoosobowej z modami z sekcji [Integracje](#integracje), jeszcze nie na serwerze
> dla wielu graczy. Przed użyciem zrób kopię świata.

## Wersje
| Minecraft | NeoForge | Integracje |
|---|---|---|
| 1.20.1 | 47.1.106 (Forge 47.1) | Create, Mekanism, Powah, Generator Galore, Extreme Reactors, Industrial Foregoing, Ender IO, Tinkers' Construct, AE2, Refined Storage 1, KubeJS, Jade, JEI, REI, EMI |
| 1.21.1 | 21.1.268 | Create, Mekanism, Powah, Generator Galore, Extreme Reactors, Industrial Foregoing, Dyson Cube Project, Ender IO, Neo Tinkers', AE2, Refined Storage 2, KubeJS, Jade, JEI, REI, EMI |
| 26.1.2 | 26.1.2.130 | Powah, Industrial Foregoing, Ender IO, AE2, Refined Storage 2, KubeJS, Jade, JEI, REI |
| 26.3 | 26.3.0.119 | Powah, Neo Tinkers', AE2, Jade, JEI, REI |
| 26.4 | 26.4.0.34-beta | Neo Tinkers', Jade, JEI, REI |
| 26.4.1 | 26.4.1.5-beta | Neo Tinkers', AE2, Jade, JEI, REI |

| Minecraft | Fabric API | Integracje |
|---|---|---|
| 1.20.1 | 0.92.13 | Create, Powah, AE2, KubeJS, Jade, JEI, REI, EMI |
| 1.21.1 | 0.116.19 | Refined Storage 2, Jade, JEI, REI, EMI |
| 26.1.2 | 0.155.5 | Refined Storage 2, Jade, JEI, REI |
| 26.3 | 0.170.0 | Jade, JEI, REI |
| 26.4 | 0.169.4 | Jade, JEI, REI |
| 26.4.1 | 0.170.1 | Jade, JEI, REI |

Pobierz jar ze swoją wersją Minecrafta i loaderem w nazwie i użyj podanej wersji NeoForge albo Fabric API lub nowszej.
Na Fabric potrzebny jest też Fabric Loader 0.20.1. Funkcje są wszędzie te same; integracji brakuje tam, gdzie drugi mod
nie miał wydania dla danej wersji Minecrafta i loadera.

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
- Na maszynach i innych blokach z oknem monitory postawione z Shiftem się łączą, bo bez Shifta nie dałoby się ich tam
  postawić.
- Monitory podłączone do różnych szaf się nie łączą.
- Po rozbiciu części ekranu połączenie i wartości zachowuje największa z pozostałych.
- Monitory postawione przed wersją 0.1.0-alpha.3 połączą się, gdy rozbijesz jeden z nich i postawisz go ponownie.

## Integracje
Wszystkie są opcjonalne. Patchbay działa bez żadnego z tych modów. Wersje testowane na innych wersjach Minecrafta są
w `versions/*/gradle.properties`.

| Mod | Co dodaje | Testowane na NeoForge 1.21.1 |
|---|---|---|
| Create | prędkość i obciążenie sieci kinetycznej | 6.0.11 |
| Mekanism | chemikalia, temperatura, macierz indukcyjna | 10.7.20 |
| Mekanism Generators | produkcja energii w generatorach | 10.7.20 |
| Powah | produkcja energii w generatorach | 6.2.10 |
| Generator Galore | produkcja energii w generatorach | 1.3.4 |
| Extreme Reactors | produkcja energii w generatorach | 2.4.28 |
| Industrial Foregoing | produkcja energii w generatorach | 3.6.40 |
| Dyson Cube Project | produkcja energii w generatorach | 1.0.2 |
| Ender IO | produkcja energii w generatorach, postęp i stany maszyn, połączone banki kondensatorów | 8.2.15-beta |
| Neo Tinkers' (Tinkers' Construct) | zapełnienie pieca, grzanie, temperatura, postęp topienia i odlewania | v42 |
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

Na dowolnym bloku ściany złożonej **macierzy indukcyjnej** (Induction Matrix), także na szkle, sonda odczytuje:
- **energię macierzy** w FE; stopień naładowania zobaczysz, ustawiając regułę na procenty,
- **wejście** i **wyjście macierzy** w FE/t; 100% to limit przepływu jej dostawców (providers).

Na porcie macierzy lista ma też zwykłą „Energię”. Kończy się ona na około 2,1 mld FE, więc używaj „Energii macierzy”.

### Ender IO
Sonda na maszynie odczytuje jej **postęp** w procentach, np. w Alloy Smelterze, SAG Millu, Slicerze albo Soul Binderze,
oraz **stany**. Stan to 1, gdy jest prawdziwy, a 0, gdy nie jest, więc reguła może brzmieć „brak energii powyżej 0, włącz generator”:
pracuje, brak energii, brak kondensatora, pełne wyjście, pełny bufor energii (generatory), brak paliwa (generator Stirlinga), zatrzymana redstonem.
Lista pokazuje tylko te stany, które dana maszyna ma.

Na dowolnym bloku połączonych **banków kondensatorów** sonda odczytuje „Energię banku kondensatorów”: energię wszystkich
razem, w FE. Zwykła „Energia” kończy się na około 2,1 mld FE. W Minecrafcie 1.21.1 potrzeba do tego Ender IO 8.2.13
lub nowszego, a w 26.1.2 wersji 9.0.7 lub nowszej. Produkcję energii w generatorach opisuje następna część.

### Tinkers' Construct
W Minecrafcie 1.20.1 chodzi o oryginalny Tinkers' Construct, od wersji 3.10, a w nowszych o jego port Neo Tinkers'.

- Na kontrolerze **pieca (Smeltery albo Foundry)** albo na drainie sonda odczytuje stopione płyny, także w procentach całego zbiornika.
- Na kontrolerze i większości innych bloków ukończonej konstrukcji: **konstrukcja kompletna**, **grzeje** (1 albo 0), **temperatura** w °C
  i **postęp topienia**, czyli średnia ze wszystkich topionych przedmiotów. Do alarmu o wybitej ścianie postaw sondę na kontrolerze,
  bo pozostałe bloki nie mają danych, gdy konstrukcja jest niekompletna.
- Na **Melterze** i **Alloyerze**: grzanie i temperatura, a na Melterze także postęp topienia.
- Na **stole i w basenie odlewniczym**: postęp odlewania, od chwili gdy są pełne płynu.

Maszyny Tinkers' spalają paliwo tylko wtedy, gdy mają co topić albo mieszać, więc bezczynna pokazuje grzanie 0 i temperaturę 0 nawet z paliwem w zbiorniku.

### Produkcja energii
Sonda na generatorze odczytuje jego **produkcję energii** w FE/t, niezależnie od tego, ile zabierają kable:

| Mod | Generatory |
|---|---|
| Mekanism Generators | słoneczne, wiatrowe, cieplne, biogeneratory, gazowe, turbina przemysłowa, reaktor fuzyjny |
| Powah | na paliwo stałe, na magmę, termiczne, panele słoneczne, reaktor |
| Generator Galore | wszystkie |
| Extreme Reactors | reaktor chłodzony pasywnie i turbina; reaktor chłodzony aktywnie wytwarza parę, więc pokazuje 0 |
| Industrial Foregoing | pitiful, na biopaliwo i grzybniowe (mycelial) |
| Dyson Cube Project | odbiornik promieni (ray receiver) |
| Ender IO | generator Stirlinga, silnik dusz (Soul Engine), moduły fotowoltaiczne (panele słoneczne) |

- W reaktorach i turbinach sonda działa na dowolnym bloku gotowej konstrukcji.
- Wiatraki Mekanism, panele słoneczne Powah oraz generatory Stirlinga i panele Ender IO pokazują produkcję także wtedy, gdy mają pełny bufor.
- Na połączonych panelach Ender IO produkcja dotyczy jednego panelu, tego z sondą, a energia wszystkich razem.
- Silnik dusz z Ender IO wytwarza energię porcjami, więc jego produkcja to średnia; przy pełnym buforze staje i pokazuje 0.
- Generator Stirlinga z Ender IO bez kondensatora nie wytwarza energii, więc pokazuje 0.
- Odbiornik promieni pokazuje całą moc, jaką może mu dać sfera Dysona, także przy pełnym buforze i gdy z tej samej sfery
  korzystają inne odbiorniki.

### AE2 i Refined Storage
Powieś sondę na dowolnym bloku sieci, na przykład na napędzie albo kontrolerze. Odczyta ilość przedmiotu lub płynu
w **całej sieci** oraz energię sieci. Odmiany przedmiotu, np. nazwane albo uszkodzone, liczą się razem.
Sieć bez prądu ma **brak danych**, a nie zero, więc reguła „żelaza poniżej 1000” nie włączy przez pomyłkę maszyny.
Po powrocie prądu sieć Refined Storage nie ma danych jeszcze przez około 2 sekundy, aż wrócą jej magazyny.
Lista wartości pokazuje 200 największych pozycji; resztę znajduje wyszukiwarka.

**Dyski na przedmioty** i **Dyski na płyny** pokazują, jak pełne są dyski całej sieci. Ustaw regułę na procenty, np.
„dyski na przedmioty powyżej 90%”, żeby dostać ostrzeżenie, zanim w sieci zabraknie miejsca.
- AE2: liczy komórki w napędach i skrzyniach ME, w bajtach. Komórka ma też limit rodzajów przedmiotów, więc może odmówić
  nowego przedmiotu, zanim zajmie wszystkie bajty.
- Refined Storage: liczy dyski w napędach i bloki magazynowe, w sztukach albo mB.
- Zewnętrzne magazyny (magistrala magazynowa, magazyn zewnętrzny) i dyski kreatywne się nie liczą.

### JEI, REI i EMI
Przeciągnij przedmiot lub płyn z listy na przycisk wartości w edytorze reguł albo na otwartą listę wartości
w edytorze reguł lub monitorze. W REI 26.1.819 dla Minecrafta 26.1.2 przeciąganie nie działa, także poza Patchbay;
użyj tam JEI.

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
Każdy mod, który udostępnia przedmioty, płyny lub energię w standardowy sposób, działa bez adaptera: przez capabilities
na NeoForge, a przez Transfer API i Team Reborn Energy na Fabric.
Dla innych danych zaimplementuj `ProbeAdapter` z `pl.geesio.patchbay.api` i zarejestruj go przez
`ProbeAdapters.register` w konstruktorze moda (na Fabric w `onInitialize`). Adapter, który rzuci wyjątek, trafia do logu i zostaje wyłączony
do restartu, a pozostałe działają dalej.
`RuleChangedEvent` zgłasza każdą zmianę stanu reguły: na szynie zdarzeń NeoForge, a na Fabric przez `RuleChangedEvent.EVENT`.

## Plan
- [x] Bloki, łącznik, połączenia
- [x] Odczyt przedmiotów, płynów i energii, silnik reguł
- [x] Edytor reguł
- [x] Monitor
- [x] Adapter Create i pierwsza alfa
- [x] Mekanism, Powah, Generator Galore, Extreme Reactors, Industrial Foregoing, Dyson Cube Project, Ender IO, Tinkers' Construct, AE2, Refined Storage, JEI, REI, EMI, Jade, KubeJS
- [x] Łączenie monitorów
- [x] NeoForge 1.20.1, 26.1.2, 26.3, 26.4 i 26.4.1
- [x] Fabric dla tych samych wersji Minecrafta

## Budowanie
Do uruchomienia Gradle potrzebne jest **JDK 25**; JDK 17 i 21 dla starszych wersji Minecrafta Gradle pobiera sam.
`<wersja>` to `1.20.1-neoforge`, `1.21.1-neoforge`, `26.1.2-neoforge`, `26.3-neoforge`, `26.4-neoforge` albo `26.4.1-neoforge`,
lub to samo z końcówką `-fabric`.

| Polecenie | Efekt |
|---|---|
| `./gradlew build` | jary wszystkich wersji w `versions/*/build/libs/` |
| `./gradlew :<wersja>:build` | jar jednej wersji |
| `./gradlew :<wersja>:runClient` | gra z modem |
| `./gradlew :<wersja>:runGameTestServer` | testy w grze |
| `./gradlew :<wersja>:runGameTestServer -Pwith=all` | testy ze wszystkimi integracjami poza JEI, REI i EMI; `-Pwith=ae2,jei` wybiera pojedyncze (działa też z `runClient`) |
| `./gradlew -Ponly=<wersja> …` | przygotowuje tylko tę wersję, co bardzo skraca pierwsze uruchomienie |
| `python3 tools/gen_assets.py` | ponowne wygenerowanie zasobów i danych (wymaga Pillow) |

Wszystkie wersje mają wspólny kod w `src/`; różnice oznaczają komentarze [Stonecuttera](https://stonecutter.kikugie.dev/)
(`//? if >=26.1 {`), a wersje gry i innych modów są w `versions/*/gradle.properties`.

GitHub Actions buduje i testuje każdy push; jary są w zakładce **Actions → (ostatni run) → Artifacts**.
