# Expense Tracker (Spring Boot + JSON file storage)

Single-page expense tracker. Backend: Java 17 + Spring Boot 3.3 (REST API). Storage: a JSON file.
Frontend: one static HTML page (vanilla JS, no build step) served by Spring Boot.

## Requirements
- JDK 17 or newer
- Maven 3.8+

## Run
```bash
mvn spring-boot:run
# or
mvn clean package && java -jar target/expense-tracker-1.0.0.jar
```
Open http://localhost:8080

Data is stored in `data/expenses.json` (relative to the directory you start the app from; created automatically).
Change the location with `--expense.storage.file=/path/to/expenses.json` or in `application.properties`.

## Run tests
```bash
mvn test
```
- `ExpenseApiTest` – the acceptance scenario (300.00 / 250.00 / delete Lunch → 150.00 / All → 200.00 / amount -10 rejected) plus validation cases, via MockMvc.
- `ExpenseRepositoryPersistenceTest` – simulates a restart by re-opening the same JSON file.

## API
| Method | Route | Description |
|---|---|---|
| GET | `/api/expenses?category=All\|Food\|Travel\|Other` | Returns `{expenses, total, category, currency}`. `total` is the sum of the returned (visible) expenses as a string with two decimals, e.g. `"250.00"`. |
| POST | `/api/expenses` | Body: `{"title","amount","category","date"}`. `201` with the created expense (server-generated UUID `id`), or `400` with `{"errors":[...]}`. |
| DELETE | `/api/expenses/{id}` | `204` on success, `404` if unknown. |

## Validation (server side, the UI just displays the messages)
- Title: required, not blank, max 100 characters (trimmed).
- Amount: a number (or numeric string) greater than 0, at most 2 decimal places, max 999,999,999.99.
- Category: one of Food, Travel, Other.
- Date: required, strict `YYYY-MM-DD` and a real calendar date (`2025-02-30` is rejected).
- On any validation error nothing is saved and the UI keeps the previous list and total.

## Design notes
- Money is handled with `BigDecimal` (never `double`), stored with scale 2. The total is calculated on the server from the filtered list, so the UI always shows exactly what the backend considers visible.
- `ExpenseRepository` keeps the list in memory, and rewrites the JSON file (temp file + move) after each add/delete, so a crash can't leave a half-written file. Methods are `synchronized` (single-instance app, no database needed).
- Layers: `ExpenseController` (HTTP) → `ExpenseService` (validation, filtering, totals) → `ExpenseRepository` (JSON file). `ApiExceptionHandler` maps errors to 400/404 JSON.
- Amount is deserialised as a `JsonNode` so inputs like `"abc"` or `10.999` give a clear message instead of a generic parse error.

## Manual verification steps
1. Add Lunch / 100 / Food, Bus / 50 / Travel, Dinner / 150 / Food (any valid dates). All = ₹300.00, Food = ₹250.00.
2. Delete Lunch → Food = ₹150.00; click All → ₹200.00.
3. Enter amount `-10` → error is shown, total stays ₹200.00.
4. Refresh the page, and also stop/restart the app – the records are still there.

## Verification status (please read)
I wrote this in an environment without access to Maven Central, so **I could not run `mvn test` or start the Spring app there**. What was actually checked: the JavaScript in `index.html` parses without syntax errors. The Java code, the tests and the acceptance checks have **not** been compiled or executed by me – run `mvn test` and the manual steps above on your machine before submitting, and fix anything that turns up.

## Out of scope (as per brief)
Authentication, editing, budgets, charts, deployment.
