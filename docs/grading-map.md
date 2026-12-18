# Đối chiếu tiêu chí và mã nguồn
Đường dẫn Java tính từ booknest-library/backend/src/main/java/com/booknest.

| Tiêu chí | Vị trí | Cách kiểm |
|---|---|---|
| Tìm sách, lọc thành viên | service/LoanService.java: listLoans, parseMemberId | scripts/evidence.mjs 4.1 |
| Nhận sách | LoanService.pickUp; controller/LoanController.java | scripts/evidence.mjs 4.1 |
| Gia hạn, phạt, hạn mức | LoanService.renew, lateDays, lateFine | scripts/evidence.mjs 4.2 |
| Lịch sử gia hạn | model/RenewalLog.java; bảng renewal_logs | GET /api/loans/{id}/renewals |
| Trả sách, điểm, hỏng nhẹ | LoanService.returnLoan; docs/spec.md | scripts/evidence.mjs 4.3 |
| Báo cáo | LoanService.memberReport; controller/ReportController.java | scripts/evidence.mjs 4.3 |
| Giao diện | booknest-library/frontend/src/App.jsx | npm run dev |
