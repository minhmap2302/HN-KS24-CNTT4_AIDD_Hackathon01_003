# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 13
- **Họ và tên:** Nguyễn Tiến Minh
- **Lớp:** CNTT4
- **Link repository GitHub:** (PENDING)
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
PENDING — sẽ bổ sung sau khi triển khai và chạy kiểm chứng thực tế tại FAST-TRACK-04
```

```text
PENDING
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Trả chỗ và báo cáo)

Ghi các ca: quá hạn 1–3 ngày, quá hạn từ 4 ngày (chạm trần 3 ngày), mất thẻ, thiếu `cardReturned`, trả chỗ đơn chưa check-in, gia hạn khi khu đã hết chỗ (theo quyết định của bạn), báo cáo một tháng, báo cáo sai tham số.

```shell
PENDING — sẽ bổ sung sau khi triển khai và chạy kiểm chứng thực tế tại FAST-TRACK-05
```

```text
PENDING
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
PENDING — hoàn thiện sau FAST-TRACK-06.
(Trạng thái baseline hiện tại: commit đầu tiên 9008d8d "Initial commit: original starter-kit"; npm run build baseline PASS trong 1.11s).
```
