# Implementation Plan — DeskHub Booking (Exam 13)

## Overview
All work builds cleanly on baseline commit `9008d8d` (`Initial commit: original starter-kit`) and follows `AGENTS.md` and `docs/specification.md`. Each step ends with real verification, `submission.md` evidence update, `git diff --stat` check, and a dedicated commit.

---

## Step 1 — FAST-TRACK-03: Feature 4.1 (Search Fix, Zone Type Filter & Check-in)
- **Scope of Changes:**
  - Backend: `BookingController.java`, `BookingService.java`.
  - Frontend: `frontend/src/api/bookingsApi.js`, `frontend/src/App.jsx` (and minimal CSS in `styles.css` if needed).
- **Tasks:**
  1. Fix `q` search in `BookingService.listBookings`: trim whitespace, case-insensitive match, ignore empty/whitespace-only `q`.
  2. Add `zoneType` query param (`OPEN`, `QUIET`, `PRIVATE`, invalid → `400`), combinable with `status` and `q`.
  3. Add `POST /api/bookings/{id}/checkin` transitioning `RESERVED` → `ACTIVE` only when `TODAY` is within `[startDate, endDate]` inclusive (`404` missing, `409` wrong status or out of period).
  4. Update React UI with Zone Type filter dropdown and Check-in button for `RESERVED` bookings.
- **Definition of Done:**
  - All 4.1 API and UI behaviors verified against running MySQL + Backend + Frontend.
  - Existing booking list/create/status filter unaffected.
- **Verification Test Cases:**
  - *Success:* `q=bui` (`#8`, `#22`); `q="  Ly "` (`#11`, `#12`); `q="   "` (all); `zoneType=QUIET&status=ACTIVE` (`#6`, `#8`); Check-in `#1` → `200` (`ACTIVE`).
  - *Error:* `zoneType=INVALID` → `400`; Check-in `#4` (future) → `409`; Check-in `#21` (past) → `409`; Check-in `#3` (`ACTIVE`) → `409`; Check-in `#9999` → `404`.
- **Planned Commit:** `feat(4.1): fix customer search, add zoneType filter and check-in`

---

## Step 2 — FAST-TRACK-04: Feature 4.2 (Booking Extension, Capacity Check & History)
- **Scope of Changes:**
  - Backend: `ExtendBookingRequest.java` (strict JSON integer), `ExtensionLog.java` (`extension_logs` table), `ExtensionLogRepository.java`, `BookingRepository.java`, `BookingController.java`, `BookingService.java`.
  - Frontend: `frontend/src/api/bookingsApi.js`, `frontend/src/App.jsx`, `frontend/src/styles.css`.
- **Tasks:**
  1. Implement `ExtensionLog` entity & repository for MySQL persistence.
  2. Implement `POST /api/bookings/{id}/extend` and `GET /api/bookings/{id}`:
     - Strict integer validation for `extraDays` (1–10 → else `400`).
     - Status (`RESERVED`/`ACTIVE`), overdue (`endDate < TODAY`), max 3 extensions (`extensionCount >= 3`) checks → `409`.
     - Customer 20-day limit across `RESERVED` & `ACTIVE` bookings only, excluding current booking's old days (no double-counting, no `CANCELLED`/`COMPLETED`).
     - Self-decided rule: check capacity on every added day (`oldEndDate + 1`..`newEndDate`) against other `RESERVED`/`ACTIVE` bookings in the same zone → `409` if full, zero partial writes.
     - Tiered fee (days 1–5 at 100%, day 6+ at 70%) without mutating `zone.dailyRate` or `bookingFee`.
  3. Update React UI with Extend control and History viewer backed by MySQL (persists on reload).
- **Definition of Done:**
  - Extension fees, limits, capacity block, and `extension_logs` persistence verified via API, MySQL query, and UI reload.
  - Verified `zones.daily_rate` unchanged after 6+ day extension.
- **Verification Test Cases:**
  - *Success:* `#10` + 8 days (`fee=710000`, Zone `#2` `dailyRate` still `100000`); `#1` + 5 days (total `20` days → `200`); `#11` + 8 days (`#12` `CANCELLED` ignored → `200`); `#8` (ends `TODAY`) + 1 day → `200`; `GET /api/bookings/10` returns persisted `history`.
  - *Error:* `#1` + 6 days (total `21` → `409`); `#9` (3 extensions → `409`); `#5` (overdue → `409`); `#13`/`#12` (wrong status → `409`); `#3` + 2 days (Zone `#5` full on `2026-12-18` → `409`); `extraDays` = `"3"`, `2.5`, `0`, `11`, missing → `400`; `#9999` → `404`.
- **Planned Commit:** `feat(4.2): add booking extension, capacity check and extension history`

---

## Step 3 — FAST-TRACK-05: Feature 4.3 (Checkout Settlement & Monthly Revenue Report)
- **Scope of Changes:**
  - Backend: `CheckoutRequest.java` (strict JSON boolean), `ReportController.java` (or endpoint in `BookingController.java`), `BookingService.java`, `BookingRepository.java`.
  - Frontend: `frontend/src/api/bookingsApi.js`, `frontend/src/App.jsx`, `frontend/src/styles.css`.
- **Tasks:**
  1. Implement `POST /api/bookings/{id}/checkout` with strict boolean `cardReturned`, capped 3-day overstay fee, `200.000` lost-card fee, deposit `refundAmount`/`extraCharge`, `status=COMPLETED`, `checkoutDate=TODAY`.
  2. Ensure `COMPLETED` bookings cannot be checked in or extended (`409`).
  3. Implement `GET /api/reports/monthly?month=YYYY-MM` validating strict `YYYY-MM`, aggregating `COMPLETED` bookings by `checkoutDate` into all 3 groups (`OPEN`, `QUIET`, `PRIVATE`) plus totals.
  4. Update React UI with Checkout action (returned/lost card) and Monthly Report viewer.
- **Definition of Done:**
  - Checkout calculations, post-checkout guards, and monthly report totals verified on API and UI.
- **Verification Test Cases:**
  - *Success:* `#5` (`cardReturned=true`: `overstayFee=100000`, `refundAmount=100000`, `extraCharge=0`); `#6` (`cardReturned=false`: `overstayFee=540000`, `cardFee=200000`, `refundAmount=0`, `extraCharge=240000`); `#8` (`cardReturned=false`: `overstayFee=0`, `cardFee=200000`, `refundAmount=200000`); `month=2026-11` (`OPEN` 2 / `1340000`, `QUIET` 1 / `750000`, `PRIVATE` 1 / `2100000`, total 4 / `4190000`); `month=2026-01` (all 0).
  - *Error:* `cardReturned` missing or `"abc"` → `400`; Checkout `#1` (`RESERVED`) or `#13` (`COMPLETED`) → `409`; Check-in/Extend after checkout → `409`; `#9999` → `404`; `month=2026-13` or missing → `400`.
- **Planned Commit:** `feat(4.3): add checkout settlement and monthly revenue report`

---

## Step 4 — FAST-TRACK-06: Integration, Regression, Build & Handover
- **Scope of Changes:**
  - `submission.md` (complete real evidence, `git log --oneline`, `git diff --stat`, `git status`, `npm run build`).
  - Any minor bug fixes discovered during regression.
- **Tasks:**
  1. Reset `deskhub_db` using original `database/init.sql` (stop backend → run `init.sql` → restart backend).
  2. Run full regression on existing features (`POST /api/bookings`, 14-day limit, full-zone 409, status filter) and all 4.1–4.3 flows on UI + reload persistence + zero browser console errors.
  3. Run `npm run build` in `frontend/` and verify clean exit code `0`.
  4. Update `submission.md` with verified outputs, `git diff --stat <initial> HEAD`, `git log --oneline`, and scope review.
  5. Verify `git status` is clean, `sample-agent.diff` is untouched, and no `.env`/build/`node_modules` are tracked.
- **Planned Commit:** `docs: finalize submission evidence and verification results`
