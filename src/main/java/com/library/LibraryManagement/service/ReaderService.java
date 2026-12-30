package com.library.LibraryManagement.service;

import com.library.LibraryManagement.dto.ReaderDTO;
import com.library.LibraryManagement.entity.Reader;

import java.util.List;

public interface ReaderService {
    void insertReader(String fullName, String idCard, String phone, String email, String address,
                         String dateOfBirth, Reader.CardType cardType, String cardExpiryDate);
    void updateReader(int id, String nameReader, String phone, String email, String address,
                         String dateOfBirth, Reader.CardType cardType, String cardExpiryDate, Reader.ReaderStatus status);
    List<ReaderDTO> getAllReaders();
    List<ReaderDTO> searchReaderByName(String name);
    ReaderDTO searchReaderByIdentityCard(String identityCard);
}
