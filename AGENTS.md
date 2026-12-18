# Quy ước cho agent
- Backend: controller chỉ đọc request, mọi quy tắc nằm trong service. Lỗi ném ApiException, trả {"error": "..."} với 400/404/409.
- Ngày hiện tại chỉ lấy từ LoanService.getToday(). Cấm LocalDate.now().
- Không viết cứng id, ngày, số tiền, số điểm của dữ liệu mẫu.
- Tiền, điểm là số nguyên. Tên mới bằng tiếng Anh.
- Không sửa init.sql, .env, sample-agent.diff. Không commit .env, build/, .gradle/, node_modules/.
- Mỗi bước: chạy lại ca kiểm trong docs/plan.md rồi mới commit.
