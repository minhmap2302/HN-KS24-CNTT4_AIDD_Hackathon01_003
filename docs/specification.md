# Technical Specification — DeskHub Booking (Exam 13)

## 1. System Invariants & Domain Definitions
- **System Date (`TODAY`):** Configured via `DESKHUB_TODAY=2026-12-15` in `deskhub-booking/.env` (`deskhub.today`). Do not modify.
- **Inclusive Rental Period:** Both `startDate` and `endDate` are included.
  - `days = (endDate - startDate) + 1`
  - `bookingFee = days * zone.dailyRate`
- **Seat-Holding Statuses:** Only `RESERVED` and `ACTIVE` bookings hold seats. `CANCELLED` and `COMPLETED` bookings do NOT hold seats.
- **Zone Full Capacity:** A zone with `seatCount` seats is full on date `D` when the number of seat-holding (`RESERVED` or `ACTIVE`) bookings in that zone whose `[startDate, endDate]` covers `D` equals `seatCount`.
- **Same Customer:** Exact string match on `customerName`.
- **Currency:** Integer VND, rounded to the nearest dong (`Math.round`).
- **Error Contract:** `{ "error": "..." }` with HTTP `400` (bad input), `404` (not found), `409` (state/rule conflict).

---

## 2. Feature 4.1 — Customer Search Fix, Zone Type Filter & Check-in

### 2.1 API Contract
1. **`GET /api/bookings`**
   - Query params (all optional, combinable):
     - `status`: `RESERVED` | `ACTIVE` | `COMPLETED` | `CANCELLED` (other non-empty value → `400`).
     - `zoneType`: `OPEN` | `QUIET` | `PRIVATE` (other non-empty value → `400`).
     - `q`: customer name keyword.
   - Search behavior for `q`:
     - Trim leading and trailing whitespace before matching.
     - Case-insensitive substring match against `customerName`.
     - Empty or whitespace-only `q` does not filter by name.
   - Sorting: ascending by `id` (`ORDER BY id ASC`).
   - Response `200 OK`: `{ "bookings": [ ... ] }`.

2. **`POST /api/bookings/{id}/checkin`**
   - Transitions booking status from `RESERVED` to `ACTIVE`.
   - Validation & error codes:
     - Booking `{id}` not found → `404`.
     - Booking status != `RESERVED` → `409`.
     - `TODAY < startDate` or `TODAY > endDate` (outside inclusive rental period) → `409`.
   - Response `200 OK`: `{ "booking": { ... } }`.

### 2.2 Frontend Requirements
- Add a Zone Type filter `<select>` (`Tất cả loại khu`, `OPEN`, `QUIET`, `PRIVATE`) combined with `status` and `q`.
- Display a **Check-in** button on rows with status `RESERVED`, calling `POST /api/bookings/{id}/checkin` and refreshing the list.

### 2.3 Edge Cases & Acceptance Criteria
- `q=bui` matches `Bui Thanh Mai` (`#8`, `#22`).
- `q="  Ly "` (leading/trailing spaces) matches `Ly Hoang Yen` (`#11`, `#12`).
- `q="   "` (spaces only) returns all bookings (subject to `status`/`zoneType`).
- `zoneType=QUIET&status=ACTIVE` returns `#6`, `#8`.
- `zoneType=VIP` returns `400`.
- Check-in `#1` (`2026-12-15`..`2026-12-19`, `RESERVED`) succeeds (`200`, becomes `ACTIVE`).
- Check-in `#4` (starts `2026-12-18` > `TODAY`) → `409`.
- Check-in `#21` (ended `2026-12-13` < `TODAY`) → `409`.
- Check-in `#3` (`ACTIVE`) or `#13` (`COMPLETED`) → `409`.
- Check-in `#9999` → `404`.

---

## 3. Feature 4.2 — Booking Extension, Tiered Fee & History

### 3.1 Database Schema (MySQL)
Create table `extension_logs` (managed via JPA entity `ExtensionLog` with `ddl-auto=update`):
- `id` `BIGINT AUTO_INCREMENT PRIMARY KEY`
- `booking_id` `BIGINT NOT NULL`
- `old_end_date` `DATE NOT NULL`
- `new_end_date` `DATE NOT NULL`
- `extra_days` `INT NOT NULL`
- `fee` `INT NOT NULL`
- `created_at` `DATE NOT NULL` (set to `TODAY`)

### 3.2 API Contract
1. **`POST /api/bookings/{id}/extend`**
   - Request body: `{ "extraDays": <integer 1..10> }`
   - Strict validation:
     - `extraDays` MUST be a JSON integer in `[1, 10]`. Missing body, null, string (`"3"`), float (`2.5`), boolean, `< 1`, or `> 10` → `400`.
   - Business rules:
     - Booking `{id}` not found → `404`.
     - Status must be `RESERVED` or `ACTIVE` (`COMPLETED` / `CANCELLED` → `409`).
     - Overdue check: if `endDate < TODAY` → `409`. (`endDate == TODAY` is allowed.)
     - Max extensions: if `extensionCount >= 3` → `409`.
     - Customer 20-day limit: sum of inclusive days of all `RESERVED` and `ACTIVE` bookings of the same `customerName`, where the current booking uses `newEndDate = endDate + extraDays` (exclude `CANCELLED` and `COMPLETED`; do NOT double-count the current booking). If total `> 20` → `409`; total `== 20` is allowed.
     - 14-day booking creation limit does NOT apply to extensions.
     - Zone capacity on added days: see **Section 5 (Self-Decided Business Rule)** → `409` if full.
   - Fee calculation:
     - Days 1..5 of `extraDays`: `100%` of `zone.dailyRate` per day.
     - Day 6+ of `extraDays`: `70%` of `zone.dailyRate` per day (`Math.round(zone.dailyRate * 0.7)`).
     - `fee = min(extraDays, 5) * dailyRate + max(0, extraDays - 5) * Math.round(dailyRate * 0.7)`.
     - MUST NOT modify `zone.dailyRate` or original `booking.bookingFee`.
   - State updates (atomic `@Transactional`):
     - `booking.endDate = newEndDate`
     - `booking.extensionCount = booking.extensionCount + 1`
     - `booking.extensionFee = booking.extensionFee + fee`
     - Insert new `ExtensionLog` record in MySQL.
   - Response `200 OK`:
     ```json
     {
       "booking": { ... },
       "fee": 710000,
       "history": [
         {
           "id": 1,
           "bookingId": 10,
           "oldEndDate": "2026-12-20",
           "newEndDate": "2026-12-28",
           "extraDays": 8,
           "fee": 710000,
           "createdAt": "2026-12-15"
         }
       ]
     }
     ```

2. **`GET /api/bookings/{id}`**
   - Returns booking detail and persisted extension history from MySQL.
   - Not found → `404`.
   - Response `200 OK`: `{ "booking": { ... }, "history": [ ... ] }`.

### 3.3 Frontend Requirements
- Add **Gia hạn** action for `RESERVED` and `ACTIVE` bookings allowing user to enter `extraDays` (1–10) and submit.
- Add **Lịch sử** button/panel per booking fetching `GET /api/bookings/{id}` from MySQL so history remains visible after page reload.

### 3.4 Edge Cases & Acceptance Criteria
- `#10` (Open Hall B, `100.000`/day) + `8` days → `fee = 5 * 100.000 + 3 * 70.000 = 710.000`; Zone `#2` `dailyRate` remains `100.000`.
- `Nguyen Minh Anh` (`#1`: 5 days, `#7`: 10 days): `#1` + 5 days → total `20` → `200`; `#1` + 6 days → total `21` → `409`.
- `Ly Hoang Yen` (`#11`: 4 days, `#12`: 12 days `CANCELLED`): `#11` + 8 days → total `12` → `200`.
- `#9` (`extensionCount = 3`) → 4th extension → `409`.
- `#5` (`endDate = 2026-12-14 < TODAY`) → overdue → `409`.
- `#8` (`endDate = 2026-12-15 == TODAY`) → allowed.
- `extraDays` = `"3"`, `2.5`, `0`, `11`, `null`, missing → `400`.

---

## 4. Feature 4.3 — Checkout, Deposit Settlement & Monthly Report

### 4.1 API Contract
1. **`POST /api/bookings/{id}/checkout`**
   - Request body: `{ "cardReturned": true | false }`
   - Strict validation:
     - `cardReturned` is required and MUST be a JSON boolean (`true` or `false`). Missing, null, string (`"true"`, `"abc"`), or number (`1`, `0`) → `400`.
   - Business rules:
     - Booking `{id}` not found → `404`.
     - Status != `ACTIVE` → `409`.
   - Settlement calculation:
     - `overdueDays = max(0, ChronoUnit.DAYS.between(endDate, TODAY))` (early checkout = `0`, no rental refund).
     - `overstayFee = zone.dailyRate * min(overdueDays, 3)` (capped at 3 days).
     - `cardFee = cardReturned ? 0 : 200000`.
     - `T = overstayFee + cardFee`.
     - If `deposit >= T`: `refundAmount = deposit - T`, `extraCharge = 0`.
     - If `deposit < T`: `extraCharge = T - deposit`, `refundAmount = 0`.
   - State updates:
     - Save `overstayFee`, `cardFee`, `refundAmount`, `extraCharge`.
     - Set `status = COMPLETED`, `checkoutDate = TODAY`.
   - Response `200 OK`: `{ "booking": { ... } }`.
   - Post-condition: `COMPLETED` booking cannot be checked in or extended (`409`).

2. **`GET /api/reports/monthly?month=YYYY-MM`**
   - Validation:
     - `month` is required, strict `YYYY-MM` format with valid calendar month `01`–`12` (`YearMonth.parse`). Missing, malformed, or invalid (e.g., `2026-13`, `2026-00`, `2026-1`) → `400`.
   - Aggregation rules:
     - Include ONLY bookings with `status == COMPLETED` and `checkoutDate` inside the target month (ignore `startDate`/`endDate`).
     - Per-booking revenue = `bookingFee + extensionFee + overstayFee + cardFee`.
     - Always return all three groups in fixed order: `OPEN`, `QUIET`, `PRIVATE` (with `bookingCount: 0, revenue: 0` when empty).
     - Include `totalBookings` and `totalRevenue`.
   - Response `200 OK`:
     ```json
     {
       "month": "2026-11",
       "groups": [
         { "zoneType": "OPEN", "bookingCount": 2, "revenue": 1340000 },
         { "zoneType": "QUIET", "bookingCount": 1, "revenue": 750000 },
         { "zoneType": "PRIVATE", "bookingCount": 1, "revenue": 2100000 }
       ],
       "totalBookings": 4,
       "totalRevenue": 4190000
     }
     ```

### 4.2 Frontend Requirements
- Add **Trả chỗ** action on `ACTIVE` bookings with explicit `cardReturned` choice (e.g., checkbox/radio/buttons for "Đã trả thẻ" vs "Mất thẻ") and display resulting `overstayFee`, `cardFee`, `refundAmount`, `extraCharge`.
- Add a **Báo cáo tháng** section with month input (`YYYY-MM`) and button to fetch and display the 3 zone groups (`OPEN`, `QUIET`, `PRIVATE`) plus totals.

### 4.3 Edge Cases & Acceptance Criteria
- `#5` (Open Hall B `100.000`/day, cọc `200.000`, `endDate=2026-12-14`, overdue 1 day) + `cardReturned=true` → `overstayFee=100.000`, `cardFee=0`, `refundAmount=100.000`, `extraCharge=0`.
- `#6` (Quiet Room 2 `180.000`/day, cọc `500.000`, `endDate=2026-12-10`, overdue 5 days → capped at 3) + `cardReturned=false` → `overstayFee=540.000`, `cardFee=200.000`, `T=740.000`, `refundAmount=0`, `extraCharge=240.000`.
- `#8` (`endDate=2026-12-15 == TODAY`) + `cardReturned=false` → `overstayFee=0`, `cardFee=200.000`, `refundAmount=200.000`, `extraCharge=0`.
- `cardReturned` missing or `"abc"` → `400`.
- Checkout on `RESERVED` (`#1`) or `COMPLETED` (`#13`) → `409`; `#9999` → `404`.
- `GET /api/reports/monthly?month=2026-11` → `OPEN` (2, `1.340.000`), `QUIET` (1, `750.000`), `PRIVATE` (1, `2.100.000`), total 4 bookings, `4.190.000`.
- `GET /api/reports/monthly?month=2026-01` → all 3 groups with `0` count and `0` revenue, total `0`.
- `GET /api/reports/monthly?month=2026-13` or missing `month` → `400`.

---

## 5. Self-Decided Business Rule — Extension When Zone Is At Full Capacity (Mục 4.3)

### Question
What should the system do when a customer requests to extend a booking, and one or more added days (`oldEndDate + 1` through `newEndDate`) fall on dates where the zone's seat capacity (`seatCount`) is already full due to other seat-holding bookings?

### Decision
**Reject the extension with HTTP `409 Conflict`** (`{ "error": "The zone has no free seat on at least one added day" }`), leaving the booking and extension history completely unchanged.

### Rationale
1. **Physical Seat Integrity:** Prevents overbooking a zone beyond its physical `seatCount` (especially critical for 1-seat `PRIVATE` booths).
2. **Consistency with Creation Rule:** Matches the existing `POST /api/bookings` rule that blocks any reservation overlapping a full day with `409 Conflict`.
3. **Fairness to Confirmed Reservations:** Protects upcoming `RESERVED` customers who already booked and paid deposits for those dates.

### Technical Specification
- For each added day `d` from `oldEndDate.plusDays(1)` to `newEndDate` (inclusive):
  - Query bookings in the same `zone_id` with status in `{RESERVED, ACTIVE}` (excluding `CANCELLED`, `COMPLETED`, and excluding the booking being extended itself).
  - Count how many of those other bookings cover `d` (`!other.startDate.isAfter(d) && !other.endDate.isBefore(d)`).
  - If `otherCount >= zone.seatCount` (equivalently `otherCount + 1 > zone.seatCount`), throw `ApiException(HttpStatus.CONFLICT, ...)`.
- **Atomicity:** Because the check runs before any mutation inside `@Transactional`, a rejected extension MUST NOT alter `endDate`, `extensionCount`, `extensionFee`, or insert any `extension_logs` row.

### Verification Test Case (Sample Data)
- **Given:** Booking `#3` (`Pham Gia Huy`, Zone `#5` Private Booth 1, `seatCount = 1`, `ACTIVE`, `2026-12-10` to `2026-12-16`) and Booking `#4` (`Le Thu Ha`, Zone `#5`, `RESERVED`, `2026-12-18` to `2026-12-22`).
- **Action 1 (Blocked):** `POST /api/bookings/3/extend` with `{"extraDays": 2}` (added days: `2026-12-17`, `2026-12-18`).
  - **Expected:** `409 Conflict` because `2026-12-18` already has 1/1 seat held by `#4`. Booking `#3` keeps `endDate = 2026-12-16`, `extensionCount = 0`, `extensionFee = 0`, and 0 rows in `extension_logs`.
- **Action 2 (Allowed):** `POST /api/bookings/3/extend` with `{"extraDays": 1}` (added day: `2026-12-17`).
  - **Expected:** `200 OK` because `2026-12-17` has 0 other seat-holding bookings in Zone `#5`.

---

## 6. Out of Scope (Phạm vi không làm)
- User authentication, login, sessions, or role-based access control.
- Dockerfiles, `docker-compose`, or deployment pipelines.
- Full UI redesign, routing libraries, or adding external UI component frameworks.
- Booking cancellation, deletion, editing zone rates/deposits, or any feature not specified in Exam 13.
