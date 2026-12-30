package com.library.LibraryManagement.controller;

import com.library.LibraryManagement.dto.ReaderDTO;
import com.library.LibraryManagement.entity.Reader.CardType;
import com.library.LibraryManagement.entity.Reader.ReaderStatus;
import com.library.LibraryManagement.payload.ResponseData;
import com.library.LibraryManagement.service.ReaderService;
import com.library.LibraryManagement.utils.PageRequests;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.text.SimpleDateFormat;
import java.util.List;

@RestController
@CrossOrigin
@RequestMapping("/api/readers")
@Validated
public class ReaderController {
    @Autowired
    ReaderService readerService;

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @PostMapping
    public ResponseEntity<?> insertReader(@Valid @RequestBody ReaderDTO readerDTO) {
        ResponseData responseData = new ResponseData();
        // Convert Date objects to Strings for service compatibility if needed, or update service to accept DTO/Date
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        String dob = readerDTO.getDateOfBirth() != null ? sdf.format(readerDTO.getDateOfBirth()) : null;
        String expiry = readerDTO.getCardExpiryDate() != null ? sdf.format(readerDTO.getCardExpiryDate()) : null;
        
        readerService.insertReader(readerDTO.getNameReader(), readerDTO.getIdentityCard(), 
                readerDTO.getPhone(), readerDTO.getEmail(), readerDTO.getAddress(),
                dob, readerDTO.getCardType(), expiry);
        responseData.setSuccess(true);
        responseData.setData(true);
        responseData.setDesc("Thêm độc giả thành công");
        return new ResponseEntity<>(responseData, HttpStatus.CREATED);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping
    public ResponseEntity<?> getAllReaders(@RequestParam(defaultValue = PageRequests.DEFAULT_PAGE) int page,
                                           @RequestParam(defaultValue = PageRequests.DEFAULT_SIZE) int size) {
        ResponseData responseData = new ResponseData();
        responseData.setSuccess(true);
        responseData.setDesc("Lấy danh sách người đọc thành công");
        responseData.setPage(readerService.getAllReaders(PageRequests.of(page, size)));
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping("/search")
    public ResponseEntity<?> searchReader(@RequestParam String nameReader,
                                          @RequestParam(defaultValue = PageRequests.DEFAULT_PAGE) int page,
                                          @RequestParam(defaultValue = PageRequests.DEFAULT_SIZE) int size) {
        ResponseData responseData = new ResponseData();
        responseData.setSuccess(true);
        responseData.setDesc("Lấy danh sách người đọc thành công");
        responseData.setPage(readerService.searchReaderByName(nameReader, PageRequests.of(page, size)));
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @GetMapping("/search-by-identity-card")
    public ResponseEntity<?> searchByIdentityCard(@RequestParam String identityCard) {
        ResponseData responseData = new ResponseData();
        responseData.setData(readerService.searchReaderByIdentityCard(identityCard));
        responseData.setSuccess(true);
        responseData.setDesc("Tìm danh sách người đọc thành công");
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    @PutMapping("/{id}")
    public ResponseEntity<?> updateReader(@PathVariable int id,
                                        @Valid @RequestBody ReaderDTO readerDTO) {
        ResponseData responseData = new ResponseData();
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        String dob = readerDTO.getDateOfBirth() != null ? sdf.format(readerDTO.getDateOfBirth()) : null;
        String expiry = readerDTO.getCardExpiryDate() != null ? sdf.format(readerDTO.getCardExpiryDate()) : null;

        readerService.updateReader(id, readerDTO.getNameReader(), readerDTO.getPhone(), 
                readerDTO.getEmail(), readerDTO.getAddress(),
                dob, readerDTO.getCardType(), expiry, readerDTO.getStatus());
        responseData.setSuccess(true);
        responseData.setData(true);
        responseData.setDesc("Cập nhật độc giả thành công");
        return new ResponseEntity<>(responseData, HttpStatus.OK);
    }

}
