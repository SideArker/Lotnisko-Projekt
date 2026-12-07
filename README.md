# Lotnisko Projekt (Monorepo)

Projekt systemu lotniskowego w architekturze monorepo:
- **Baza danych**: MariaDB 11.4 (`port 3306`)
- **Backend**: Java 21 + Spring Boot (`port 8080`)
- **Frontend**: React + Vite + TypeScript + React Router (`port 5173`)

## Uruchomienie całego projektu (Docker Compose)

Nie musisz instalować Javy ani Node.js lokalnie – wszystko uruchamia się jednym poleceniem wraz z **hot-reloadem** przy edycji plików w `backend/src` oraz `frontend/src`:

```bash
docker compose up --build
```
*(lub z flagą `-d`, aby uruchomić w tle: `docker compose up -d --build`)*

### Dostępne adresy po uruchomieniu:
- **Frontend (React)**: [http://localhost:5173](http://localhost:5173)
- **Backend API (Spring Boot)**: [http://localhost:8080/api/health](http://localhost:8080/api/health)
- **Baza danych (MariaDB)**: `localhost:3306` (użytkownik: `lotnisko_user`, hasło: `lotnisko_pass`, baza: `lotnisko`)

### Przydatne komendy:
- Podgląd logów: `docker compose logs -f`
- Zatrzymanie kontenerów: `docker compose down`
- Zatrzymanie wraz z wyczyszczeniem bazy danych: `docker compose down -v`
- Logi zapytań JDBC przy uruchamianiu backendu lokalnie: `SPRING_PROFILES_ACTIVE=dev`

## Schemat bazy i migracja danych

Przy starcie backendu Flyway tworzy tabele i wczytuje kody ISO 3166-1 oraz angielskie nazwy krajów. Zmiany schematu dodawaj jako kolejne pliki SQL w [`backend/src/main/resources/db/migration`](backend/src/main/resources/db/migration). Czasy zdarzeń w `DATETIME(6)` zapisujemy w UTC.

Dla istniejącej bazy utworzonej przez Hibernate użyj osobnej bazy docelowej. Poniższe polecenia klienta `mariadb` zakładają dostęp do lokalnej instancji na porcie 3306. Użyj konta z odczytem bazy źródłowej i dostępem do zapisu w docelowej.

1. Zatrzymaj zapisy do starej bazy i wykonaj kopię przez `mariadb-dump`, eksportując pojedynczą bazę bez opcji `--databases`. Odtwórz kopię pod nazwą `lotnisko_legacy` na tej samej instancji MariaDB co nowa, pusta baza `lotnisko_v2`. Kopia powinna zawierać wszystkie tabele bieżącego schematu Hibernate.
2. Sprawdź duplikaty i brakujące powiązania. Popraw zgłoszone rekordy na kopii źródłowej zgodnie z rzeczywistymi danymi.

   ```bash
   mariadb -h 127.0.0.1 -u root -p lotnisko_legacy < backend/db/legacy/preflight.sql
   ```

3. Nadaj użytkownikowi backendu uprawnienia do `lotnisko_v2` i uruchom nowy backend z `DB_NAME=lotnisko_v2`, żeby Flyway przygotował tabele. Przed importem zatrzymaj backend podłączony do bazy docelowej.
4. Uruchom próbny import. Skrypt sprawdza ograniczenia docelowej bazy i wycofuje transakcję. Po udanej próbie uruchom import z zapisem.

   ```bash
   mariadb -h 127.0.0.1 -u root -p lotnisko_v2 < backend/db/legacy/import.sql
   mariadb -h 127.0.0.1 -u root -p --init-command='SET @apply_legacy_import = 1' lotnisko_v2 < backend/db/legacy/import.sql
   ```

5. Porównaj liczby rekordów i sprawdź loty, bilety i bagaż na nowej bazie. Tabela `countries` zawiera również kraje dodane przez Flyway. Ustaw `DB_NAME=lotnisko_v2` na stałe po weryfikacji. Zachowaj kopię starej bazy do czasu potwierdzenia poprawności migracji.

## Architektura backendu

Backend używa Java 21, Spring Boot, JdbcTemplate, MariaDB i Flyway. Nie używamy JPA/Hibernate ani Lomboka.

### Kontrakt API

- Kontroler przyjmuje request DTO z `@Valid`, serwis obsługuje logikę biznesową i transakcje, repozytorium wykonuje SQL oraz mapuje dane.
- POST tworzący zasób zwraca `201 Created` i utworzony obiekt. Relacje w requestach przekazujemy przez płaskie identyfikatory (np. `aircraftId`, `countryCode`, `ticketId`), nie przez zagnieżdżone modele. Nie podajemy identyfikatorów generowanych przez bazę lub backend.
- Odpowiedzi zawierające dane pasażerów i pracowników używają ograniczonych DTO bez zbędnych danych kontaktowych. Nie zastępuje to autoryzacji.
- Błędy mają wspólny format z `GlobalExceptionHandler`: 400 dla niepoprawnego żądania, 404 dla braku żądanego zasobu, 409 dla konfliktu.
- Listy `/api/flights`, `/api/aircraft`, `/api/passengers`, `/api/tickets`, `/api/baggage`, `/api/employees`, `/api/employee-certificates`, `/api/flight-crew`, `/api/lounge-access`, `/api/lounge-visits`, `/api/loyalty-program` przyjmują `page` (od 0) i `size` (domyślnie 20, maksymalnie 100). Zwracają `page`, `size`, `content`, `totalElements`, `totalPages`. Pozostałe listy słownikowe pozostają zwykłymi tablicami.
- Wyszukiwanie lotów: `GET /api/flights?from=RZE&to=WAW&date=2026-12-10&page=0&size=20`. Filtry są opcjonalne, kody IATA są normalizowane, data oznacza dzień w UTC. Wyniki są sortowane według planowanego odlotu, następnie identyfikatora lotu.
- Dokumentacja endpointów jest dostępna po uruchomieniu backendu w Swagger UI: `http://localhost:8080/swagger-ui/index.html`.

### Migracja V3 – terminale

Nazwa, typ i status terminala są wymagane. Nie ma jeszcze uzgodnionego słownika typów i statusów. Przed aktualizacją istniejącej bazy uruchom poniższe zapytanie i popraw wykryte rekordy zgodnie z rzeczywistymi danymi. Migracja nie usuwa danych i nie nadaje arbitralnych wartości; niepoprawne rekordy spowodują jej niepowodzenie.

```sql
SELECT terminal_id, name, terminal_type, status
FROM terminals
WHERE name IS NULL OR CHAR_LENGTH(TRIM(name)) = 0 OR CHAR_LENGTH(name) > 255
   OR terminal_type IS NULL OR CHAR_LENGTH(TRIM(terminal_type)) = 0 OR CHAR_LENGTH(terminal_type) > 20
   OR status IS NULL OR CHAR_LENGTH(TRIM(status)) = 0 OR CHAR_LENGTH(status) > 20;
```

Ten sam warunek sprawdza skrypt preflight dla danych legacy. Nie edytuj istniejących migracji Flyway.
