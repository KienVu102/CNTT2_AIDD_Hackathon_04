package com.booknest.service;

import com.booknest.dto.CreateLoanRequest;
import com.booknest.dto.MemberReportRow;
import com.booknest.exception.ApiException;
import com.booknest.model.Book;
import com.booknest.model.Loan;
import com.booknest.model.LoanStatus;
import com.booknest.model.Member;
import com.booknest.model.RenewalLog;
import com.booknest.repository.BookRepository;
import com.booknest.repository.LoanRepository;
import com.booknest.repository.MemberRepository;
import com.booknest.repository.RenewalLogRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanService {
  public static final int LOAN_DAYS = 14;
  public static final int MAX_ACTIVE_LOANS = 3;
  private static final List<LoanStatus> ACTIVE_STATUSES = List.of(LoanStatus.RESERVED, LoanStatus.BORROWED);

  private final LoanRepository loanRepository;
  private final BookRepository bookRepository;
  private final MemberRepository memberRepository;
  private final RenewalLogRepository renewalLogRepository;
  private final String configuredToday;

  public LoanService(
      LoanRepository loanRepository,
      BookRepository bookRepository,
      MemberRepository memberRepository,
      RenewalLogRepository renewalLogRepository,
      @Value("${booknest.today:2026-12-22}") String configuredToday) {
    this.loanRepository = loanRepository;
    this.bookRepository = bookRepository;
    this.memberRepository = memberRepository;
    this.renewalLogRepository = renewalLogRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<Book> listBooks() {
    return bookRepository.findAllByOrderByIdAsc();
  }

  public List<Member> listMembers() {
    return memberRepository.findAllByOrderByIdAsc();
  }

  public List<Loan> listLoans(String statusFilter, String keywordFilter, String memberIdFilter) {
    LoanStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = LoanStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    Long memberId = memberIdFilter == null ? null : parseMemberId(memberIdFilter);
    String keyword = keywordFilter == null ? "" : keywordFilter.strip().toLowerCase(Locale.ROOT);

    List<Loan> loans = loanRepository.findAllByOrderByIdAsc();
    if (status != null) {
      final LoanStatus targetStatus = status;
      loans = loans.stream().filter(l -> l.getStatus() == targetStatus).toList();
    }
    if (!keyword.isEmpty()) {
      loans = loans.stream()
          .filter(l -> l.getBook().getTitle().toLowerCase(Locale.ROOT).contains(keyword))
          .toList();
    }
    if (memberId != null) {
      loans = loans.stream().filter(l -> l.getMember().getId().equals(memberId)).toList();
    }
    return loans;
  }

  private Long parseMemberId(String raw) {
    long id = 0;
    try {
      if (raw.matches("\\d+")) id = Long.parseLong(raw);
    } catch (NumberFormatException ignored) {
      // too large: rejected below
    }
    if (id <= 0) throw new ApiException(HttpStatus.BAD_REQUEST, "memberId must be a positive integer");
    if (!memberRepository.existsById(id)) throw new ApiException(HttpStatus.NOT_FOUND, "Member not found");
    return id;
  }

  private Loan findLoan(Long id) {
    return loanRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Loan not found"));
  }

  private void requireStatus(Loan loan, LoanStatus expected) {
    if (loan.getStatus() != expected) {
      throw new ApiException(HttpStatus.CONFLICT, "Loan must be " + expected);
    }
  }

  @Transactional
  public Loan pickUp(Long id) {
    Loan loan = findLoan(id);
    requireStatus(loan, LoanStatus.RESERVED);
    LocalDate today = getToday();
    if (today.isBefore(loan.getBorrowDate()) || today.isAfter(loan.getBorrowDate().plusDays(2))) {
      throw new ApiException(HttpStatus.CONFLICT, "Pick-up is allowed from borrowDate to borrowDate + 2");
    }
    loan.setStatus(LoanStatus.BORROWED);
    return loanRepository.save(loan);
  }

  static int lateDays(LocalDate dueDate, LocalDate today) {
    return (int) Math.max(0, ChronoUnit.DAYS.between(dueDate, today));
  }

  static int lateFine(int days, int dailyFine, int price) {
    long units = Math.min(days, 3) + 2L * Math.max(days - 3, 0);
    return (int) Math.min(units * dailyFine, price);
  }

  public List<RenewalLog> renewalHistory(Long id) {
    findLoan(id);
    return renewalLogRepository.findByLoanIdOrderByIdAsc(id);
  }

  @Transactional
  public Map<String, Object> renew(Long id, Integer extraDays) {
    if (extraDays == null || extraDays < 1 || extraDays > 7) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "extraDays must be an integer from 1 to 7");
    }
    Loan loan = findLoan(id);
    requireStatus(loan, LoanStatus.BORROWED);
    LocalDate today = getToday();
    LocalDate oldDueDate = loan.getDueDate();
    int late = lateDays(oldDueDate, today);
    if (late > 5) throw new ApiException(HttpStatus.CONFLICT, "Loan is more than 5 days overdue");
    if (loan.getRenewalCount() >= 2) throw new ApiException(HttpStatus.CONFLICT, "Loan was already renewed twice");
    Long memberId = loan.getMember().getId();
    int usedDays = loanRepository.findAllByOrderByIdAsc().stream()
        .filter(l -> l.getStatus() == LoanStatus.BORROWED && l.getMember().getId().equals(memberId))
        .mapToInt(Loan::getRenewedDays)
        .sum();
    if (usedDays + extraDays > 10) {
      throw new ApiException(HttpStatus.CONFLICT, "Member renewal quota of 10 days exceeded");
    }
    int fine = lateFine(late, loan.getBook().getDailyFine(), loan.getBook().getPrice());
    LocalDate newDueDate = (late > 0 ? today : oldDueDate).plusDays(extraDays);
    loan.setDueDate(newDueDate);
    loan.setRenewalCount(loan.getRenewalCount() + 1);
    loan.setRenewedDays(loan.getRenewedDays() + extraDays);
    loan.setRenewalFine(loan.getRenewalFine() + fine);
    loanRepository.save(loan);
    renewalLogRepository.save(new RenewalLog(id, oldDueDate, newDueDate, extraDays, fine, today));
    return Map.of("loan", loan, "fine", fine, "history", renewalLogRepository.findByLoanIdOrderByIdAsc(id));
  }

  @Transactional
  public Loan returnLoan(Long id, String condition) {
    if (!condition.equals("GOOD") && !condition.equals("MINOR_DAMAGE")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "condition must be GOOD or MINOR_DAMAGE");
    }
    Loan loan = findLoan(id);
    requireStatus(loan, LoanStatus.BORROWED);
    LocalDate today = getToday();
    int late = lateDays(loan.getDueDate(), today);
    boolean damaged = condition.equals("MINOR_DAMAGE");
    Member member = loan.getMember();
    int change = late == 0 ? (damaged ? 0 : 10) : late <= 3 ? 0 : -Math.min(10, member.getPoints());

    loan.setLateFine(lateFine(late, loan.getBook().getDailyFine(), loan.getBook().getPrice()));
    loan.setDamageFee(damaged ? (int) (loan.getBook().getPrice() * 20L / 100) : 0);
    loan.setPointsChange(change);
    loan.setReturnCondition(condition);
    loan.setReturnedDate(today);
    loan.setStatus(LoanStatus.RETURNED);
    member.setPoints(member.getPoints() + change);
    memberRepository.save(member);
    loanRepository.save(loan);
    return loan;
  }

  public List<MemberReportRow> memberReport(String rawFrom, String rawTo) {
    LocalDate from = parseStrictDate(rawFrom, "from");
    LocalDate to = parseStrictDate(rawTo, "to");
    if (from.isAfter(to)) throw new ApiException(HttpStatus.BAD_REQUEST, "from must not be after to");

    Map<Long, List<Loan>> byMember = loanRepository.findAllByOrderByIdAsc().stream()
        .filter(l -> l.getStatus() == LoanStatus.RETURNED && l.getReturnedDate() != null)
        .filter(l -> !l.getReturnedDate().isBefore(from) && !l.getReturnedDate().isAfter(to))
        .collect(Collectors.groupingBy(l -> l.getMember().getId(), TreeMap::new, Collectors.toList()));

    return byMember.entrySet().stream()
        .map(e -> new MemberReportRow(
            e.getKey(),
            e.getValue().get(0).getMember().getFullName(),
            e.getValue().size(),
            (int) e.getValue().stream().filter(l -> l.getReturnedDate().isAfter(l.getDueDate())).count(),
            e.getValue().stream().mapToLong(l -> (long) l.getRenewalFine() + l.getLateFine()).sum()))
        .toList();
  }

  public Loan createLoan(CreateLoanRequest request) {
    if (request == null || request.getMemberId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "memberId is required");
    }
    if (request.getBookId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "bookId is required");
    }
    LocalDate borrowDate = parseStrictDate(request.getBorrowDate(), "borrowDate");
    if (borrowDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "borrowDate cannot be in the past");
    }
    Member member = memberRepository.findById(request.getMemberId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Member not found"));
    Book book = bookRepository.findById(request.getBookId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Book not found"));
    if (loanRepository.countByMemberIdAndStatusIn(member.getId(), ACTIVE_STATUSES) >= MAX_ACTIVE_LOANS) {
      throw new ApiException(HttpStatus.CONFLICT, "A member holds at most 3 loans (RESERVED or BORROWED)");
    }

    Loan loan = new Loan();
    loan.setBook(book);
    loan.setMember(member);
    loan.setBorrowDate(borrowDate);
    loan.setDueDate(borrowDate.plusDays(LOAN_DAYS));
    loan.setStatus(LoanStatus.RESERVED);
    return loanRepository.save(loan);
  }
}
