package com.library.LibraryManagement.service.impl;

import com.library.LibraryManagement.dto.ReaderDTO;
import com.library.LibraryManagement.entity.Reader;
import com.library.LibraryManagement.entity.Reader.CardType;
import com.library.LibraryManagement.entity.Reader.ReaderStatus;
import com.library.LibraryManagement.exception.BusinessException;
import com.library.LibraryManagement.mapper.ReaderMapper;
import com.library.LibraryManagement.repository.ReaderRepository;
import com.library.LibraryManagement.service.ReaderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReaderServiceImpl implements ReaderService {
    @Autowired
    private ReaderRepository readerRepository;

    @Autowired
    private ReaderMapper readerMapper;

    @Override
    public void insertReader(String fullName, String idCard, String phone, String email, String address,
                             String dateOfBirth, CardType cardType, String cardExpiryDate) {
        String normalizedEmail = blankToNull(email);
        if (readerRepository.existsByIdentityCard(idCard)) {
            throw BusinessException.conflict("Số căn cước đã tồn tại");
        }
        if (readerRepository.existsByPhone(phone)) {
            throw BusinessException.conflict("Số điện thoại đã tồn tại");
        }
        if (normalizedEmail != null && readerRepository.existsByEmail(normalizedEmail)) {
            throw BusinessException.conflict("Email đã tồn tại");
        }

        Reader reader = new Reader();
        reader.setNameReader(fullName);
        reader.setIdentityCard(idCard);
        reader.setPhone(phone);
        reader.setEmail(normalizedEmail);
        reader.setAddress(address);
        reader.setDateOfBirth(parseDate(dateOfBirth));
        reader.setCardType(cardType != null ? cardType : CardType.OTHER);
        reader.setCardExpiryDate(parseDate(cardExpiryDate));
        readerRepository.save(reader);
    }

    @Override
    public List<ReaderDTO> getAllReaders() {
        List<Reader> readerList = readerRepository.findAll();
        return readerList.stream()
                .map(readerMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<ReaderDTO> searchReaderByName(String name) {
        List<Reader> readers = readerRepository.findByNameReaderContainingIgnoreCase(name);
        return readers.stream()
                .map(readerMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public ReaderDTO searchReaderByIdentityCard(String identityCard) {
        Reader reader = readerRepository.findByIdentityCard(identityCard);
        return readerMapper.toDTO(reader);
    }

    @Override
    public void updateReader(int id, String nameReader, String phone, String email, String address,
                             String dateOfBirth, CardType cardType, String cardExpiryDate, ReaderStatus status) {
        Reader reader = readerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy độc giả với id = " + id));
        String normalizedEmail = blankToNull(email);
        if (phone != null && readerRepository.existsByPhoneAndIdNot(phone, id)) {
            throw BusinessException.conflict("Số điện thoại đã tồn tại");
        }
        if (normalizedEmail != null && readerRepository.existsByEmailAndIdNot(normalizedEmail, id)) {
            throw BusinessException.conflict("Email đã tồn tại");
        }

        if (nameReader != null) reader.setNameReader(nameReader);
        if (phone != null) reader.setPhone(phone);
        if (email != null) reader.setEmail(normalizedEmail);
        if (address != null) reader.setAddress(address);
        if (StringUtils.hasText(dateOfBirth)) reader.setDateOfBirth(parseDate(dateOfBirth));
        if (cardType != null) reader.setCardType(cardType);
        if (StringUtils.hasText(cardExpiryDate)) reader.setCardExpiryDate(parseDate(cardExpiryDate));
        if (status != null) reader.setStatus(status);
        readerRepository.save(reader);
    }

    private Date parseDate(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return new SimpleDateFormat("yyyy-MM-dd").parse(value);
        } catch (ParseException e) {
            throw BusinessException.badRequest("Ngày không hợp lệ: " + value);
        }
    }

    /** Email is optional but unique, so readers without one must not collide with each other. */
    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value : null;
    }

}
