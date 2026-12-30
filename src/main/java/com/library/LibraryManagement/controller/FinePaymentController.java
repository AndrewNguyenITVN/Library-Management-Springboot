package com.library.LibraryManagement.controller;

import com.library.LibraryManagement.dto.FinePaymentDTO;
import com.library.LibraryManagement.entity.FinePayment;
import com.library.LibraryManagement.payload.ResponseData;
import com.library.LibraryManagement.service.FinePaymentService;
import com.library.LibraryManagement.utils.PageRequests;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin
@RequestMapping("/api/fine-payments")
public class FinePaymentController {
    @Autowired
    private FinePaymentService finePaymentService;

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping
    public ResponseEntity<?> getAllPayments(@RequestParam(defaultValue = PageRequests.DEFAULT_PAGE) int page,
                                            @RequestParam(defaultValue = PageRequests.DEFAULT_SIZE) int size) {
        ResponseData responseData = new ResponseData();
        responseData.setSuccess(true);
        responseData.setDesc("Lấy danh sách thanh toán thành công");
        responseData.setPage(finePaymentService.getAllPayments(PageRequests.of(page, size)));
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping("/{id}")
    public ResponseEntity<?> getPaymentById(@PathVariable Integer id) {
        ResponseData responseData = new ResponseData();
        FinePaymentDTO payment = finePaymentService.getPaymentById(id);
        if (payment != null) {
            responseData.setSuccess(true);
            responseData.setDesc("Lấy thông tin thanh toán thành công");
            responseData.setData(payment);
            return new ResponseEntity<>(responseData, HttpStatus.OK);
        }
        responseData.setSuccess(false);
        responseData.setDesc("Không tìm thấy thanh toán với id = " + id);
        return new ResponseEntity<>(responseData, HttpStatus.NOT_FOUND);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping("/borrowing/{borrowingId}")
    public ResponseEntity<?> getPaymentsByBorrowingId(@PathVariable Integer borrowingId) {
        ResponseData responseData = new ResponseData();
        List<FinePaymentDTO> payments = finePaymentService.getPaymentsByBorrowingId(borrowingId);
        responseData.setSuccess(true);
        responseData.setDesc("Lấy danh sách thanh toán theo lượt mượn thành công");
        responseData.setData(payments);
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping("/status/{status}")
    public ResponseEntity<?> getPaymentsByStatus(@PathVariable FinePayment.PaymentStatus status,
                                                 @RequestParam(defaultValue = PageRequests.DEFAULT_PAGE) int page,
                                                 @RequestParam(defaultValue = PageRequests.DEFAULT_SIZE) int size) {
        ResponseData responseData = new ResponseData();
        responseData.setSuccess(true);
        responseData.setDesc("Lấy danh sách thanh toán theo trạng thái thành công");
        responseData.setPage(finePaymentService.getPaymentsByStatus(status, PageRequests.of(page, size)));
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @PostMapping
    public ResponseEntity<?> createPayment(@RequestBody FinePaymentDTO paymentDTO) {
        ResponseData responseData = new ResponseData();
        finePaymentService.createPayment(paymentDTO);
        responseData.setSuccess(true);
        responseData.setDesc("Tạo thanh toán thành công");
        return new ResponseEntity<>(responseData, HttpStatus.CREATED);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updatePayment(@PathVariable Integer id, @RequestBody FinePaymentDTO paymentDTO) {
        ResponseData responseData = new ResponseData();
        finePaymentService.updatePayment(id, paymentDTO);
        responseData.setSuccess(true);
        responseData.setDesc("Cập nhật thanh toán thành công");
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updatePaymentStatus(
            @PathVariable Integer id,
            @RequestParam FinePayment.PaymentStatus status) {
        ResponseData responseData = new ResponseData();
        finePaymentService.updatePaymentStatus(id, status);
        responseData.setSuccess(true);
        responseData.setDesc("Cập nhật trạng thái thanh toán thành công");
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePayment(@PathVariable Integer id) {
        ResponseData responseData = new ResponseData();
        finePaymentService.deletePayment(id);
        responseData.setSuccess(true);
        responseData.setDesc("Xóa thanh toán thành công");
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }
}
