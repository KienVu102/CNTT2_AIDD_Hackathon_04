async function parseResponse(res) {
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function fetchHealth() {
  return parseResponse(await fetch("/api/health"));
}

export async function fetchBooks() {
  return parseResponse(await fetch("/api/books"));
}

export async function fetchMembers() {
  return parseResponse(await fetch("/api/members"));
}

export async function fetchLoans({ status = "", keyword = "", memberId = "" } = {}) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  if (keyword) params.set("keyword", keyword);
  if (memberId) params.set("memberId", memberId);
  const query = params.toString();
  return parseResponse(await fetch(`/api/loans${query ? `?${query}` : ""}`));
}

export async function createLoan(payload) {
  return parseResponse(
    await fetch("/api/loans", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}

export async function loanAction(id, action, body) {
  return parseResponse(
    await fetch(`/api/loans/${id}/${action}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: body ? JSON.stringify(body) : undefined,
    })
  );
}

export async function fetchRenewals(id) {
  return parseResponse(await fetch(`/api/loans/${id}/renewals`));
}

export async function fetchMemberReport(from, to) {
  return parseResponse(await fetch(`/api/reports/members?${new URLSearchParams({ from, to })}`));
}
