package com.campus.lab.controller.api;

import com.campus.lab.common.ApiResult;
import com.campus.lab.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 文件上传接口。当前提供实验室封面图上传，保存后返回可预览的 URL。
 */
@RestController
@RequestMapping("/api/v1/admin/uploads")
@RequiredArgsConstructor
public class FileUploadApiController {

    private final FileStorageService fileStorageService;

    @PreAuthorize("hasAuthority('lab:manage')")
    @PostMapping(value = "/lab-image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResult<Map<String, String>> uploadLabImage(@RequestParam("file") MultipartFile file) {
        String url = fileStorageService.saveLabImage(file);
        return ApiResult.ok(Map.of("url", url));
    }
}
