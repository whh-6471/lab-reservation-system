package com.campus.lab.service;

import com.campus.lab.common.ApiException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * 图片持久化服务：限制图片类型与大小，使用 UUID 文件名保存到上传目录。
 * 上传目录来自 app.upload.dir（Docker 中为 /app/uploads）。
 */
@Slf4j
@Service
public class FileStorageService {

    private static final long MAX_IMAGE_BYTES = 2L * 1024 * 1024;
    private static final String IMAGE_SUB_DIR = "lab-images";

    private final Path uploadRoot;
    private final Path imageRoot;

    public FileStorageService(@Value("${app.upload.dir}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.imageRoot = uploadRoot.resolve(IMAGE_SUB_DIR).normalize();
    }

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(imageRoot);
    }

    /**
     * 保存实验室封面图，返回浏览器可访问的相对 URL。
     */
    public String saveLabImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(40001, "请选择要上传的图片");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new ApiException(40001, "图片大小不能超过 2MB");
        }

        String extension;
        try (InputStream inputStream = file.getInputStream()) {
            extension = detectImageExtension(inputStream.readNBytes(8));
        } catch (IOException e) {
            throw new ApiException(5000, "图片读取失败，请稍后重试");
        }
        if (extension == null) {
            throw new ApiException(40001, "仅支持 JPG 或 PNG 图片");
        }

        String filename = UUID.randomUUID() + "." + extension;
        Path target = imageRoot.resolve(filename).normalize();
        if (!target.startsWith(imageRoot)) {
            throw new ApiException(40001, "图片文件名不合法");
        }

        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("保存上传图片失败 target={}", target, e);
            throw new ApiException(5000, "图片保存失败，请稍后重试");
        }
        log.info("实验室封面上传成功 file={} bytes={}", filename, file.getSize());
        return "/uploads/" + IMAGE_SUB_DIR + "/" + filename;
    }

    private String detectImageExtension(byte[] header) {
        if (header.length >= 3
                && (header[0] & 0xFF) == 0xFF
                && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (header.length >= 8
                && (header[0] & 0xFF) == 0x89
                && header[1] == 0x50
                && header[2] == 0x4E
                && header[3] == 0x47
                && header[4] == 0x0D
                && header[5] == 0x0A
                && header[6] == 0x1A
                && header[7] == 0x0A) {
            return "png";
        }
        return null;
    }
}
