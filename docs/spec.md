# Đặc tả
Quy tắc nền: TODAY từ BOOKNEST_TODAY; trễ = max(0, TODAY - dueDate); phạt 3 ngày đầu 1x, từ ngày 4 là 2x, mỗi lần tính không quá giá sách.

## API
- GET /api/loans?status&keyword&memberId: keyword được strip, không phân biệt hoa thường, rỗng thì bỏ qua. memberId không phải số nguyên dương (kể cả rỗng) -> 400; không tồn tại -> 404.
- POST /api/loans/{id}/pickup: RESERVED và borrowDate <= TODAY <= borrowDate+2, sai -> 409.
- POST /api/loans/{id}/renew {"extraDays":n}: thứ tự kiểm: n là số nguyên JSON 1..7 (400), tồn tại (404), BORROWED, trễ <= 5, đã gia hạn < 2 lần, tổng renewedDays các phiếu BORROWED của thành viên + n <= 10 (đều 409). Hạn mới = (trễ > 0 ? TODAY : dueDate) + n.
- GET /api/loans/{id}/renewals: lịch sử (bảng renewal_logs, Hibernate tự tạo).
- POST /api/loans/{id}/return, body tuỳ chọn {"condition":"GOOD"|"MINOR_DAMAGE"}; giá trị khác -> 400; không BORROWED -> 409. GOOD: đúng hạn +10, trễ 1..3: 0, trễ >= 4: -10 (điểm không âm).
- GET /api/reports/members?from&to: tính cả hai đầu; thiếu, sai định dạng, ngày không có thật, from > to -> 400. Mỗi thành viên: returnedCount, lateCount (returnedDate > dueDate), totalFine = renewalFine + lateFine; sắp theo memberId.

## Quy tắc tự quyết: trả sách hỏng nhẹ
- Câu hỏi: MINOR_DAMAGE có thu phí không, bao nhiêu, ảnh hưởng điểm thế nào?
- Quyết định: thu damageFee = 20% giá sách (làm tròn xuống đồng). Không được +10 điểm; vẫn bị -10 nếu trễ >= 4 ngày. Phí không gộp vào lateFine, không tính vào báo cáo.
- Lý do: phí tỉ lệ theo giá trị sách, đủ bù sửa chữa; làm hỏng thì không nên được thưởng.
- Ca kiểm: sách giá 86.000, trả đúng hạn, MINOR_DAMAGE -> damageFee 17.200, lateFine 0, pointsChange 0.

## Trường hợp biên
Trễ đúng 5 ngày vẫn gia hạn, 6 ngày bị chặn. Tổng đúng 10 ngày hợp lệ. Gia hạn lỗi thì không đổi dữ liệu. Phiếu RETURNED không gia hạn, không nhận, không trả lại.

## Ngoài phạm vi
Đăng nhập, quản lý tồn kho, huỷ phiếu, tự huỷ phiếu hết hạn giữ, thu tiền thực tế.
