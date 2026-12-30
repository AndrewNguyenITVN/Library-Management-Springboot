package com.library.LibraryManagement.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {
    /**
     * Stores an image under a generated name.
     *
     * @return the stored file name
     * @throws com.library.LibraryManagement.exception.InvalidFileException if the file is empty or not an allowed image type
     * @throws com.library.LibraryManagement.exception.FileStorageException if the file could not be saved
     */
    String saveFile(MultipartFile file);
    Resource loadFile(String filename);
}
