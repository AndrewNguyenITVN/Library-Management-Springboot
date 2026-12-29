package com.library.LibraryManagement.service.impl;

import com.library.LibraryManagement.dto.BorrowingDTO;
import com.library.LibraryManagement.dto.FinePaymentDTO;
import com.library.LibraryManagement.entity.Book;
import com.library.LibraryManagement.entity.Borrowing;
import com.library.LibraryManagement.entity.Borrowing.DamageStatus;
import com.library.LibraryManagement.entity.FinePayment.PaymentStatus;
import com.library.LibraryManagement.entity.Reader;
import com.library.LibraryManagement.entity.Reader.ReaderStatus;
import com.library.LibraryManagement.exception.BusinessException;
import com.library.LibraryManagement.mapper.BorrowingMapper;
import com.library.LibraryManagement.repository.BookRepository;
import com.library.LibraryManagement.repository.BorrowingRepository;
import com.library.LibraryManagement.repository.FinePaymentRepository;
import com.library.LibraryManagement.repository.ReaderRepository;
import com.library.LibraryManagement.service.BorrowBookService;
import com.library.LibraryManagement.service.EmailService;
import com.library.LibraryManagement.service.FinePaymentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BorrowBookServiceImpl implements BorrowBookService {
    @Autowired
    private BorrowingRepository borrowingRepository;

    @Autowired
    private ReaderRepository readerRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private FinePaymentRepository finePaymentRepository;

    @Autowired
    private FinePaymentService finePaymentService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private BorrowingMapper borrowingMapper;

    @Override
    @Transactional
    public void borrowBook(String identityCard, String bookSeri, String notes) {
        Reader reader = readerRepository.findByIdentityCard(identityCard);
        if (reader == null) {
            throw BusinessException.notFound("Độc giả không tồn tại");
        }
        requireCanBorrow(reader);

        Book book = bookRepository.findByBookSeri(bookSeri);
        if (book == null) {
            throw BusinessException.notFound("Sách không tồn tại");
        }
        if (bookRepository.takeOneFromStock(book.getId()) == 0) {
            throw BusinessException.conflict("Sách đã hết hàng");
        }
        readerRepository.incrementTotalBorrowed(reader.getId());

        Borrowing borrowing = new Borrowing();
        borrowing.setBookId(book);
        borrowing.setReaderId(reader);
        borrowing.setIdentityCard(reader.getIdentityCard());
        borrowing.setBookSeri(book.getBookSeri());
        borrowing.setBorrowedAt(new Date());

        // Set due date to 7 days from now
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 7);
        borrowing.setDueDate(cal.getTime());

        borrowing.setReturnedAt(null);
        borrowing.setStatus(0); // 0 = borrowed, 1 = returned
        borrowing.setFineAmount(BigDecimal.ZERO);
        borrowing.setFinePaid(false);
        borrowing.setDamageStatus(DamageStatus.NONE);
        borrowing.setDamageFine(BigDecimal.ZERO);
        borrowing.setNotes(notes);

        Borrowing savedBorrowing = borrowingRepository.save(borrowing);

        // Send only after commit: no mail for a rolled-back borrowing, and no row locks held during SMTP
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.sendBorrowingConfirmationEmail(savedBorrowing);
            }
        });
    }

    private void requireCanBorrow(Reader reader) {
        if (reader.getStatus() == ReaderStatus.SUSPENDED || reader.getStatus() == ReaderStatus.BLOCKED) {
            throw BusinessException.conflict("Độc giả đang bị tạm ngưng hoặc bị khóa");
        }
        // The card is still valid on its expiry date; no date means it does not expire
        if (reader.getCardExpiryDate() != null
                && new java.sql.Date(reader.getCardExpiryDate().getTime()).toLocalDate().isBefore(LocalDate.now())) {
            throw BusinessException.conflict("Thẻ thư viện đã hết hạn");
        }
    }

    @Override
    @Transactional
    public void returnBook(int borrowingId, DamageStatus damageStatus, BigDecimal damageFine, String notes) {
        if (damageFine != null && damageFine.signum() < 0) {
            throw BusinessException.badRequest("Phí hư hỏng không được âm");
        }
        Borrowing borrowing = findForUpdate(borrowingId);
        if (borrowing.getStatus() == 1) {
            throw BusinessException.conflict("Sách đã được trả");
        }

        borrowing.setReturnedAt(new Date());
        borrowing.setStatus(1); // 1 = returned
        borrowing.setDamageStatus(damageStatus != null ? damageStatus : DamageStatus.NONE);
        borrowing.setDamageFine(damageFine != null ? damageFine : BigDecimal.ZERO);
        if (notes != null) {
            borrowing.setNotes(notes);
        }

        // Calculate fine if overdue
        boolean overdue = borrowing.getReturnedAt().after(borrowing.getDueDate());
        if (overdue) {
            long diffInMillis = borrowing.getReturnedAt().getTime() - borrowing.getDueDate().getTime();
            long diffInDays = diffInMillis / (24 * 60 * 60 * 1000);
            BigDecimal fine = new BigDecimal(diffInDays).multiply(new BigDecimal("10000")); // 10,000 VND per day
            borrowing.setFineAmount(fine);
        }
        // Nothing to pay counts as paid
        borrowing.setFinePaid(borrowing.getTotalFine().signum() == 0);

        // A lost book does not come back to the shelf
        if (borrowing.getDamageStatus() != DamageStatus.LOST) {
            bookRepository.putOneBackInStock(borrowing.getBookId().getId());
        }
        if (overdue) {
            readerRepository.incrementTotalOverdue(borrowing.getReaderId().getId());
        }
    }

    private Borrowing findForUpdate(int borrowingId) {
        return borrowingRepository.findByIdForUpdate(borrowingId)
                .orElseThrow(() -> BusinessException.notFound("Mượn trả không tồn tại"));
    }

    @Override
    public List<BorrowingDTO> getAllBorrowings() {
        List<Borrowing> borrowingList = borrowingRepository.findAll();
        return borrowingList.stream()
                .map(borrowingMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<BorrowingDTO> getBorrowingsByIdentityCard(String identityCard) {
        List<Borrowing> borrowingList = borrowingRepository.findByIdentityCard(identityCard);
        return borrowingList.stream()
                .map(borrowingMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<BorrowingDTO> getOverdueBorrowings() {
        Date today = new Date();
        List<Borrowing> overdue = borrowingRepository.findByDueDateBeforeAndStatus(today, 0);
        return overdue.stream()
                .map(borrowingMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public long countBorrowingsInWeek(int year, int week) {
        Date weekStart = getWeekStart(year, week);
        Date weekEnd = getWeekEnd(weekStart);
        return borrowingRepository.countByBorrowedAtBetween(weekStart, weekEnd);
    }

    @Override
    public long countBorrowingsInMonth(int year, int month) {
        Date monthStart = getMonthStart(year, month);
        Date monthEnd = getMonthEnd(monthStart);
        return borrowingRepository.countByBorrowedAtBetween(monthStart, monthEnd);
    }

    @Override
    public List<BorrowingDTO> getBorrowingsInWeek(int year, int week) {
        Date weekStart = getWeekStart(year, week);
        Date weekEnd = getWeekEnd(weekStart);
        return borrowingRepository.findByBorrowedAtBetween(weekStart, weekEnd)
                .stream()
                .map(borrowingMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<BorrowingDTO> getBorrowingsInMonth(int year, int month) {
        Date monthStart = getMonthStart(year, month);
        Date monthEnd = getMonthEnd(monthStart);
        return borrowingRepository.findByBorrowedAtBetween(monthStart, monthEnd)
                .stream()
                .map(borrowingMapper::toDTO)
                .collect(Collectors.toList());
    }

    /** Pays the whole remaining fine at once and records it as a COMPLETED payment. */
    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void payFine(int borrowingId, BigDecimal amount, String notes) {
        Borrowing borrowing = findForUpdate(borrowingId);
        if (borrowing.getStatus() != 1) {
            throw BusinessException.conflict("Sách chưa được trả nên chưa xác định được tiền phạt");
        }
        if (borrowing.getTotalFine().signum() == 0) {
            throw BusinessException.conflict("Lượt mượn này không có tiền phạt");
        }
        if (Boolean.TRUE.equals(borrowing.getFinePaid())) {
            throw BusinessException.conflict("Tiền phạt đã được thanh toán");
        }

        BigDecimal remaining = borrowing.getTotalFine()
                .subtract(finePaymentRepository.sumAmount(borrowingId, PaymentStatus.COMPLETED));
        if (amount.compareTo(remaining) != 0) {
            throw BusinessException.badRequest("Số tiền phải đúng bằng tiền phạt còn lại: " + remaining.toPlainString());
        }

        FinePaymentDTO payment = new FinePaymentDTO();
        payment.setBorrowingId(borrowingId);
        payment.setAmount(amount);
        payment.setStatus(PaymentStatus.COMPLETED);
        payment.setNotes(notes);
        finePaymentService.createPayment(payment);
    }

    private Date getWeekStart(int year, int week) {
        Calendar cal = Calendar.getInstance();
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        cal.clear();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.WEEK_OF_YEAR, week);
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        setStartOfDay(cal);
        return cal.getTime();
    }

    private Date getWeekEnd(Date weekStart) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(weekStart);
        cal.add(Calendar.DAY_OF_WEEK, 6);
        setEndOfDay(cal);
        return cal.getTime();
    }

    private Date getMonthStart(int year, int month) {
        Calendar cal = Calendar.getInstance();
        cal.clear();
        cal.set(Calendar.YEAR, year);
        cal.set(Calendar.MONTH, month - 1);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        setStartOfDay(cal);
        return cal.getTime();
    }

    private Date getMonthEnd(Date monthStart) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(monthStart);
        int lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
        cal.set(Calendar.DAY_OF_MONTH, lastDay);
        setEndOfDay(cal);
        return cal.getTime();
    }

    private void setStartOfDay(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
    }

    private void setEndOfDay(Calendar cal) {
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
    }
}
