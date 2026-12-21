package com.campus.lab.service;

import com.campus.lab.common.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 实验室封面上传服务测试：文件类型、空文件和正常保存。
 */
class FileStorageServiceTest {

    private static final String PNG_1X1 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAusB9Y9ZQmcAAAAASUVORK5CYII=";

    @TempDir
    Path tempDir;

    private FileStorageService service;

    @BeforeEach
    void setUp() throws Exception {
        service = new FileStorageService(tempDir.toString());
        service.init();
    }

    @Test
    void validPngIsSavedAndReturnsPublicUrl() throws Exception {
        byte[] png = Base64.getDecoder().decode(PNG_1X1);
        MockMultipartFile file = new MockMultipartFile("file", "lab.png", "image/png", png);

        String url = service.saveLabImage(file);

        assertTrue(url.startsWith("/uploads/lab-images/"));
        assertTrue(url.endsWith(".png"));
        String filename = url.substring(url.lastIndexOf('/') + 1);
        assertTrue(Files.exists(tempDir.resolve("lab-images").resolve(filename)));
    }

    @Test
    void nonImageContentIsRejected() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "fake.png", "image/png", "not-an-image".getBytes());

        ApiException exception = assertThrows(ApiException.class, () -> service.saveLabImage(file));

        assertEquals(40001, exception.getCode());
        assertTrue(exception.getMessage().contains("JPG 或 PNG"));
        assertFalse(Files.exists(tempDir.resolve("lab-images").resolve("fake.png")));
    }

    @Test
    void emptyFileIsRejected() {
        MockMultipartFile file = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);

        ApiException exception = assertThrows(ApiException.class, () -> service.saveLabImage(file));

        assertEquals(40001, exception.getCode());
    }
}
