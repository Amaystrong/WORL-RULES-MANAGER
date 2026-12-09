# World Rules Manager (Forge 1.20.1)

Nowoczesny, czytelny graficzny menedżer wszystkich zasad gry (`gamerule`) dla **Minecraft Forge 1.20.1**, wyposażony w **45 dedykowanych ikon `256x256` HD** w stylu **Bedrock Flat-3D UI Tile** oraz pełną synchronizację **Client / Server**.

![World Rules Manager w grze](docs/screenshot.png)

## Najważniejsze funkcje
- **Wszystkie 45 zasad `gamerule` z 1.20.1** (oraz automatyczne wykrywanie dodatkowych zasad z innych modów) z polskimi nazwami i podpowiedziami.
- **Minimalistyczne, szybkie kafelki** — kliknij dowolną kartę, aby ją przełączyć (**zielona ramka + pełny kolor ikony** = aktywna, **szara ramka + przygaszona ikona** = wyłączona).
- **Skalowanie do rozmiaru okna gry** — interfejs dopasowuje się bezpośrednio do rozdzielczości okna Minecrafta, całkowicie niezależnie od ustawionego w opcjach `GUI Scale` (`1 / 2 / 3 / 4 / Auto`).
- **Działa na Client i Server**:
  - **Singleplayer:** działa od razu dla właściciela świata (nawet gdy kody nie zostały włączone przy tworzeniu świata).
  - **Multiplayer (Mod na kliencie i serwerze):** pełna synchronizacja pakietami sieciowymi z kontrolą uprawnień OP (`poziom >= 2`); zwykli gracze mają bezpieczny tryb podglądu.
  - **Serwer Vanilla (Mod tylko na kliencie):** automatyczny fallback wysyłający komendy `/gamerule` dla operatorów.
- **Presety świata 1 kliknięciem:** `Budowanie`, `Bezpieczny`, `Hardcore+`, `Serwer`, `Domyślne`.
- **Wyszukiwarka, kategorie i filtry** (`Wszystkie / Włączone / Wyłączone / Zmienione`) + `Auto-zapis` lub zatwierdzanie zbiorcze.

## Sterowanie
- **Klawisz `G`** (można zmienić w *Opcje → Sterowanie → Przypisanie klawiszy → World Rules Manager*)
- **Komendy:** `/wrm` lub `/worldrules`
- **Zasady liczbowe:** kliknij `-` / `+` (`Shift` = `×5`, `Ctrl` = `×10`, `Alt` = `±1`), kliknij pole z liczbą aby wpisać wartość ręcznie, albo kliknij ikonę aby szybko przełączyć `0` ↔ wartość domyślna.

## Budowanie i wdrożenie
```powershell
# Budowanie reobfuskowanego pliku JAR (Forge 1.20.1 / Java 17)
gradle build

# Wdrożenie do paczki modów CurseForge (automatycznie zmienia starsze wersje na .jar----)
powershell -ExecutionPolicy Bypass -File .\deploy.ps1
```
