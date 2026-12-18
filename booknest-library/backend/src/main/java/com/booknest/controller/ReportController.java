package com.booknest.controller;

import com.booknest.service.LoanService;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
  private final LoanService loanService;

  public ReportController(LoanService loanService) {
    this.loanService = loanService;
  }

  @GetMapping("/members")
  public Map<String, Object> memberReport(
      @RequestParam(required = false) String from,
      @RequestParam(required = false) String to) {
    return Map.of("report", loanService.memberReport(from, to));
  }
}
