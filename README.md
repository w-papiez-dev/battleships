# Statki

[![CI][ci-badge]][ci-workflow]

[ci-badge]: https://github.com/w-papiez-dev/battleships/actions/workflows/ci.yml/badge.svg
[ci-workflow]: https://github.com/w-papiez-dev/battleships/actions/workflows/ci.yml

Silnik gry w statki oraz bot turniejowy napisane w Kotlinie. Każde uruchomienie rozgrywa jedną
partię i zapisuje jej przebieg do pliku `ships-game-yyyyMMdd-HHmmss.log` z perspektywy gracza 1.

## Szybki start

```bash
./gradlew build   # kompilacja, ktlint, detekt i wszystkie testy
./gradlew run     # jedna partia
```

Log partii trafia do katalogu głównego projektu, a program wypisuje jego pełną ścieżkę.

## Moduły

Przykład z zadania zakłada jeden katalog `src/`. Ten projekt dzieli kod na cztery moduły Gradle,
każdy z własnym `src/`:

- `tournament-api` zawiera kontrakt turniejowy `Bot.kt`.
- `bot` zawiera bota turniejowego, przeznaczonego do skopiowania.
- `engine` zawiera silnik gry i zapis logu.
- `app` uruchamia jedną partię i zapisuje jej log.

Dzięki temu podziałowi sama konfiguracja Gradle nie pozwala botowi zależeć od silnika
([ADR 09](docs/adr/20261207-09-gradle-modules.md)).

## Wymagania

- JDK 21. Jeśli nie ma jej na komputerze, Gradle pobierze ją automatycznie.
- Gradle 9.6.1 dołączony do repozytorium jako wrapper (`./gradlew`).
- Kotlin 2.4.21.
- Brak bibliotek w czasie działania poza biblioteką standardową Kotlina.

## Polecenia

| Co | Polecenie |
|---|---|
| Budowanie: kompilacja, ktlint, detekt i wszystkie testy | `./gradlew build` |
| Pokrycie testami (raport `build/reports/kover/html/index.html`) | `./gradlew koverHtmlReport` |
| Same testy | `./gradlew test` |
| Jedna partia (zapisuje log w katalogu głównym projektu) | `./gradlew run` |

`./gradlew run` wypisuje zwycięzcę, liczbę strzałów obu graczy i ścieżkę logu.

CI (`.github/workflows/ci.yml`) uruchamia `./gradlew build` na JDK 21 przy każdym pushu i każdym
pull requeście.

## Bot turniejowy

- Pełna nazwa klasy: **`jd.mg.ships.bot.ProbabilityBot`** (publiczny konstruktor bez argumentów).
- Pliki do skopiowania do silnika turniejowego (zależą wyłącznie od kontraktu i biblioteki
  standardowej Kotlina):
  - `bot/src/main/kotlin/jd/mg/ships/bot/ProbabilityBot.kt`
  - `bot/src/main/kotlin/jd/mg/ships/bot/TargetingMap.kt`
  - `bot/src/main/kotlin/jd/mg/ships/bot/FleetPlanner.kt`
  - kontrakt bez zmian: `tournament-api/src/main/kotlin/jd/mg/ships/tournament/api/Bot.kt`
- Trzy pliki bota muszą trafić razem do jednego modułu Kotlina, do pakietu `jd.mg.ships.bot`,
  ponieważ współdzielą deklaracje `internal` (`TargetingMap`, `FleetPlanner` oraz funkcje
  pomocnicze z `FleetPlanner.kt`).
- Bot ma własną kopię rozmiaru planszy i składu floty (`FleetPlanner.kt`), aby nie zależeć od
  lokalnego silnika. Pilnuje tego konfiguracja Gradle: moduł `bot` zależy tylko od
  `tournament-api`, więc import z silnika (`jd.mg.ships.game`) się nie skompiluje.

## Strategia bota

- **Rozmieszczanie:** przy pierwszym wywołaniu `placeShip` bot układa całą losową, poprawną flotę
  (od największych statków; po wejściu w ślepy zaułek zaczyna od nowa), a następnie zwraca ją
  statek po statku. Jeśli silnik odrzuci statek albo `ownFleet` przestanie zgadzać się z planem,
  bot planuje flotę od nowa wokół zaakceptowanych statków. W ostateczności zwraca dowolne
  poprawne położenie.
- **Strzelanie (gęstość prawdopodobieństwa):**
  - Bot czerpie wiedzę z `onShotResult`: pudła, nierozstrzygnięte trafienia, zatopione statki
    i rozmiary statków wciąż na wodzie.
  - Pola mające wspólną krawędź z zatopionym statkiem są na pewno wodą (statki nigdy nie mają
    wspólnych krawędzi), więc bot nie strzela w nie, dopóki zostały inne pola.
  - Dla każdego statku wciąż na wodzie każde położenie zgodne z wiedzą dodaje wagę nieznanym
    polom, które pokrywa. Położenie nie może leżeć na wodzie ani na zatopionym statku, a żadne
    nierozstrzygnięte trafienie nie może go dotykać z zewnątrz.
  - Tryb celowania: dopóki statek jest trafiony, ale niezatopiony, liczą się tylko położenia
    przechodzące przez trafienia, z wagą 20x za każde pokryte trafienie. Dzięki temu bot idzie
    wzdłuż linii trafionego statku i go dobija.
  - Wybierane jest pole o najwyższym wyniku, a remisy rozstrzyga losowanie. Każdy błąd
    wewnętrzny kończy się strzałem w losowe dostępne pole.
- **Szybkość:** jeden ruch ocenia najwyżej około 1600 położeń. Test pilnuje, aby najwolniejszy
  ruch trwał poniżej 300 ms (limit wynosi 500 ms).

## Przykładowa partia

- Gracz 1 i gracz 2 to dwa egzemplarze `ProbabilityBot`. Silny przeciwnik sprawia, że log
  pokazuje prawdziwą rywalizację, bliższą turniejowi niż gra z losowym strzelcem.
- Plik `ships-game-20261207-132049.log` w katalogu głównym to jedna partia wygenerowana przez
  `./gradlew run`.

## Zasady silnika

- Plansza ma rozmiar 10x10; `(x,y)` oznacza kolumnę i wiersz, a `(0,0)` to lewy górny róg.
  Flota: 1x5, 2x4, 3x3, 4x2.
- Statki muszą mieścić się na planszy. Mogą stykać się rogami, ale wspólne krawędzie
  i nakładanie się są odrzucane.
- Pierwszy strzelający jest losowany. Ruch przechodzi na przeciwnika po każdym poprawnym
  strzale, także po trafieniu lub zatopieniu.
- Niepoprawny ruch (niedozwolone położenie, strzał w pole już ostrzelane albo poza planszą,
  wyjątek) daje temu samemu graczowi kolejną próbę. Trzy niepoprawne ruchy z rzędu oznaczają
  przegraną.
- Wywołania bota (`placeShip`, `chooseShot`, `onShotResult`) działają we własnym wątku roboczym
  gracza (jednym na partię) z limitem 500 ms na wywołanie. Przekroczenie limitu oznacza
  przegraną.
- Wyjątek w `onShotResult` nie jest niepoprawnym ruchem i nie oznacza przegranej: to
  powiadomienie o poprawnym strzale, który już padł, więc kolejna próba nie ma sensu.
  Przekroczenie limitu w `onShotResult` oznacza przegraną, chyba że ten strzał zatopił ostatni
  statek.

## Układ projektu

Cztery moduły Gradle (ADR 09). Strzałki pokazują zależności kodu produkcyjnego:
`app` → `engine`, `bot`; `engine` → `tournament-api`; `bot` → `tournament-api`.

```text
tournament-api/src/main/kotlin/jd/mg/ships/tournament/api/
└── Bot.kt                     kontrakt z zadania, bez zmian
bot/src/main/kotlin/jd/mg/ships/bot/     bot turniejowy (do skopiowania)
├── ProbabilityBot.kt          implementacja Bot
├── TargetingMap.kt            wiedza o planszy przeciwnika, ocena gęstości
└── FleetPlanner.kt            losowe poprawne floty, geometria planszy
engine/src/main/kotlin/jd/mg/ships/game/ silnik gry
├── Rules.kt, Geometry.kt      stałe, pola statku, sąsiedzi
├── FleetValidator.kt          granice planszy, nakładanie, wspólne krawędzie, pozostałe rozmiary
├── PlacementViolation.kt      powód odrzucenia położenia
├── Ocean.kt                   plansza pod ostrzałem: strzały, trafienia, zatopienia
├── MoveTimer.kt               limit czasu ruchu
├── MoveOutcome.kt             wynik wywołania z limitem: wartość, wyjątek, przekroczenie
├── Game.kt                    rozmieszczanie, tury, niepoprawne ruchy, koniec gry
├── PlayerId.kt                dwaj gracze
├── EndReason.kt               powód końca partii
├── GameResult.kt              zwycięzca, powód, strzały, floty
├── GameListener.kt            obserwator partii
└── GameLogWriter.kt           format pliku logu
engine/src/testFixtures/...    pomocnicze klasy testowe współdzielone przez moduły
app/src/main/kotlin/jd/mg/ships/app/
└── Main.kt                    jedna partia, jeden log
buildSrc/                      wspólna konfiguracja modułów (Kotlin, ktlint, detekt, kover)
*/src/test/kotlin/...          58 testów (JUnit 5 przez kotlin-test): engine 40, bot 15, app 3
```

## Dokumentacja

- `CLAUDE.md`: opis projektu, polecenia, twarde ograniczenia i przepływ pracy agentów.
- `.claude/agents/`: cztery role agentów Claude Code (coder, tester, documenter, reviewer).
- `docs/agents/readability.md`: reguły czytelności kodu Kotlina.
- `docs/adr/`: zapisy decyzji architektonicznych (ADR) z kontekstem i konsekwencjami.
- `GLOSSARY.md`: słownik pojęć domeny używanych w kodzie i testach.
