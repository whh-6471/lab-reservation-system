package com.campus.lab.controller.api;

import com.campus.lab.common.ApiGuard;
import com.campus.lab.common.ApiResult;
import com.campus.lab.entity.User;
import com.campus.lab.form.UserForm;
import com.campus.lab.security.AuthenticatedUser;
import com.campus.lab.service.UserService;
import com.campus.lab.vo.AdminUserVO;
import com.campus.lab.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员用户管理接口。
 */
@RestController
@RequiredArgsConstructor
public class AdminUserApiController {

    private final UserService userService;

    @PreAuthorize("hasAuthority('user:manage')")
    @GetMapping("/api/v1/admin/users")
    public ApiResult<PageVO<AdminUserVO>> list(@RequestParam(required = false) String role,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Integer status,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        int pageNo = ApiGuard.safePage(page);
        int pageSize = ApiGuard.safeSize(size);
        Page<User> data = userService.page(role, keyword, status, pageNo, pageSize);
        return ApiResult.ok(PageVO.of(
                data.getContent().stream().map(AdminUserVO::from).toList(),
                data.getTotalElements(), pageNo, pageSize));
    }

    @PreAuthorize("hasAuthority('user:manage')")
    @PostMapping("/api/v1/admin/users")
    public ApiResult<Void> create(@Valid @RequestBody UserForm form) {
        form.setId(null);
        userService.create(form);
        return ApiResult.ok(null);
    }

    @PreAuthorize("hasAuthority('user:manage')")
    @PutMapping("/api/v1/admin/users/{id}")
    public ApiResult<Void> update(@PathVariable Long id,
                                  @AuthenticationPrincipal AuthenticatedUser currentUser,
                                  @Valid @RequestBody UserForm form) {
        userService.get(id);
        form.setId(id);
        userService.update(form, currentUser);
        return ApiResult.ok(null);
    }

    @PreAuthorize("hasAuthority('user:manage')")
    @PatchMapping("/api/v1/admin/users/{id}/status")
    public ApiResult<Void> toggleStatus(@PathVariable Long id,
                                        @AuthenticationPrincipal AuthenticatedUser currentUser) {
        userService.toggleStatus(id, currentUser);
        return ApiResult.ok(null);
    }

    @PreAuthorize("hasAuthority('user:manage')")
    @DeleteMapping("/api/v1/admin/users/{id}")
    public ApiResult<Void> delete(@PathVariable Long id,
                                  @AuthenticationPrincipal AuthenticatedUser currentUser) {
        userService.delete(id, currentUser.getId());
        return ApiResult.ok(null);
    }
}
