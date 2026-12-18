package com.booknest.controller;

import com.booknest.dto.CreateLoanRequest;
import com.booknest.model.Loan;
import com.fasterxml.jackson.databind.JsonNode;
import com.booknest.service.LoanService;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/loans")
public class LoanController {
  private final LoanService loanService;

  public LoanController(LoanService loanService) {
    this.loanService = loanService;
  }

  @GetMapping
  public Map<String, List<Loan>> listLoans(
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String keyword,
      @RequestParam(required = false) String memberId) {
    return Map.of("loans", loanService.listLoans(status, keyword, memberId));
  }

  @PostMapping("/{id}/renew")
  public Map<String, Object> renew(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
    JsonNode value = body == null ? null : body.get("extraDays");
    boolean whole = value != null && value.isIntegralNumber() && value.canConvertToInt();
    return loanService.renew(id, whole ? value.intValue() : null);
  }

  @GetMapping("/{id}/renewals")
  public Map<String, Object> renewals(@PathVariable Long id) {
    return Map.of("history", loanService.renewalHistory(id));
  }

  @PostMapping("/{id}/return")
  public Map<String, Loan> returnLoan(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
    JsonNode value = body == null ? null : body.get("condition");
    String condition = value == null || value.isNull() ? "GOOD" : value.isTextual() ? value.textValue() : "";
    return Map.of("loan", loanService.returnLoan(id, condition));
  }

  @PostMapping("/{id}/pickup")
  public Map<String, Loan> pickUp(@PathVariable Long id) {
    return Map.of("loan", loanService.pickUp(id));
  }

  @PostMapping
  public ResponseEntity<Map<String, Loan>> createLoan(@RequestBody CreateLoanRequest request) {
    Loan created = loanService.createLoan(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("loan", created));
  }
}
