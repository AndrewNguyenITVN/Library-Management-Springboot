package com.library.LibraryManagement.service;

import com.library.LibraryManagement.exception.InvalidFileException;
import com.library.LibraryManagement.service.impl.FileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileServiceImplTests {

    @TempDir
    Path temp;

    Path root;
    FileServiceImpl fileService;

    @BeforeEach
    void setUp() {
        root = temp.resolve("uploads");
        fileService = new FileServiceImpl();
        ReflectionTestUtils.setField(fileService, "rootPath", root.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"cover.png", "COVER.JPG", "../escaped.png", "..\\escaped.png", "/abs/escaped.png"})
    void storesImageInsideRootUnderGeneratedName(String originalName) throws IOException {
        String stored = fileService.saveFile(upload(originalName));

        assertThat(stored).matches("[0-9a-f-]{36}\\.(png|jpg)");
        assertThat(allFiles()).containsExactly(root.resolve(stored));
        assertThat(fileService.loadFile(stored)).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"shell.jsp", "page.html", "image.svg", "cover.png.exe", "noextension", ""})
    void rejectsOtherFileTypes(String originalName) throws IOException {
        assertThatThrownBy(() -> fileService.saveFile(upload(originalName))).isInstanceOf(InvalidFileException.class);
        assertThat(allFiles()).isEmpty();
    }

    @Test
    void sameNameDoesNotOverwrite() throws IOException {
        fileService.saveFile(upload("cover.png"));
        fileService.saveFile(upload("cover.png"));
        assertThat(allFiles()).hasSize(2);
    }

    @Test
    void rejectsEmptyFile() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> fileService.saveFile(empty)).isInstanceOf(InvalidFileException.class);
    }

    @Test
    void doesNotLoadFilesOutsideRoot() throws IOException {
        Files.writeString(temp.resolve("secret.txt"), "secret");
        assertThat(fileService.loadFile("../secret.txt")).isNull();
    }

    private MockMultipartFile upload(String name) {
        return new MockMultipartFile("file", name, "image/png", new byte[]{1, 2, 3});
    }

    private List<Path> allFiles() throws IOException {
        try (Stream<Path> files = Files.walk(temp)) {
            return files.filter(Files::isRegularFile).toList();
        }
    }
}
