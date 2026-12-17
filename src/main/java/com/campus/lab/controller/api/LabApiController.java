package com.campus.lab.controller.api;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.ApiGuard;
import com.campus.lab.common.ApiResult;
import com.campus.lab.entity.Lab;
import com.campus.lab.form.LabForm;
import com.campus.lab.interceptor.TokenInterceptor;
import com.campus.lab.service.EquipmentService;
import com.campus.lab.service.LabService;
import com.campus.lab.util.JwtUtil;
import com.campus.lab.vo.EquipmentVO;
import com.campus.lab.vo.LabScheduleVO;
import com.campus.lab.vo.LabVO;
import com.campus.lab.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 实验室台账：登录用户查询、管理员维护
 */
@RestController
@RequiredArgsConstructor
public class LabApiController {

    private final LabService labService;
    private final EquipmentService equipmentService;

    /** 实验室分页列表，学生首页可用 status=AVAILABLE 取预约下拉 */
    @GetMapping("/api/v1/labs")
    public ApiResult<PageVO<LabVO>> list(@RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) String status,
                                         @RequestParam(defaultValue = "0") int page,
                                         @RequestParam(defaultValue = "10") int size) {
        int pageNo = ApiGuard.safePage(page);
        int pageSize = ApiGuard.safeSize(size);
        Page<Lab> data = labService.page(keyword, status, pageNo, pageSize);
        return ApiResult.ok(PageVO.of(data.getContent().stream().map(LabVO::from).toList(),
                data.getTotalElements(), pageNo, pageSize));
    }

    /** 实验室详情，不存在返回 40401 */
    @GetMapping("/api/v1/labs/{id}")
    public ApiResult<LabVO> detail(@PathVariable Long id) {
        return ApiResult.ok(LabVO.from(requireLab(id)));
    }

    /** 某日时段，date 缺省为今天 */
    @GetMapping("/api/v1/labs/{id}/schedule")
    public ApiResult<LabScheduleVO> schedule(@PathVariable Long id,
                                             @RequestParam(required = false) String date) {
        requireLab(id);
        return ApiResult.ok(LabScheduleVO.from(labService.schedule(id, ApiGuard.parseDate(date))));
    }

    /** 实验室设备清单，详情页展示用，不分页 */
    @GetMapping("/api/v1/labs/{id}/equipments")
    public ApiResult<List<EquipmentVO>> equipments(@PathVariable Long id) {
        requireLab(id);
        return ApiResult.ok(equipmentService.listForLab(id).stream().map(EquipmentVO::from).toList());
    }

    /** 新增实验室：编号重复 40901，开放时间不合法 40001 */
    @PostMapping("/api/v1/admin/labs")
    public ApiResult<LabVO> create(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @Valid @RequestBody LabForm form) {
        ApiGuard.requireAdmin(payload);
        form.setId(null);
        return ApiResult.ok(LabVO.from(labService.save(form)));
    }

    /** 编辑实验室 */
    @PutMapping("/api/v1/admin/labs/{id}")
    public ApiResult<LabVO> update(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id,
            @Valid @RequestBody LabForm form) {
        ApiGuard.requireAdmin(payload);
        requireLab(id);
        form.setId(id);
        return ApiResult.ok(LabVO.from(labService.save(form)));
    }

    /** 删除实验室：存在预约或设备时 40901 */
    @DeleteMapping("/api/v1/admin/labs/{id}")
    public ApiResult<Void> delete(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id) {
        ApiGuard.requireAdmin(payload);
        requireLab(id);
        labService.delete(id);
        return ApiResult.ok(null);
    }

    private Lab requireLab(Long id) {
        return labService.find(id).orElseThrow(() -> new ApiException(40401, "实验室不存在"));
    }
}
