// Usage (backend running, freshly loaded init.sql): node scripts/evidence.mjs 4.1 | 4.2 | 4.3
const G = (p) => ["GET", p];
const P = (p, b) => ["POST", p, b];
const renew = (id, extraDays) => P(`/loans/${id}/renew`, { extraDays });
const back = (id, condition) => P(`/loans/${id}/return`, condition && { condition });
const cases = {
  "4.1": [G("/loans?keyword=harry"), G("/loans?keyword=%20Clean%20Code"), G("/loans?memberId=1&status=BORROWED"),
    G("/loans?memberId=abc"), G("/loans?memberId=999"), P("/loans/4/pickup"), P("/loans/2/pickup"), P("/loans/3/pickup"), P("/loans/999/pickup")],
  "4.2": [renew(5, 3), renew(6, 7), renew(8, 1), renew(10, 4), renew(10, 3), renew(9, 1), renew(5, 1), renew(5, 1),
    renew(11, "3"), renew(11, 2.5), renew(11, 8), renew(1, 1), renew(999, 1), G("/loans/6/renewals")],
  "4.3": [back(6), back(7), back(8), back(5, "MINOR_DAMAGE"), back(11, "GOOD"), back(10, "BROKEN"), back(1), back(999),
    renew(8, 1), P("/loans/8/pickup"), G("/reports/members?from=2026-12-01&to=2026-12-21"),
    G("/reports/members?from=2026-12-01&to=2026-12-22"), G("/reports/members?from=2026-02-30&to=2026-12-01"), G("/reports/members?from=2026-12-02&to=2026-12-01")],
};
for (const [method, path, body] of cases[process.argv[2]] ?? []) {
  const res = await fetch(`http://localhost:8080/api${path}`, {
    method, headers: { "Content-Type": "application/json" }, body: body && JSON.stringify(body),
  });
  const data = await res.json().catch(() => ({}));
  // Loan lists are shortened to their ids
  const shown = data.loans ? { ids: data.loans.map((l) => l.id) } : data;
  if (shown.loan) { const { book, member, ...rest } = shown.loan; shown.loan = { ...rest, memberPoints: member.points }; }
  console.log(`${method} ${path} ${body ? JSON.stringify(body) : ""}\n  ${res.status} ${JSON.stringify(shown)}`);
}
