import { useEffect, useRef, useState } from "react";
import { createLoan, fetchBooks, fetchHealth, fetchLoans, fetchMembers, loanAction, fetchRenewals, fetchMemberReport } from "./api/loansApi";

const INITIAL_FORM = {
  memberId: "",
  bookId: "",
  borrowDate: "",
};

const STATUS_LABELS = {
  RESERVED: "Đã đặt",
  BORROWED: "Đang mượn",
  RETURNED: "Đã trả",
  CANCELLED: "Đã huỷ",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [books, setBooks] = useState([]);
  const [members, setMembers] = useState([]);
  const [loans, setLoans] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", keyword: "", memberId: "" });
  const [inputs, setInputs] = useState({});
  const [history, setHistory] = useState(null);
  const [range, setRange] = useState({ from: "", to: "" });
  const [report, setReport] = useState(null);
  const latestRequest = useRef(0);
  const [banner, setBanner] = useState(null);

  async function refreshList(nextFilters = filters) {
    const requestId = ++latestRequest.current;
    try {
      const [healthData, loansData, membersData] = await Promise.all([
        fetchHealth(),
        fetchLoans(nextFilters),
        fetchMembers(),
      ]);
      if (requestId !== latestRequest.current) return;
      setToday(healthData.today);
      setLoans(loansData.loans);
      setMembers(membersData.members);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
    fetchBooks()
      .then((data) => setBooks(data.books))
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createLoan({
        memberId: Number(form.memberId || members[0]?.id),
        bookId: Number(form.bookId || books[0]?.id),
        borrowDate: form.borrowDate || today,
      });
      setBanner({ type: "ok", text: `Đã tạo phiếu mượn #${data.loan.id}, hạn trả ${data.loan.dueDate}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  async function runAction(loan, action, body) {
    try {
      const data = await loanAction(loan.id, action, body);
      const done = {
        pickup: "Đã nhận sách",
        renew: `Đã gia hạn, hạn mới ${data.loan.dueDate}, phạt ${money(data.fine)}`,
        return: `Đã trả sách, phạt trễ ${money(data.loan.lateFine)}, phí hỏng ${money(data.loan.damageFee)}, điểm ${data.loan.pointsChange}`,
      };
      setBanner({ type: "ok", text: `Phiếu #${loan.id}: ${done[action]}` });
      if (action === "renew") setHistory({ id: loan.id, rows: data.history });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: `Phiếu #${loan.id}: ${err.message}` });
    }
  }

  async function showHistory(id) {
    try {
      setHistory({ id, rows: (await fetchRenewals(id)).history });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function showReport() {
    try {
      setReport((await fetchMemberReport(range.from, range.to)).report);
    } catch (err) {
      setReport(null);
      setBanner({ type: "err", text: err.message });
    }
  }

  const setInput = (id, field, value) => setInputs((all) => ({ ...all, [id]: { ...all[id], [field]: value } }));

  return (
    <div>
      <h1>BookNest</h1>
      <div className="meta">Quản lý mượn sách thư viện · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo phiếu mượn (đặt giữ sách)</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.memberId} onChange={(e) => setForm({ ...form, memberId: e.target.value })}>
            {members.map((member) => (
              <option key={member.id} value={member.id}>
                {member.fullName} ({member.points} điểm)
              </option>
            ))}
          </select>
          <select value={form.bookId} onChange={(e) => setForm({ ...form, bookId: e.target.value })}>
            {books.map((book) => (
              <option key={book.id} value={book.id}>
                {book.title}
              </option>
            ))}
          </select>
          <label>
            Ngày hẹn lấy <input type="date" value={form.borrowDate || today} onChange={(e) => setForm({ ...form, borrowDate: e.target.value })} />
          </label>
          <button type="submit">Tạo phiếu</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <input
            placeholder="Tìm theo tên sách"
            value={filters.keyword}
            onChange={(e) => changeFilter("keyword", e.target.value)}
          />
          <select value={filters.memberId} onChange={(e) => changeFilter("memberId", e.target.value)}>
            <option value="">Tất cả thành viên</option>
            {members.map((m) => <option key={m.id} value={m.id}>{m.fullName}</option>)}
          </select>
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Sách</th><th>Thành viên</th><th>Ngày mượn</th><th>Hạn trả</th><th>Phạt</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {loans.map((loan) => (
              <tr key={loan.id}>
                <td>{loan.id}</td>
                <td>{loan.book?.title}</td>
                <td>{loan.member?.fullName}</td>
                <td>{loan.borrowDate}</td>
                <td>{loan.dueDate}</td>
                <td>{money(loan.renewalFine + loan.lateFine)}{loan.damageFee > 0 && <div>Phí hỏng: {money(loan.damageFee)}</div>}</td>
                <td>{STATUS_LABELS[loan.status] || loan.status}</td>
                <td>
                  {loan.status === "RESERVED" && <button onClick={() => runAction(loan, "pickup")}>Nhận sách</button>}
                  {loan.status === "BORROWED" && (
                    <div className="actions">
                      <input type="number" min="1" max="7" aria-label="Số ngày gia hạn" value={inputs[loan.id]?.days ?? "1"}
                        onChange={(e) => setInput(loan.id, "days", e.target.value)} />
                      <button onClick={() => runAction(loan, "renew", { extraDays: Number(inputs[loan.id]?.days ?? 1) })}>Gia hạn</button>
                      <select aria-label="Tình trạng sách" value={inputs[loan.id]?.condition ?? "GOOD"}
                        onChange={(e) => setInput(loan.id, "condition", e.target.value)}>
                        <option value="GOOD">Bình thường</option>
                        <option value="MINOR_DAMAGE">Hỏng nhẹ</option>
                      </select>
                      <button onClick={() => runAction(loan, "return", { condition: inputs[loan.id]?.condition ?? "GOOD" })}>Trả sách</button>
                    </div>
                  )}
                  <button className="secondary" onClick={() => showHistory(loan.id)}>Lịch sử</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {history && (
        <div className="card">
          <h3>Lịch sử gia hạn phiếu #{history.id}</h3>
          {history.rows.length === 0 ? <p>Chưa có lịch sử gia hạn được ghi.</p> : (
            <table>
              <thead><tr><th>Ngày thực hiện</th><th>Hạn cũ</th><th>Hạn mới</th><th>Số ngày</th><th>Phạt</th></tr></thead>
              <tbody>
                {history.rows.map((r) => (
                  <tr key={r.id}><td>{r.renewedOn}</td><td>{r.oldDueDate}</td><td>{r.newDueDate}</td><td>{r.extraDays}</td><td>{money(r.fine)}</td></tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <div className="card">
        <h3>Báo cáo theo thành viên</h3>
        <div className="filter-row">
          <label>Từ <input type="date" value={range.from} onChange={(e) => setRange({ ...range, from: e.target.value })} /></label>
          <label>Đến <input type="date" value={range.to} onChange={(e) => setRange({ ...range, to: e.target.value })} /></label>
          <button onClick={showReport}>Xem báo cáo</button>
        </div>
        {report && (report.length === 0 ? <p>Không có phiếu trả trong khoảng này.</p> : (
          <table>
            <thead><tr><th>Mã</th><th>Thành viên</th><th>Đã trả</th><th>Trả trễ</th><th>Tổng phạt</th></tr></thead>
            <tbody>
              {report.map((r) => (
                <tr key={r.memberId}><td>{r.memberId}</td><td>{r.fullName}</td><td>{r.returnedCount}</td><td>{r.lateCount}</td><td>{money(r.totalFine)}</td></tr>
              ))}
            </tbody>
          </table>
        ))}
      </div>
    </div>
  );
}
