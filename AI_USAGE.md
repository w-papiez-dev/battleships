# Praca z agentem AI

**Agent:** Claude Code: Claude Opus 5.5.

## Jak pracuję

- **Role zamiast jednego agenta.** Każda rola to osobny agent Claude Code z własnymi instrukcjami
  w `.claude/agents/`:
  - **coder:** kod programu i konfiguracja builda,
  - **tester:** testy i uruchamianie builda,
  - **documenter:** README, ADR-y w `docs/adr/`, `GLOSSARY.md`, `CLAUDE.md`,
  - **reviewer:** niczego nie zmienia, zwraca „zatwierdzam” albo listę poprawek, każdą
    przypisaną do roli, która jest właścicielem pliku.
- **Kolejność:** coder → tester → `./gradlew build` → documenter → reviewer. Uwagi reviewera
  wracają do właściwej roli, aż do zatwierdzenia.
- **Wiedza projektu jest w repozytorium.** Agenci przed pracą czytają `CLAUDE.md`, decyzje
  w `docs/adr/` i słownik `GLOSSARY.md`.
- **Po przeglądzie sam czytam wyniki reviewera.** Każdą uwagę zamieniam w poprawkę i w regułę
  dla roli, która ją przeoczyła (jej plik w `.claude/agents/` albo `docs/agents/readability.md`),
  żeby ten sam błąd nie wrócił. Część reguł pilnuje build: ktlint, detekt i testy.

## Przykład 1: przypadek brzegowy, którego nie obejmowały testy

**Problem.** Przegląd całego projektu, który zleciłem reviewerowi, a którego wyniki sprawdziłem
w kodzie, pokazał lukę. Silnik stosuje limit 500 ms do każdego wywołania bota, ale w
`Game.fireShot`, po strzale zatapiającym ostatni statek, najpierw sprawdzał, czy `onShotResult`
(powiadomienie bota o wyniku) przekroczył limit, a dopiero potem, czy flota jest zatopiona. Bot,
który właśnie wygrał, przegrywał walkowerem. Testy limitu obejmowały tylko `chooseShot`, więc
build był zielony (37 testów). To przypadek brzegowy znaleziony w kodzie, nie w rozegranej partii.

**Polecenia (skrócone).**
- **Coder:** *„Zatopienie ostatniego statku kończy grę wygraną strzelca, nawet jeśli jego
  `onShotResult` potem przekroczy limit albo rzuci wyjątek. Wyjątek w `onShotResult` nie jest
  błędnym ruchem.”*
- **Tester:** *„Dodaj testy tego przypadku (przekroczenie czasu i wyjątek) oraz testy limitu
  czasu dla `placeShip` i `onShotResult`.”*

**Jak sprawdziłem wynik.** Nowe testy przechodzą, cały build jest zielony, a reviewer zatwierdził
zmianę. Sam sprawdziłem w `fireShot`, że zatopienie floty jest teraz sprawdzane przed wynikiem
powiadomienia.

**Co przyjąłem.** Poprawkę i testy. Decyzja jest zapisana w
`docs/adr/20261207-02-on-shot-result-is-a-notification.md`, a tester dostał regułę: każdą zasadę
z zadania testuje dla każdej metody bota, której dotyczy.

## Przykład 2: testy, które za każdym razem grały inną partię

**Problem.** Ten sam przegląd pokazał testy, których nie dało się powtórzyć. Test uruchomienia
programu i test pełnej partii w logu grały bez ustalonego ziarna losowości (seed), więc każde
uruchomienie rozgrywało inną partię. Gdyby taki test kiedyś padł, nie dałoby się odtworzyć
partii, w której coś poszło źle. Program nie pozwalał przy tym podać ziarna z zewnątrz.

**Polecenia (skrócone).**
- **Coder:** *„`playOneGame` przyjmuje generator losowości. Każdy bot dostaje własny generator
  wyprowadzony z niego, żeby to samo ziarno dawało tę samą partię.”*
- **Tester:** *„Każda pełna partia w testach gra z ustalonym ziarnem. Dodaj test, że to samo
  ziarno daje identyczną partię.”*

**Jak sprawdziłem wynik.** Nowy test `the same seed replays the same game` rozgrywa dwie partie
z tym samym ziarnem i porównuje oba logi: są identyczne. Pozostałe testy pełnej partii grają
z ustalonym ziarnem, cały build jest zielony, a reviewer zatwierdził zmianę.

**Co przyjąłem.** Ziarno w `playOneGame` i testy z ustalonym ziarnem. Zasada jest zapisana
w `docs/adr/20261207-06-deterministic-tests.md`: testy używają stałego zegara i ustalonego ziarna,
więc każdą partię testową da się powtórzyć.
