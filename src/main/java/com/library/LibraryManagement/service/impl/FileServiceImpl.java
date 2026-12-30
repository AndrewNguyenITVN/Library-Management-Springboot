package com.library.LibraryManagement.service.impl;

import com.library.LibraryManagement.exception.FileStorageException;
import com.library.LibraryManagement.exception.InvalidFileException;
import com.library.LibraryManagement.service.FileService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileServiceImpl implements FileService {
    private static final Logger logger = LoggerFactory.getLogger(FileServiceImpl.class);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    @Value("${FileUpload.rootPath}")
    private String rootPath;
    private Path root;

    private void init() throws IOException {
        root = Paths.get(rootPath);
        Files.createDirectories(root);
    }

    @Override
    public String saveFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("File ảnh không được để trống");
        }
        // The client controls the original name, so only its extension is used, and only if allowed
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT))) {
            throw new InvalidFileException("Chỉ chấp nhận file ảnh: jpg, jpeg, png, gif, webp");
        }

        String storedName = UUID.randomUUID() + "." + extension.toLowerCase(Locale.ROOT);
        try (InputStream in = file.getInputStream()) {
            init();
            Files.copy(in, root.resolve(storedName));
            return storedName;
        } catch (IOException e) {
            throw new FileStorageException("Không lưu được file ảnh", e);
        }
    }

    @Override
    public Resource loadFile(String filename) {
        try{
            init();
            Path base = root.toAbsolutePath().normalize();
            Path file = base.resolve(filename).normalize();
            if (!file.startsWith(base)) {
                return null;
            }
            Resource resource = new UrlResource(file.toUri());
            if(resource.exists() || resource.isReadable()){
                return resource;
            }

        }catch (Exception e){
            logger.error("Could not load file {}", filename, e);
        }
        return null;
    }
}

