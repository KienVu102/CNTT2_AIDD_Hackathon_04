package com.booknest.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "renewal_logs")
public class RenewalLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @Column(name = "loan_id", nullable = false)
  private Long loanId;
  @Column(name = "old_due_date", nullable = false)
  private LocalDate oldDueDate;
  @Column(name = "new_due_date", nullable = false)
  private LocalDate newDueDate;
  @Column(name = "extra_days", nullable = false)
  private int extraDays;
  @Column(nullable = false)
  private int fine;
  @Column(name = "renewed_on", nullable = false)
  private LocalDate renewedOn;

  protected RenewalLog() {}

  public RenewalLog(Long loanId, LocalDate oldDueDate, LocalDate newDueDate, int extraDays, int fine, LocalDate renewedOn) {
    this.loanId = loanId;
    this.oldDueDate = oldDueDate;
    this.newDueDate = newDueDate;
    this.extraDays = extraDays;
    this.fine = fine;
    this.renewedOn = renewedOn;
  }

  public Long getId() { return id; }
  public Long getLoanId() { return loanId; }
  public LocalDate getOldDueDate() { return oldDueDate; }
  public LocalDate getNewDueDate() { return newDueDate; }
  public int getExtraDays() { return extraDays; }
  public int getFine() { return fine; }
  public LocalDate getRenewedOn() { return renewedOn; }
}
