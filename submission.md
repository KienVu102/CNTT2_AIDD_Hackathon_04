# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 04
- **Họ và tên:**
- **Lớp:**
- **Link repository GitHub:** https://github.com/KienVu102/CNTT2_AIDD_Hackathon_04
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** Java 17.0.18, Node.js v24.5.0

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này). Ghi rõ tệp và mục chứa quyết định của bạn về trường hợp trả sách bị hỏng nhẹ (mục 4.3):

```text
Quy ước: AGENTS.md
Đặc tả: docs/spec.md (sách hỏng nhẹ: mục "Quy tắc tự quyết")
Kế hoạch: docs/plan.md
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Tìm sách, lọc theo thành viên, nhận sách)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: tìm `harry`, tìm có khoảng trắng ở đầu, lọc thành viên kết hợp trạng thái, `memberId` sai, nhận sách chưa tới ngày, nhận sách hết hạn giữ, phiếu không tồn tại).

```shell
# Nạp lại init.sql, chạy Backend, rồi chạy:
node scripts/evidence.mjs 4.1
```

```text
GET /loans?keyword=harry 
  200 {"ids":[1,6,10,13,14,20]}
GET /loans?keyword=%20Clean%20Code 
  200 {"ids":[2,9,15]}
GET /loans?memberId=1&status=BORROWED 
  200 {"ids":[5]}
GET /loans?memberId=abc 
  400 {"error":"memberId must be a positive integer"}
GET /loans?memberId=999 
  404 {"error":"Member not found"}
POST /loans/4/pickup 
  200 {"loan":{"id":4,"borrowDate":"2026-12-20","dueDate":"2027-01-03","status":"BORROWED","renewalCount":0,"renewedDays":0,"renewalFine":0,"lateFine":0,"damageFee":0,"pointsChange":0,"returnCondition":null,"returnedDate":null,"memberPoints":25}}
POST /loans/2/pickup 
  409 {"error":"Pick-up is allowed from borrowDate to borrowDate + 2"}
POST /loans/3/pickup 
  409 {"error":"Pick-up is allowed from borrowDate to borrowDate + 2"}
POST /loans/999/pickup 
  404 {"error":"Loan not found"}
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Gia hạn và lịch sử)

Ghi các ca: gia hạn phiếu chưa quá hạn, phiếu quá hạn 1–3 ngày, quá hạn 4–5 ngày, quá hạn trên 5 ngày, vượt hạn mức 10 ngày của thành viên, gia hạn lần 3, `extraDays` sai, xem lịch sử.

```shell
node scripts/evidence.mjs 4.2
```

```text
POST /loans/5/renew {"extraDays":3}
  200 {"fine":0,"history":[{"id":1,"loanId":5,"oldDueDate":"2026-12-24","newDueDate":"2026-12-27","extraDays":3,"fine":0,"renewedOn":"2026-12-22"}],"loan":{"id":5,"borrowDate":"2026-12-10","dueDate":"2026-12-27","status":"BORROWED","renewalCount":1,"renewedDays":3,"renewalFine":0,"lateFine":0,"damageFee":0,"pointsChange":0,"returnCondition":null,"returnedDate":null,"memberPoints":40}}
POST /loans/6/renew {"extraDays":7}
  200 {"fine":15000,"history":[{"id":2,"loanId":6,"oldDueDate":"2026-12-19","newDueDate":"2026-12-29","extraDays":7,"fine":15000,"renewedOn":"2026-12-22"}],"loan":{"id":6,"borrowDate":"2026-12-05","dueDate":"2026-12-29","status":"BORROWED","renewalCount":1,"renewedDays":7,"renewalFine":15000,"lateFine":0,"damageFee":0,"pointsChange":0,"returnCondition":null,"returnedDate":null,"memberPoints":15}}
POST /loans/8/renew {"extraDays":1}
  409 {"error":"Loan is more than 5 days overdue"}
POST /loans/10/renew {"extraDays":4}
  409 {"error":"Member renewal quota of 10 days exceeded"}
POST /loans/10/renew {"extraDays":3}
  200 {"fine":0,"history":[{"id":3,"loanId":10,"oldDueDate":"2026-12-26","newDueDate":"2026-12-29","extraDays":3,"fine":0,"renewedOn":"2026-12-22"}],"loan":{"id":10,"borrowDate":"2026-12-12","dueDate":"2026-12-29","status":"BORROWED","renewalCount":1,"renewedDays":3,"renewalFine":0,"lateFine":0,"damageFee":0,"pointsChange":0,"returnCondition":null,"returnedDate":null,"memberPoints":5}}
POST /loans/9/renew {"extraDays":1}
  409 {"error":"Loan was already renewed twice"}
POST /loans/5/renew {"extraDays":1}
  200 {"fine":0,"history":[{"id":1,"loanId":5,"oldDueDate":"2026-12-24","newDueDate":"2026-12-27","extraDays":3,"fine":0,"renewedOn":"2026-12-22"},{"id":4,"loanId":5,"oldDueDate":"2026-12-27","newDueDate":"2026-12-28","extraDays":1,"fine":0,"renewedOn":"2026-12-22"}],"loan":{"id":5,"borrowDate":"2026-12-10","dueDate":"2026-12-28","status":"BORROWED","renewalCount":2,"renewedDays":4,"renewalFine":0,"lateFine":0,"damageFee":0,"pointsChange":0,"returnCondition":null,"returnedDate":null,"memberPoints":40}}
POST /loans/5/renew {"extraDays":1}
  409 {"error":"Loan was already renewed twice"}
POST /loans/11/renew {"extraDays":"3"}
  400 {"error":"extraDays must be an integer from 1 to 7"}
POST /loans/11/renew {"extraDays":2.5}
  400 {"error":"extraDays must be an integer from 1 to 7"}
POST /loans/11/renew {"extraDays":8}
  400 {"error":"extraDays must be an integer from 1 to 7"}
POST /loans/1/renew {"extraDays":1}
  409 {"error":"Loan must be BORROWED"}
POST /loans/999/renew {"extraDays":1}
  404 {"error":"Loan not found"}
GET /loans/6/renewals 
  200 {"history":[{"id":2,"loanId":6,"oldDueDate":"2026-12-19","newDueDate":"2026-12-29","extraDays":7,"fine":15000,"renewedOn":"2026-12-22"}]}
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Trả sách và báo cáo)

Ghi các ca: trả đúng hạn (cộng điểm), trả trễ 1–3 ngày, trả trễ từ 4 ngày, phạt chạm trần giá sách, điểm về 0, `condition` sai, trả phiếu chưa nhận sách, trả sách hỏng nhẹ (theo quyết định của bạn), báo cáo một khoảng ngày, báo cáo sai tham số.

```shell
# Nạp lại database/init.sql, khởi động lại Backend, rồi chạy:
node scripts/evidence.mjs 4.3
```

```text
POST /loans/6/return 
  200 {"loan":{"id":6,"borrowDate":"2026-12-05","dueDate":"2026-12-19","status":"RETURNED","renewalCount":0,"renewedDays":0,"renewalFine":0,"lateFine":15000,"damageFee":0,"pointsChange":0,"returnCondition":"GOOD","returnedDate":"2026-12-22","memberPoints":15}}
POST /loans/7/return 
  200 {"loan":{"id":7,"borrowDate":"2026-12-01","dueDate":"2026-12-15","status":"RETURNED","renewalCount":0,"renewedDays":0,"renewalFine":0,"lateFine":33000,"damageFee":0,"pointsChange":-8,"returnCondition":"GOOD","returnedDate":"2026-12-22","memberPoints":0}}
POST /loans/8/return 
  200 {"loan":{"id":8,"borrowDate":"2026-11-16","dueDate":"2026-11-30","status":"RETURNED","renewalCount":0,"renewedDays":0,"renewalFine":0,"lateFine":79000,"damageFee":0,"pointsChange":-10,"returnCondition":"GOOD","returnedDate":"2026-12-22","memberPoints":15}}
POST /loans/5/return {"condition":"MINOR_DAMAGE"}
  200 {"loan":{"id":5,"borrowDate":"2026-12-10","dueDate":"2026-12-24","status":"RETURNED","renewalCount":0,"renewedDays":0,"renewalFine":0,"lateFine":0,"damageFee":17200,"pointsChange":0,"returnCondition":"MINOR_DAMAGE","returnedDate":"2026-12-22","memberPoints":40}}
POST /loans/11/return {"condition":"GOOD"}
  200 {"loan":{"id":11,"borrowDate":"2026-12-14","dueDate":"2026-12-28","status":"RETURNED","renewalCount":0,"renewedDays":0,"renewalFine":0,"lateFine":0,"damageFee":0,"pointsChange":10,"returnCondition":"GOOD","returnedDate":"2026-12-22","memberPoints":10}}
POST /loans/10/return {"condition":"BROKEN"}
  400 {"error":"condition must be GOOD or MINOR_DAMAGE"}
POST /loans/1/return 
  409 {"error":"Loan must be BORROWED"}
POST /loans/999/return 
  404 {"error":"Loan not found"}
POST /loans/8/renew {"extraDays":1}
  409 {"error":"Loan must be BORROWED"}
POST /loans/8/pickup 
  409 {"error":"Loan must be RESERVED"}
GET /reports/members?from=2026-12-01&to=2026-12-21 
  200 {"report":[{"memberId":1,"fullName":"Nguyen Thu Trang","returnedCount":1,"lateCount":0,"totalFine":0},{"memberId":2,"fullName":"Le Minh Khoa","returnedCount":1,"lateCount":1,"totalFine":70000},{"memberId":3,"fullName":"Pham Bao Ngoc","returnedCount":1,"lateCount":1,"totalFine":56000},{"memberId":4,"fullName":"Tran Duc Huy","returnedCount":1,"lateCount":1,"totalFine":10000}]}
GET /reports/members?from=2026-12-01&to=2026-12-22 
  200 {"report":[{"memberId":1,"fullName":"Nguyen Thu Trang","returnedCount":2,"lateCount":0,"totalFine":0},{"memberId":2,"fullName":"Le Minh Khoa","returnedCount":2,"lateCount":2,"totalFine":85000},{"memberId":3,"fullName":"Pham Bao Ngoc","returnedCount":1,"lateCount":1,"totalFine":56000},{"memberId":4,"fullName":"Tran Duc Huy","returnedCount":2,"lateCount":2,"totalFine":89000},{"memberId":5,"fullName":"Vo Thanh Tam","returnedCount":2,"lateCount":1,"totalFine":33000}]}
GET /reports/members?from=2026-02-30&to=2026-12-01 
  400 {"error":"from is not a valid calendar date"}
GET /reports/members?from=2026-12-02&to=2026-12-01 
  400 {"error":"from must not be after to"}
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `if (usedDays + extraDays >= MEMBER_RENEWAL_DAY_QUOTA)` | Đúng 10 ngày bị chặn: #9 đã gia hạn 7 ngày, gia hạn #10 thêm 3 ngày nhận 409 dù hợp lệ. | Đổi `>=` thành `>`. |
| 2 | `loan.setDueDate(newDueDate); ... log.setOldDueDate(loan.getDueDate());` | Lịch sử ghi hạn cũ bằng hạn mới: #5 thêm 3 ngày ghi 12-27 → 12-27, đúng phải là 12-24 → 12-27. | Lưu `oldDueDate` trước khi đổi và dùng `log.setOldDueDate(oldDueDate)`. |
| 3 | `renewLoan`: sau `findLoan(loanId)` không kiểm `loan.getStatus()` | Phiếu RESERVED #1 (cũng như RETURNED, CANCELLED) vẫn gia hạn được và bị đổi hạn trả. | Trả 409 nếu `loan.getStatus() != LoanStatus.BORROWED`. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
$ git log --oneline
5b9d089 docs: map grading criteria to code
e80976a docs: add review of sample diff and evidence script
4e2d987 feat: return books, reward points and member report
79ced06 feat: renew loans with late fine and history
5e4551a feat: fix title search, add member filter and pick-up
2bde3cc docs: add agent rules, spec and plan
c6e43a0 chore: import unmodified starter kit

$ git diff --stat c6e43a0 HEAD
 AGENTS.md                                          |   7 +
 .../com/booknest/controller/LoanController.java    |  30 ++++-
 .../com/booknest/controller/ReportController.java  |  22 +++
 .../java/com/booknest/dto/MemberReportRow.java     |   3 +
 .../booknest/exception/GlobalExceptionHandler.java |   5 +
 .../main/java/com/booknest/model/RenewalLog.java   |  43 ++++++
 .../booknest/repository/RenewalLogRepository.java  |   9 ++
 .../java/com/booknest/service/LoanService.java     | 149 ++++++++++++++++++++-
 booknest-library/frontend/src/App.jsx              | 122 +++++++++++++++--
 booknest-library/frontend/src/api/loansApi.js      |  21 ++-
 booknest-library/frontend/src/styles.css           |   3 +
 docs/grading-map.md                                |  12 ++
 docs/plan.md                                       |   7 +
 docs/spec.md                                       |  22 +++
 scripts/evidence.mjs                               |  24 ++++
 submission.md                                      |  12 +-
 16 files changed, 471 insertions(+), 20 deletions(-)

$ npm run build (trong booknest-library/frontend/)
vite v5.4.21 building for production...
transforming...
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-CcGgTu81.css    1.08 kB │ gzip:  0.51 kB
dist/assets/index-DPRRpK-4.js   150.58 kB │ gzip: 48.48 kB
✓ built in 503ms

$ git status
On branch main
nothing to commit, working tree clean
```

Nhận xét phạm vi sửa: Không có tệp nào bị sửa ngoài phạm vi. Các tệp `database/init.sql`, `sample-agent.diff`, `.env` được giữ nguyên; toàn bộ thay đổi chỉ nằm trong tài liệu quy ước/đặc tả/kế hoạch, mã nguồn Backend/Frontend phục vụ 3 nhóm chức năng 4.1–4.3, script kiểm chứng và `submission.md`.
