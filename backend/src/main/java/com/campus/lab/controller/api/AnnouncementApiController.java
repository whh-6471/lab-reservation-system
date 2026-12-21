package com.campus.lab.controller.api;

import com.campus.lab.common.ApiGuard;
import com.campus.lab.common.ApiResult;
import com.campus.lab.entity.Announcement;
import com.campus.lab.form.AnnouncementForm;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.service.AnnouncementService;
import com.campus.lab.vo.AnnouncementVO;
import com.campus.lab.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 公告接口：登录用户查看，管理员维护。
 */
@RestController
@RequiredArgsConstructor
public class AnnouncementApiController {

    private final AnnouncementService announcementService;

    /** 公告分页，管理员和普通用户共用 */
    @PreAuthorize("hasAuthority('announcement:read')")
    @GetMapping("/api/v1/announcements")
    public ApiResult<PageVO<AnnouncementVO>> list(@RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "10") int size) {
        int pageNo = ApiGuard.safePage(page);
        int pageSize = ApiGuard.safeSize(size);
        Page<Announcement> data = announcementService.page(pageNo, pageSize);
        return ApiResult.ok(PageVO.of(
                data.getContent().stream().map(AnnouncementVO::from).toList(),
                data.getTotalElements(), pageNo, pageSize));
    }

    /** 首页最新公告 */
    @PreAuthorize("hasAuthority('announcement:read')")
    @GetMapping("/api/v1/announcements/latest")
    public ApiResult<List<AnnouncementVO>> latest() {
        return ApiResult.ok(announcementService.latest().stream().map(AnnouncementVO::from).toList());
    }

    @PreAuthorize("hasAuthority('announcement:manage')")
    @PostMapping("/api/v1/admin/announcements")
    public ApiResult<AnnouncementVO> create(@AuthenticationPrincipal AuthenticatedUser currentUser,
                                            @Valid @RequestBody AnnouncementForm form) {
        form.setId(null);
        announcementService.save(form, currentUser.getRealName());
        return ApiResult.ok(null);
    }

    @PreAuthorize("hasAuthority('announcement:manage')")
    @PutMapping("/api/v1/admin/announcements/{id}")
    public ApiResult<AnnouncementVO> update(@PathVariable Long id,
                                            @AuthenticationPrincipal AuthenticatedUser currentUser,
                                            @Valid @RequestBody AnnouncementForm form) {
        announcementService.get(id);
        form.setId(id);
        announcementService.save(form, currentUser.getRealName());
        return ApiResult.ok(null);
    }

    @PreAuthorize("hasAuthority('announcement:manage')")
    @DeleteMapping("/api/v1/admin/announcements/{id}")
    public ApiResult<Void> delete(@PathVariable Long id) {
        announcementService.delete(id);
        return ApiResult.ok(null);
    }
}
