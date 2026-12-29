package com.library.LibraryManagement.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {
    /**
     * Stores an image under a generated name.
     *
     * @return the stored file name, or null if the file was rejected or could not be saved
     */
    String saveFile(MultipartFile file);
    Resource loadFile(String filename);
}
