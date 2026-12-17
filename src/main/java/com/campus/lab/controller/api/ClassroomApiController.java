package com.campus.lab.controller.api;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.ApiGuard;
import com.campus.lab.common.ApiResult;
import com.campus.lab.entity.Classroom;
import com.campus.lab.form.ClassroomForm;
import com.campus.lab.interceptor.TokenInterceptor;
import com.campus.lab.service.ClassroomService;
import com.campus.lab.util.JwtUtil;
import com.campus.lab.vo.ClassroomFiltersVO;
import com.campus.lab.vo.ClassroomVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 教室：登录用户查询、管理员维护
 */
@RestController
@RequiredArgsConstructor
public class ClassroomApiController {

    private final ClassroomService classroomService;

    /** 教室列表，整栋约 100 间，不分页 */
    @GetMapping("/api/v1/classrooms")
    public ApiResult<List<ClassroomVO>> list(@RequestParam(required = false) Integer floorNo,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(required = false) String keyword) {
        return ApiResult.ok(classroomService.list(floorNo, status, keyword).stream()
                .map(ClassroomVO::from).toList());
    }

    /** 筛选元数据：楼层、媒体类型、各状态计数 */
    @GetMapping("/api/v1/classrooms/filters")
    public ApiResult<ClassroomFiltersVO> filters() {
        return ApiResult.ok(ClassroomFiltersVO.of(classroomService.floors(), classroomService.mediaTypes(),
                classroomService.stats()));
    }

    /** 新增教室：教室编号重复 40901 */
    @PostMapping("/api/v1/admin/classrooms")
    public ApiResult<ClassroomVO> create(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @Valid @RequestBody ClassroomForm form) {
        ApiGuard.requireAdmin(payload);
        form.setId(null);
        return ApiResult.ok(ClassroomVO.from(classroomService.save(form)));
    }

    /** 编辑教室 */
    @PutMapping("/api/v1/admin/classrooms/{id}")
    public ApiResult<ClassroomVO> update(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id,
            @Valid @RequestBody ClassroomForm form) {
        ApiGuard.requireAdmin(payload);
        requireClassroom(id);
        form.setId(id);
        return ApiResult.ok(ClassroomVO.from(classroomService.save(form)));
    }

    /** 变更教室状态：FREE / IN_USE / MAINTENANCE */
    @PatchMapping("/api/v1/admin/classrooms/{id}/status")
    public ApiResult<Void> changeStatus(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        ApiGuard.requireAdmin(payload);
        requireClassroom(id);
        classroomService.changeStatus(id, body == null ? null : body.get("status"));
        return ApiResult.ok(null);
    }

    /** 删除教室 */
    @DeleteMapping("/api/v1/admin/classrooms/{id}")
    public ApiResult<Void> delete(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id) {
        ApiGuard.requireAdmin(payload);
        requireClassroom(id);
        classroomService.delete(id);
        return ApiResult.ok(null);
    }

    private Classroom requireClassroom(Long id) {
        return classroomService.find(id).orElseThrow(() -> new ApiException(40401, "教室不存在"));
    }
}
