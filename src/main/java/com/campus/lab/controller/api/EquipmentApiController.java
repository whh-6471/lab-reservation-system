package com.campus.lab.controller.api;

import com.campus.lab.common.ApiException;
import com.campus.lab.common.ApiGuard;
import com.campus.lab.common.ApiResult;
import com.campus.lab.entity.Equipment;
import com.campus.lab.form.EquipmentForm;
import com.campus.lab.interceptor.TokenInterceptor;
import com.campus.lab.service.EquipmentService;
import com.campus.lab.util.JwtUtil;
import com.campus.lab.vo.EquipmentVO;
import com.campus.lab.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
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
 * 设备台账：登录用户查询、管理员维护
 */
@RestController
@RequiredArgsConstructor
public class EquipmentApiController {

    private final EquipmentService equipmentService;

    /** 设备分页列表，学生只读 */
    @GetMapping("/api/v1/equipments")
    public ApiResult<PageVO<EquipmentVO>> list(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Long labId,
                                               @RequestParam(required = false) String category,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size) {
        int pageNo = ApiGuard.safePage(page);
        int pageSize = ApiGuard.safeSize(size);
        Page<Equipment> data = equipmentService.page(keyword, labId, category, status, pageNo, pageSize);
        return ApiResult.ok(PageVO.of(data.getContent().stream().map(EquipmentVO::from).toList(),
                data.getTotalElements(), pageNo, pageSize));
    }

    /** 设备分类，筛选用 */
    @GetMapping("/api/v1/equipments/categories")
    public ApiResult<List<String>> categories() {
        return ApiResult.ok(equipmentService.categories());
    }

    /** 新增设备：编号重复 40901，所属实验室不存在 40401 */
    @PostMapping("/api/v1/admin/equipments")
    public ApiResult<EquipmentVO> create(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @Valid @RequestBody EquipmentForm form) {
        ApiGuard.requireAdmin(payload);
        form.setId(null);
        return ApiResult.ok(EquipmentVO.from(equipmentService.save(form)));
    }

    /** 编辑设备 */
    @PutMapping("/api/v1/admin/equipments/{id}")
    public ApiResult<EquipmentVO> update(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id,
            @Valid @RequestBody EquipmentForm form) {
        ApiGuard.requireAdmin(payload);
        requireEquipment(id);
        form.setId(id);
        return ApiResult.ok(EquipmentVO.from(equipmentService.save(form)));
    }

    /** 删除设备 */
    @DeleteMapping("/api/v1/admin/equipments/{id}")
    public ApiResult<Void> delete(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id) {
        ApiGuard.requireAdmin(payload);
        requireEquipment(id);
        equipmentService.delete(id);
        return ApiResult.ok(null);
    }

    /** 变更设备状态：维修登记、报废登记、恢复正常共用 */
    @PatchMapping("/api/v1/admin/equipments/{id}/status")
    public ApiResult<Void> changeStatus(
            @RequestAttribute(TokenInterceptor.ATTR_LOGIN_USER) JwtUtil.TokenPayload payload,
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        ApiGuard.requireAdmin(payload);
        requireEquipment(id);
        equipmentService.changeStatus(id, body == null ? null : body.get("status"));
        return ApiResult.ok(null);
    }

    private Equipment requireEquipment(Long id) {
        return equipmentService.find(id).orElseThrow(() -> new ApiException(40401, "设备不存在"));
    }
}
