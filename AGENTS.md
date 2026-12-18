# AGENTS.md — DeskHub Booking Project Conventions

## 1. Tech Stack & Runtime Environment
- **Backend:** Java 17 (`C:\Users\Asus\.jdks\ms-17.0.20.1`), Spring Boot `3.3.5`, Gradle Wrapper `8.10.2` (`./gradlew` / `.\gradlew.bat`), port `8080`.
- **Database:** MySQL 8 (`deskhub_db`, port `3306`), schema initialized via `deskhub-booking/database/init.sql`.
- **Frontend:** React `18.3.1` + Vite `5.4.x`, Node.js `22.x`, port `5173`.
- **Dependency Lock:** Do NOT upgrade Spring Boot, Gradle Wrapper, React, Vite, or add unnecessary third-party dependencies outside the exam scope.

## 2. Core Coding & Domain Rules
- **No Hardcoding:** Never hardcode booking IDs, zone IDs, customer names, daily rates, deposits, or sample dates in production code. Grading runs on an unseen dataset with the same schema.
- **System Date (`TODAY`):** Always read `TODAY` from configuration (`deskhub.today`, sourced from `DESKHUB_TODAY=2026-12-15` in `deskhub-booking/.env`). Never use `LocalDate.now()` in business logic and never modify `DESKHUB_TODAY`.
- **Naming Convention:** All new files, classes, methods, variables, API paths, database tables, and columns MUST use clear, meaningful English names.
- **Strict Input Validation:** Validate JSON types strictly (e.g., `extraDays` must be a JSON integer, rejecting strings like `"3"` or decimals like `2.5`; `cardReturned` must be a JSON boolean `true`/`false`, rejecting strings or missing values).
- **Consistent Error Responses:** Every API error MUST return JSON `{ "error": "<message>" }` with the exact HTTP status code:
  - `400 Bad Request` — invalid, missing, malformed, or out-of-range input parameters.
  - `404 Not Found` — target resource (booking or zone) does not exist.
  - `409 Conflict` — business rule or state transition violation.
- **No Side-Effect Mutations:** Never mutate managed JPA entities (such as `Zone.dailyRate`) during calculations.
- **Preserve Existing Features:** Do NOT break `GET /api/health`, `GET /api/zones`, `GET /api/bookings` (sorting by `id ASC` and `status` filter), or `POST /api/bookings` (14-day cap, fee/deposit calculation, full-zone blocking).

## 3. Repository Hygiene & Protected Files
- **Do NOT modify `sample-agent.diff`** under any circumstances.
- **Never commit secrets or build artifacts:** `.env`, `backend/build/`, `backend/.gradle/`, `backend/bin/`, `frontend/node_modules/`, `frontend/dist/`, `*.log`.
- **Never expose secrets:** Do not print or log `DB_PASSWORD` from `.env` in terminal outputs, logs, or documentation.

## 4. Development & Verification Workflow
1. Read `docs/specification.md` and `docs/plan.md` before writing code for any step.
2. Implement only the scoped feature for the current step (FAST-TRACK-03 → 04 → 05 → 06).
3. Verify every change against the running Backend, MySQL, and Frontend with real commands/requests (both success and error cases) and check persistence across reloads.
4. Record actual executed commands and real outputs in `submission.md`. **Never fabricate evidence or copy summaries in place of real output.**
5. Run `git diff --stat` and `git status` to verify no unintended file edits or untracked artifacts, then create a focused commit for the completed step.
6. Never rewrite Git history (`rebase`, `reset --hard`, `push --force`).
