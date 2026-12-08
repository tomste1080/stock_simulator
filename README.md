# Stock Simulator

Wirtualna platforma do handlu aktywami, zbudowana w Spring Boot. Użytkownik dostaje wirtualne saldo, kupuje i sprzedaje kryptowaluty oraz akcje po aktualnych (symulowanych) cenach, na bieżąco śledzi zysk i stratę swojego portfela i składa zlecenia warunkowe (stop-loss, take-profit, limit buy), które system wykonuje automatycznie, gdy cena dojdzie do progu.

Projekt skupia się na zagadnieniach backendowych wykraczających poza zwykły CRUD: zadaniach wykonywanych cyklicznie, przepływie opartym na zdarzeniach wewnątrz aplikacji, przesyłaniu danych do przeglądarki w czasie rzeczywistym, spójności transakcyjnej i automatycznym wykonywaniu zleceń.

![Panel](docs/screenshot.png)

## Funkcje

- **Ceny na żywo**: symulator co kilka sekund zmienia ceny wszystkich aktywów i wysyła zmiany do przeglądarki przez Server-Sent Events, bez odświeżania strony.
- **Wirtualny portfel**: saldo gotówki, posiadane aktywa ze średnią ceną zakupu, aktualną wartością i zyskiem lub stratą przeliczanymi przy każdej zmianie ceny.
- **Handel**: kupno i sprzedaż dowolnego aktywa po aktualnej cenie, z pełną historią transakcji.
- **Zlecenia warunkowe**:
  - **Stop-loss**: sprzedaj, gdy cena spadnie do progu,
  - **Take-profit**: sprzedaj, gdy cena wzrośnie do progu,
  - **Limit buy**: kup, gdy cena spadnie do progu.
- **Automatyczne wykonywanie**: silnik zleceń po każdej zmianie cen sprawdza wszystkie aktywne zlecenia i wykonuje te, których warunek jest spełniony. Zlecenia, których nie da się wykonać (np. brak środków w chwili wykonania), dostają status `FAILED`.
- **OCO (one-cancels-the-other)**: po wykonaniu zlecenia sprzedaży pozostałe aktywne zlecenia sprzedaży tego samego aktywa są automatycznie anulowane.
- **Historia cen i wykresy**: ceny są zapisywane i pokazywane na interaktywnym wykresie (5 min / 15 min / 1 h). Wpisy starsze niż 24 godziny usuwa cykliczne zadanie czyszczące.
- **Rejestracja użytkowników** z hashowaniem haseł BCryptem i walidacją danych wejściowych.
- **Jednolity format błędów** oparty na `ProblemDetail` (RFC 9457).

## Technologie

| Obszar | Technologie |
|---|---|
| Backend | Java 25, Spring Boot 4, Spring Web, Spring Data JPA (Hibernate), Bean Validation |
| Baza danych | MySQL 8.4 |
| Czas rzeczywisty | Server-Sent Events (`SseEmitter`), zdarzenia Springa, `@Scheduled` |
| Bezpieczeństwo | hashowanie haseł BCryptem (`spring-security-crypto`) |
| Frontend | HTML, Bootstrap 5, JavaScript, Chart.js |
| Testy | JUnit 5, Mockito, AssertJ |
| DevOps | Docker (budowanie wieloetapowe), Docker Compose |

## Architektura

```
PriceSimulator (@Scheduled, co kilka sekund)
   │  zmienia ceny, zapisuje historię cen
   │  publikuje PricesUpdatedEvent
   ▼
   ├──► PriceStreamService ──► SSE ──► przeglądarka (ceny na żywo, wykres)
   │
   └──► OrderExecutionEngine ──► OrderExecutor ──► TradeService (kupno / sprzedaż)
          sprawdza progi         osobna transakcja
                                 dla każdego zlecenia
```

- **Przepływ oparty na zdarzeniach**: symulator nie wie, kto korzysta z cen. Strumień SSE i silnik zleceń nasłuchują tego samego zdarzenia `PricesUpdatedEvent` (`@TransactionalEventListener`, więc reagują dopiero po zapisaniu nowych cen w bazie).
- **Osobna transakcja dla każdego zlecenia**: `OrderExecutor` wykonuje każde zlecenie we własnej transakcji (`Propagation.REQUIRES_NEW`). Nieudane zlecenie jest wycofywane i oznaczane jako `FAILED`, bez wpływu na pozostałe zlecenia przetwarzane w tym samym cyklu.
- **Spójność danych**: kupno i sprzedaż zmieniają saldo, pozycję w portfelu i historię transakcji w jednej transakcji. Saldo użytkownika jest chronione blokadą optymistyczną (`@Version`).
- **Kwoty i ilości** są wszędzie przechowywane jako `BigDecimal`.

### Struktura pakietów

Kod jest pogrupowany według funkcji:

```
com.trading.stock_simulator
├── asset         aktywa i ich aktualne ceny
├── holding       pozycje w portfelu użytkownika
├── market        symulator cen, strumień SSE, czyszczenie historii cen
├── order         zlecenia warunkowe, silnik i wykonawca zleceń
├── price_tick    historia cen
├── trade         logika kupna i sprzedaży
├── transaction   historia transakcji
├── user          rejestracja
├── exception     własne wyjątki i globalna obsługa błędów
├── config        konfiguracja
└── web           kontrolery REST
```

## Uruchomienie

### Wymagania

- Docker Desktop

Nic więcej. Java, Maven i MySQL działają w kontenerach.

### Start

```bash
git clone https://github.com/tomste1080/stock_simulator.git
cd stock_simulator
docker compose up -d --build
```

Pierwsze budowanie trwa kilka minut (pobieranie obrazów bazowych i zależności Mavena).

- Panel: http://localhost:8080
- MySQL (z Twojego komputera): `localhost:3307`, użytkownik `trader`, hasło `trader`

Schemat bazy i lista aktywów tworzą się automatycznie przy pierwszym uruchomieniu ze skryptów w `docker/mysql/init`.

### Zatrzymanie

```bash
docker compose stop      # zatrzymuje kontenery, dane zostają
docker compose down      # usuwa kontenery, dane zostają
docker compose down -v   # usuwa wszystko, łącznie z bazą
```

### Praca nad kodem

W Dockerze uruchamiasz tylko bazę, a aplikację z IDE:

```bash
docker compose up -d mysql
```

Następnie uruchom `StockSimulatorApplication`. Domyślnie aplikacja łączy się z `localhost:3307`. Połączenie można zmienić zmiennymi środowiskowymi `DB_URL`, `DB_USERNAME` i `DB_PASSWORD`.

## Szybki przegląd

1. Zarejestruj użytkownika:

```http
POST http://localhost:8080/api/users
Content-Type: application/json

{
  "username": "demo",
  "email": "demo@example.com",
  "password": "demo1234",
  "secPassword": "demo1234"
}
```

2. Kup trochę Bitcoina (aktywo `1`):

```http
POST http://localhost:8080/api/users/1/trades/buy
Content-Type: application/json

{
  "assetId": 1,
  "quantity": 0.1
}
```

3. Złóż zlecenie take-profit:

```http
POST http://localhost:8080/api/users/1/orders
Content-Type: application/json

{
  "assetId": 1,
  "orderType": "TAKE_PROFIT",
  "triggerPrice": 66000,
  "quantity": 0.1
}
```

4. Otwórz panel, wpisz ID użytkownika i obserwuj, jak przy zmianach cen zmienia się portfel i status zlecenia.

## REST API

| Metoda | Endpoint | Opis |
|---|---|---|
| `POST` | `/api/users` | Rejestracja użytkownika |
| `GET` | `/api/assets` | Lista aktywów z aktualnymi cenami |
| `GET` | `/api/assets/{assetId}/prices?minutes=60` | Historia cen aktywa |
| `GET` | `/api/prices/stream` | Strumień cen na żywo (Server-Sent Events) |
| `POST` | `/api/users/{userId}/trades/buy` | Kupno aktywa po aktualnej cenie |
| `POST` | `/api/users/{userId}/trades/sell` | Sprzedaż aktywa po aktualnej cenie |
| `GET` | `/api/users/{userId}/holdings` | Portfel z aktualną wartością i zyskiem lub stratą |
| `GET` | `/api/users/{userId}/transactions` | Historia transakcji |
| `POST` | `/api/users/{userId}/orders` | Złożenie zlecenia warunkowego |
| `GET` | `/api/users/{userId}/orders` | Lista zleceń |
| `POST` | `/api/users/{userId}/orders/{orderId}/cancel` | Anulowanie aktywnego zlecenia |
| `GET` | `/api/users/{userId}` | Dane użytkownika z saldem |

## Testy

Testy jednostkowe obejmują najważniejszą logikę biznesową:

- **Silnik zleceń**: warunki wykonania dla każdego typu zlecenia, łącznie z przypadkiem granicznym, gdy cena jest równa progowi,
- **Handel**: średnia cena zakupu przy dokupowaniu, pierwszy zakup, brak środków, sprzedaż części i całości pozycji, sprzedaż większej ilości, niż użytkownik posiada,
- **Zlecenia**: sprawdzanie posiadanych aktywów i środków przy składaniu zlecenia,
- **Rejestracja**: zgodność haseł, zajęty login i e-mail, hashowanie hasła i saldo startowe.

Uruchomienie:

```bash
./mvnw test
```

Test `contextLoads` uruchamia całą aplikację, więc wymaga działającej bazy (`docker compose up -d mysql`).

## Plany rozwoju

- [ ] Zastąpienie zdarzeń wewnątrz aplikacji Apache Kafką
- [ ] Logowanie z JWT
- [ ] Prawdziwe ceny kryptowalut z publicznego API giełdy, z możliwością przełączenia na symulator
- [ ] Migracje bazy danych z Flyway
- [ ] CI z GitHub Actions
