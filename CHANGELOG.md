# Changelog

Wszystkie istotne zmiany w projekcie **World Rules Manager** są dokumentowane w tym pliku.
Projekt stosuje [Semantic Versioning](https://semver.org/lang/pl/) (`MAJOR.MINOR.PATCH`).

## [1.1.0] - 2026-12-08

### Dodano / Zmieniono
- **Pełna automatyczna lokalizacja interfejsu (Angielski `en_us` + Polski `pl_pl`)** zsynchronizowana z językiem wybranym w ustawieniach gry Minecraft:
  - Gdy w grze ustawiony jest język angielski (lub dowolny inny spoza polskiego), cały interfejs moda (kategorie, presety, wyszukiwarka, filtry, przyciski, powiadomienia, dymki podpowiedzi oraz nazwy i opisy wszystkich 45 zasad `gamerule`) wyświetla się w języku angielskim (`en_us.json`).
  - Gdy w grze ustawiony jest język polski (`pl_pl`), cały interfejs automatycznie wyświetla się po polsku (`pl_pl.json`).
  - Dla niestandardowych zasad `gamerule` dodawanych przez inne mody interfejs automatycznie pobiera ich przetłumaczone nazwy i opisy z kluczy tłumaczeń Minecrafta (`gamerule.<id>` oraz `gamerule.<id>.description`).

## [1.0.0] - 2026-12-08

### Dodano
- **Graficzny interfejs zarządzania światem (`World Rules Manager`)** pod klawiszem `G` (konfigurowalnym w ustawieniach sterowania Minecrafta) oraz komendami `/wrm` i `/worldrules`.
- **45 autorskich ikon `256x256` w stylu Bedrock Flat-3D UI Tile** dla wszystkich oficjalnych `gamerule` z wersji **Minecraft Java Edition 1.20.1** (wraz z dynamiczną obsługą dodatkowych zasad dodawanych przez inne mody).
- **Skalowanie niezależne od ustawienia GUI Scale w grze** — interfejs skaluje się bezpośrednio do fizycznego rozmiaru okna Minecrafta (ignorując `GUI Scale: 1, 2, 3, 4, Auto`) oraz automatycznie dopasowuje liczbę kolumn (`3–7`).
- **Pełna architektura Client / Server (`SimpleChannel`)**:
  - Synchronizacja aktualnych zasad z serwera (`C2SRequestRulesPacket` / `S2CSyncRulesPacket`).
  - Bezpieczne zapisywanie zmian na serwerze (`C2SApplyRulesPacket`) z weryfikacją uprawnień OP (`permissionLevel >= 2` na serwerze multiplayer oraz pełny dostęp dla właściciela świata w trybie Singleplayer).
  - Tryb podglądu (Read-Only) dla graczy bez uprawnień OP na serwerach wieloosobowych oraz tryb awaryjny (`/gamerule`) przy połączeniu z serwerem Vanilla bez zainstalowanego moda.
- **Szybkie presety świata**: `Budowanie`, `Bezpieczny`, `Hardcore+`, `Serwer` oraz `Domyślne`.
- **Wyszukiwarka na żywo, 7 kategorii oraz filtry stanu** (`Wszystkie`, `Włączone`, `Wyłączone`, `Zmienione`).
- **Wygodna edycja zasad liczbowych** (`randomTickSpeed`, `playersSleepingPercentage`, `spawnRadius`, `snowAccumulationHeight`, `maxEntityCramming`, `maxCommandChainLength`, `commandModificationBlockLimit`): przyciski `-` / `+` (z modyfikatorami `Shift` `×5`, `Ctrl` `×10`, `Alt` `±1`) oraz bezpośrednie wpisywanie wartości z klawiatury.
- **Dwa tryby zapisu**: zatwierdzanie zbiorcze przyciskiem `Zastosuj w świecie` lub natychmiastowy `Auto-zapis`.
