package com.library.LibraryManagement.service;

import com.library.LibraryManagement.dto.ReaderDTO;
import com.library.LibraryManagement.entity.Reader;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReaderService {
    boolean insertReader(String fullName, String idCard, String phone, String email, String address,
                         String dateOfBirth, Reader.CardType cardType, String cardExpiryDate);
    boolean updateReader(int id, String nameReader, String phone, String email, String address,
                         String dateOfBirth, Reader.CardType cardType, String cardExpiryDate, Reader.ReaderStatus status);
    Page<ReaderDTO> getAllReaders(Pageable pageable);
    Page<ReaderDTO> searchReaderByName(String name, Pageable pageable);
    ReaderDTO searchReaderByIdentityCard(String identityCard);
}
