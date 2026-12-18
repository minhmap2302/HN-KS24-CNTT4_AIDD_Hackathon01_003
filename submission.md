# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 13
- **Họ và tên:** Nguyễn Tiến Minh
- **Lớp:** CNTT4
- **Link repository GitHub:** https://github.com/minhmap2302/HN-KS24-CNTT4_AIDD_Hackathon01_003
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** Java 17.0.20.1 (Microsoft OpenJDK LTS), Node.js v22.18.0

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp gia hạn khi khu đã hết chỗ (mục 4.3):

```text
- Quy ước dự án cho agent: AGENTS.md
- Đặc tả nghiệp vụ (4.1, 4.2, 4.3, trường hợp biên, phạm vi không làm): docs/specification.md
- Kế hoạch triển khai theo từng bước (FAST-TRACK-03 → FAST-TRACK-06): docs/plan.md
- Quyết định tự quyết cho trường hợp gia hạn khi khu đã hết chỗ (mục 4.3):
  Tệp docs/specification.md — Mục "5. Self-Decided Business Rule — Extension When Zone Is At Full Capacity (Mục 4.3)"
  (Quyết định: từ chối gia hạn và trả HTTP 409 Conflict nếu bất kỳ ngày thêm nào đã hết sức chứa của khu bởi các đơn RESERVED/ACTIVE khác; không thay đổi dữ liệu hay lịch sử khi thất bại).
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Tìm tên khách, lọc loại khu, check-in)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: tìm `bui`, tìm có dấu cách ở đầu, loại khu sai, check-in chưa tới ngày, check-in đơn không tồn tại).

```shell
curl.exe -s "http://localhost:8080/api/bookings?q=bui"
curl.exe -s "http://localhost:8080/api/bookings?q=%20%20Ly%20"
curl.exe -s "http://localhost:8080/api/bookings?q=%20%20%20"
curl.exe -s "http://localhost:8080/api/bookings?zoneType=QUIET&status=ACTIVE"
curl.exe -s "http://localhost:8080/api/bookings?zoneType=VIP"
curl.exe -s -X POST http://localhost:8080/api/bookings/4/checkin
curl.exe -s -X POST http://localhost:8080/api/bookings/21/checkin
curl.exe -s -X POST http://localhost:8080/api/bookings/3/checkin
curl.exe -s -X POST http://localhost:8080/api/bookings/9999/checkin
curl.exe -s -X POST http://localhost:8080/api/bookings/1/checkin
curl.exe -s -X POST http://localhost:8080/api/bookings/1/checkin
```

```text
4.1-1 q=bui => HTTP 200 | count=2 | ids=[8,22]
4.1-2 q='  Ly ' => HTTP 200 | count=2 | ids=[11,12]
4.1-3 q='   ' => HTTP 200 | count=22 | ids=[1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22]
4.1-4 zoneType=QUIET&status=ACTIVE => HTTP 200 | count=2 | ids=[6,8]
4.1-5 zoneType=VIP => HTTP 400 | body={"error":"Invalid zoneType filter"}
4.1-6 checkin #4 (future) => HTTP 409 | body={"error":"Check-in is only allowed during the booking period"}
4.1-7 checkin #21 (past) => HTTP 409 | body={"error":"Check-in is only allowed during the booking period"}
4.1-8 checkin #3 (ACTIVE) => HTTP 409 | body={"error":"Only RESERVED bookings can be checked in"}
4.1-9 checkin #9999 (404) => HTTP 404 | body={"error":"Booking not found"}
4.1-10 checkin #1 (OK) => HTTP 200 | booking #1 status="ACTIVE" (Nguyen Minh Anh, 2026-12-15 -> 2026-12-19)
4.1-11 checkin #1 again (ACTIVE) => HTTP 409 | body={"error":"Only RESERVED bookings can be checked in"}
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Gia hạn và lịch sử)

Ghi các ca: thêm 1–5 ngày, thêm từ 6 ngày, vượt hạn mức 20 ngày của khách, khách có đơn đã huỷ, gia hạn lần 4, số ngày thêm sai, đơn quá hạn, xem lịch sử.

```shell
curl.exe -s -X POST http://localhost:8080/api/bookings/10/extend -H "Content-Type: application/json" -d '{}'
curl.exe -s -X POST http://localhost:8080/api/bookings/10/extend -H "Content-Type: application/json" -d '{"extraDays":null}'
curl.exe -s -X POST http://localhost:8080/api/bookings/10/extend -H "Content-Type: application/json" -d '{"extraDays":"3"}'
curl.exe -s -X POST http://localhost:8080/api/bookings/10/extend -H "Content-Type: application/json" -d '{"extraDays":2.5}'
curl.exe -s -X POST http://localhost:8080/api/bookings/10/extend -H "Content-Type: application/json" -d '{"extraDays":0}'
curl.exe -s -X POST http://localhost:8080/api/bookings/10/extend -H "Content-Type: application/json" -d '{"extraDays":11}'
curl.exe -s -X POST http://localhost:8080/api/bookings/9999/extend -H "Content-Type: application/json" -d '{"extraDays":2}'
curl.exe -s -X POST http://localhost:8080/api/bookings/13/extend -H "Content-Type: application/json" -d '{"extraDays":2}'
curl.exe -s -X POST http://localhost:8080/api/bookings/12/extend -H "Content-Type: application/json" -d '{"extraDays":2}'
curl.exe -s -X POST http://localhost:8080/api/bookings/5/extend -H "Content-Type: application/json" -d '{"extraDays":2}'
curl.exe -s -X POST http://localhost:8080/api/bookings/9/extend -H "Content-Type: application/json" -d '{"extraDays":1}'
curl.exe -s -X POST http://localhost:8080/api/bookings/1/extend -H "Content-Type: application/json" -d '{"extraDays":6}'
curl.exe -s -X POST http://localhost:8080/api/bookings/3/extend -H "Content-Type: application/json" -d '{"extraDays":2}'
curl.exe -s -X POST http://localhost:8080/api/bookings/1/extend -H "Content-Type: application/json" -d '{"extraDays":5}'
curl.exe -s -X POST http://localhost:8080/api/bookings/10/extend -H "Content-Type: application/json" -d '{"extraDays":8}'
curl.exe -s -X POST http://localhost:8080/api/bookings/11/extend -H "Content-Type: application/json" -d '{"extraDays":8}'
curl.exe -s http://localhost:8080/api/zones
curl.exe -s http://localhost:8080/api/bookings/10
```

```text
4.2-E1 missing extraDays => HTTP 400 | body={"error":"extraDays must be a whole number from 1 to 10"}
4.2-E2 null extraDays => HTTP 400 | body={"error":"extraDays must be a whole number from 1 to 10"}
4.2-E3 string extraDays => HTTP 400 | body={"error":"extraDays must be a whole number from 1 to 10"}
4.2-E4 decimal extraDays => HTTP 400 | body={"error":"extraDays must be a whole number from 1 to 10"}
4.2-E5 extraDays=0 => HTTP 400 | body={"error":"extraDays must be a whole number from 1 to 10"}
4.2-E6 extraDays=11 => HTTP 400 | body={"error":"extraDays must be a whole number from 1 to 10"}
4.2-E7 #9999 not found => HTTP 404 | body={"error":"Booking not found"}
4.2-E8 #13 COMPLETED => HTTP 409 | body={"error":"Only RESERVED or ACTIVE bookings can be extended"}
4.2-E9 #12 CANCELLED => HTTP 409 | body={"error":"Only RESERVED or ACTIVE bookings can be extended"}
4.2-E10 #5 overdue => HTTP 409 | body={"error":"Booking is overdue; check it out instead of extending"}
4.2-E11 #9 4th extension => HTTP 409 | body={"error":"Maximum extension limit (3) reached"}
4.2-E12 #1 +6 (>20 days) => HTTP 409 | body={"error":"Customer would hold more than 20 days of bookings"}
4.2-E13 #3 +2 (zone full on 2026-12-18) => HTTP 409 | body={"error":"The zone has no free seat on at least one added day"}
4.2-S1 #1 +5 (=20 days) => HTTP 200 | fee=600000 | endDate=2026-12-24 | extCount=1 | extFee=600000 | histCount=1
4.2-S2 #10 +8 (tiered) => HTTP 200 | fee=710000 | endDate=2026-12-28 | extCount=1 | extFee=710000 | histCount=1
4.2-S3 #11 +8 (ignore CANCELLED #12) => HTTP 200 | fee=1278000 | endDate=2026-12-27 | extCount=1 | extFee=1278000 | histCount=1
ZONES_RATES_AFTER: zone#2=100000, zone#4=180000 (không bị thay đổi giá ngày của khu)
GET_DETAIL_#10 => histCount=1 | first={"id":2,"bookingId":10,"oldEndDate":"2026-12-20","newEndDate":"2026-12-28","extraDays":8,"fee":710000,"createdAt":"2026-12-15"}
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Trả chỗ và báo cáo)

Ghi các ca: quá hạn 1–3 ngày, quá hạn từ 4 ngày (chạm trần 3 ngày), mất thẻ, thiếu `cardReturned`, trả chỗ đơn chưa check-in, gia hạn khi khu đã hết chỗ (theo quyết định của bạn), báo cáo một tháng, báo cáo sai tham số.

```shell
curl.exe -s -X POST http://localhost:8080/api/bookings/5/checkout -H "Content-Type: application/json" -d '{}'
curl.exe -s -X POST http://localhost:8080/api/bookings/5/checkout -H "Content-Type: application/json" -d '{"cardReturned":null}'
curl.exe -s -X POST http://localhost:8080/api/bookings/5/checkout -H "Content-Type: application/json" -d '{"cardReturned":"abc"}'
curl.exe -s -X POST http://localhost:8080/api/bookings/5/checkout -H "Content-Type: application/json" -d '{"cardReturned":"true"}'
curl.exe -s -X POST http://localhost:8080/api/bookings/5/checkout -H "Content-Type: application/json" -d '{"cardReturned":1}'
curl.exe -s -X POST http://localhost:8080/api/bookings/9999/checkout -H "Content-Type: application/json" -d '{"cardReturned":true}'
curl.exe -s -X POST http://localhost:8080/api/bookings/2/checkout -H "Content-Type: application/json" -d '{"cardReturned":true}'
curl.exe -s -X POST http://localhost:8080/api/bookings/13/checkout -H "Content-Type: application/json" -d '{"cardReturned":true}'
curl.exe -s -X POST http://localhost:8080/api/bookings/5/checkout -H "Content-Type: application/json" -d '{"cardReturned":true}'
curl.exe -s -X POST http://localhost:8080/api/bookings/6/checkout -H "Content-Type: application/json" -d '{"cardReturned":false}'
curl.exe -s -X POST http://localhost:8080/api/bookings/8/checkout -H "Content-Type: application/json" -d '{"cardReturned":false}'
curl.exe -s -X POST http://localhost:8080/api/bookings/3/checkout -H "Content-Type: application/json" -d '{"cardReturned":true}'
curl.exe -s -X POST http://localhost:8080/api/bookings/5/checkin
curl.exe -s -X POST http://localhost:8080/api/bookings/5/extend -H "Content-Type: application/json" -d '{"extraDays":1}'
curl.exe -s "http://localhost:8080/api/reports/monthly?month=2026-11"
curl.exe -s "http://localhost:8080/api/reports/monthly?month=2026-01"
curl.exe -s "http://localhost:8080/api/reports/monthly"
curl.exe -s "http://localhost:8080/api/reports/monthly?month=2026-13"
curl.exe -s "http://localhost:8080/api/reports/monthly?month=2026-1"
```

```text
4.3-E1 missing cardReturned => HTTP 400 | body={"error":"cardReturned must be a boolean (true or false)"}
4.3-E2 null cardReturned => HTTP 400 | body={"error":"cardReturned must be a boolean (true or false)"}
4.3-E3 string abc => HTTP 400 | body={"error":"cardReturned must be a boolean (true or false)"}
4.3-E4 string true => HTTP 400 | body={"error":"cardReturned must be a boolean (true or false)"}
4.3-E5 number 1 => HTTP 400 | body={"error":"cardReturned must be a boolean (true or false)"}
4.3-E6 #9999 not found => HTTP 404 | body={"error":"Booking not found"}
4.3-E7 #2 RESERVED => HTTP 409 | body={"error":"Only ACTIVE bookings can be checked out"}
4.3-E8 #13 COMPLETED => HTTP 409 | body={"error":"Only ACTIVE bookings can be checked out"}
4.3-S1 #5 overdue 1d, returned => HTTP 200 | status=COMPLETED | checkoutDate=2026-12-15 | overstay=100000 | card=0 | refund=100000 | extra=0
4.3-S2 #6 overdue 5d->3d, lost => HTTP 200 | status=COMPLETED | checkoutDate=2026-12-15 | overstay=540000 | card=200000 | refund=0 | extra=240000
4.3-S3 #8 on-time, lost => HTTP 200 | status=COMPLETED | checkoutDate=2026-12-15 | overstay=0 | card=200000 | refund=200000 | extra=0
4.3-S4 #3 early, returned => HTTP 200 | status=COMPLETED | checkoutDate=2026-12-15 | overstay=0 | card=0 | refund=800000 | extra=0
4.3-G1 checkin COMPLETED #5 => HTTP 409 | body={"error":"Only RESERVED bookings can be checked in"}
4.3-G2 extend COMPLETED #5 => HTTP 409 | body={"error":"Only RESERVED or ACTIVE bookings can be extended"}
4.3-R1 report 2026-11 => HTTP 200 | body={"month":"2026-11","groups":[{"zoneType":"OPEN","bookingCount":2,"revenue":1340000},{"zoneType":"QUIET","bookingCount":1,"revenue":750000},{"zoneType":"PRIVATE","bookingCount":1,"revenue":2100000}],"totalBookings":4,"totalRevenue":4190000}
4.3-R2 report 2026-01 (empty) => HTTP 200 | body={"month":"2026-01","groups":[{"zoneType":"OPEN","bookingCount":0,"revenue":0},{"zoneType":"QUIET","bookingCount":0,"revenue":0},{"zoneType":"PRIVATE","bookingCount":0,"revenue":0}],"totalBookings":0,"totalRevenue":0}
4.3-R3 report missing month => HTTP 400 | body={"error":"month must be a valid YYYY-MM value"}
4.3-R4 report 2026-13 => HTTP 400 | body={"error":"month must be a valid YYYY-MM value"}
4.3-R5 report 2026-1 => HTTP 400 | body={"error":"month must be a valid YYYY-MM value"}
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `BookingService.calculateExtensionFee(Zone zone, int extraDays)` (dòng 215–218 trong `sample-agent.diff`): `zone.setDailyRate((int) Math.round(zone.getDailyRate() * 0.7));` được gọi trên JPA-managed entity `Zone` bên trong phương thức `extendBooking` có `@Transactional`. | Làm thay đổi vĩnh viễn giá ngày (`daily_rate`) của khu trong MySQL (giảm còn 70%), vi phạm quy tắc *"Gia hạn không được làm thay đổi giá ngày của khu"*. **Ví dụ dữ liệu mẫu:** khi gia hạn đơn `#10` (`Ngo Bao Chau`, khu `#2` Open Hall B, giá `100.000`/ngày) thêm `8` ngày (`> 5`), `daily_rate` của khu `#2` bị ghi đè xuống `70.000`/ngày trong CSDL; mọi đơn tạo mới hoặc gia hạn tiếp theo ở khu `#2` (VD đơn `#20`) đều bị tính sai theo giá `70.000`/ngày (hoặc giảm tiếp xuống `49.000`/ngày nếu gia hạn `>= 6` ngày lần nữa). | Không gọi `zone.setDailyRate(...)`. Dùng biến cục bộ để tính giá chiết khấu: `int dailyRate = zone.getDailyRate(); int discountedRate = (int) Math.round(dailyRate * 0.7); fee += discountedRate * (extraDays - FULL_PRICE_EXTRA_DAYS);`. |
| 2 | `BookingRepository.findByCustomerNameAndStatusNot(...)` (dòng 141) và `BookingService.heldDaysOfOtherBookings(Booking booking)` (dòng 298): `bookingRepository.findByCustomerNameAndStatusNot(booking.getCustomerName(), BookingStatus.COMPLETED)` chỉ loại trừ trạng thái `COMPLETED`, không loại trừ `CANCELLED`. | Cộng cả số ngày của các đơn `CANCELLED` vào hạn mức 20 ngày của khách, vi phạm quy tắc chỉ cộng đơn `RESERVED` và `ACTIVE` (*"Đơn CANCELLED, COMPLETED không cộng vào"*). **Ví dụ dữ liệu mẫu:** khách `Ly Hoang Yen` có đơn `#11` (`RESERVED`, 4 ngày: `2026-12-16`→`2026-12-19`) và đơn `#12` (`CANCELLED`, 12 ngày: `2026-12-20`→`2026-12-31`). Khi gia hạn `#11` thêm `8` ngày, tổng hợp lệ chỉ là `4 + 8 = 12 <= 20` (phải cho phép), nhưng mã lỗi cộng thêm 12 ngày của đơn `#12` đã huỷ làm tổng vượt 20 và trả về `409 Conflict` sai quy tắc. | Thay bằng query chỉ lấy các trạng thái giữ chỗ: `findByCustomerNameAndStatusIn(String customerName, List<BookingStatus> statuses)` với `ACTIVE_STATUSES = List.of(BookingStatus.RESERVED, BookingStatus.ACTIVE)`. |
| 3 | `BookingService.heldDaysOfOtherBookings(Booking booking)` (dòng 297–301) kết hợp với dòng 321 (`int heldDays = heldDaysOfOtherBookings(booking) + lengthOf(booking.getStartDate(), newEndDate);`): vòng lặp trong `heldDaysOfOtherBookings` không loại trừ chính đơn `booking` đang được gia hạn (`!other.getId().equals(booking.getId())`). | Tính trùng (double-count) số ngày cũ của chính đơn đang gia hạn cộng thêm số ngày mới sau gia hạn, khiến các ca gia hạn hợp lệ (tổng đúng 20 ngày hoặc gần 20 ngày) bị chặn sai với mã `409 Conflict`. **Ví dụ dữ liệu mẫu:** khách `Nguyen Minh Anh` có đơn `#1` (`RESERVED`, 5 ngày: `2026-12-15`→`2026-12-19`) và đơn `#7` (`RESERVED`, 10 ngày: `2026-12-22`→`2026-12-31`). Khi gia hạn `#1` thêm `5` ngày, tổng đúng là `(5 + 5) + 10 = 20` ngày (hợp lệ), nhưng `heldDaysOfOtherBookings` cộng cả `#1` (5 ngày) + `#7` (10 ngày) = 15, rồi dòng 321 cộng thêm 10 ngày mới của `#1` thành `25 > 20` → trả `409` sai. | Trong `heldDaysOfOtherBookings(Booking booking)`, lọc bỏ chính đơn đang gia hạn trước khi tính tổng: `.filter(other -> !other.getId().equals(booking.getId()))`. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
### Human Browser Review (http://localhost:5173)
- Người kiểm thử: Nguyễn Tiến Minh — HUMAN_BROWSER_REVIEW: PASS (8/8)
- Đã kiểm tra trực tiếp trên trình duyệt: tạo đơn, tìm kiếm tên khách, lọc loại khu & trạng thái, check-in, gia hạn, xem lịch sử gia hạn (tải lại trang vẫn còn), trả chỗ (hoàn cọc/thu thêm) và báo cáo doanh thu theo tháng.

### git log --oneline (trước commit chốt tài liệu)
490a227 feat: implement checkout and monthly report
bb745b1 feat: implement booking extension and history
8a8edff feat: fix search, zone filter and check-in
d33667b chore: exclude generated artifacts and exam PDF
5aeaf8e docs: add agent rules, specification, plan and agent review
9008d8d Initial commit: original starter-kit

### git diff --stat 9008d8d HEAD (trước commit chốt tài liệu)
 .gitignore                                         |   3 +
 AGENTS.md                                          |  32 +++
 .../com/deskhub/controller/BookingController.java  |  31 ++-
 .../com/deskhub/controller/ReportController.java   |  23 ++
 .../main/java/com/deskhub/dto/CheckoutRequest.java |  18 ++
 .../java/com/deskhub/dto/ExtendBookingRequest.java |  18 ++
 .../main/java/com/deskhub/model/ExtensionLog.java  |  66 ++++++
 .../com/deskhub/repository/BookingRepository.java  |   5 +
 .../deskhub/repository/ExtensionLogRepository.java |   9 +
 .../java/com/deskhub/service/BookingService.java   | 215 +++++++++++++++++-
 deskhub-booking/frontend/src/App.jsx               | 252 ++++++++++++++++++++-
 deskhub-booking/frontend/src/api/bookingsApi.js    |  41 +++-
 deskhub-booking/frontend/src/styles.css            |   1 +
 docs/plan.md                                       |  78 +++++++
 docs/specification.md                              | 225 ++++++++++++++++++
 submission.md                                      | 128 +++++++++--
 16 files changed, 1121 insertions(+), 24 deletions(-)

### git status
nothing to commit, working tree clean

### npm run build (trong deskhub-booking/frontend/)
vite v5.4.21 building for production...
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-B7IJCT-q.css    1.02 kB │ gzip:  0.47 kB
dist/assets/index-D9zOTjCB.js   152.00 kB │ gzip: 48.74 kB
✓ built in 630ms

### Nhận xét phạm vi sửa
Không có tệp nào bị sửa ngoài phạm vi: toàn bộ thay đổi chỉ nằm trong tài liệu chuẩn bị (AGENTS.md, docs/specification.md, docs/plan.md, submission.md), cấu hình ignore (.gitignore) và mã nguồn Backend/Frontend cho đúng 3 nhóm chức năng 4.1, 4.2, 4.3. Tệp sample-agent.diff giữ nguyên bản, không commit .env, PDF đề thi, thư mục build hay node_modules.
```
