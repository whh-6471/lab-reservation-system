package com.campus.lab.config;

import com.campus.lab.common.Role;
import com.campus.lab.entity.Permission;
import com.campus.lab.entity.RolePermission;
import com.campus.lab.repository.PermissionRepository;
import com.campus.lab.repository.RolePermissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 权限字典与角色权限映射初始化。
 * 每次启动都执行，按唯一键补缺或更新，不重复插入。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;

    private record PermissionSeed(String code, String module, String action, String description) {
    }

    /** 与 docs/04-权限.md 第 1 节保持一致 */
    private static final List<PermissionSeed> PERMISSIONS = List.of(
            new PermissionSeed("account:read", "account", "read",
                    "查看当前登录用户本人的账号信息。"),
            new PermissionSeed("account:update", "account", "update",
                    "修改当前登录用户本人的姓名、学号/工号、院系、手机、邮箱。"),
            new PermissionSeed("account:change-password", "account", "change-password",
                    "修改当前登录用户本人的密码。"),
            new PermissionSeed("auth:logout", "auth", "logout",
                    "注销当前登录凭证。"),
            new PermissionSeed("user:manage", "user", "manage",
                    "管理员分页查询、新增、编辑、启用/禁用和删除用户账号。"),
            new PermissionSeed("lab:read", "lab", "read",
                    "查看实验室列表、详情、每日时段及实验室设备清单。"),
            new PermissionSeed("lab:manage", "lab", "manage",
                    "新增、编辑和删除实验室。"),
            new PermissionSeed("reservation:options-read", "reservation", "options-read",
                    "查看预约提交页所需的实验室、预约规则与可选日期范围。"),
            new PermissionSeed("reservation:create", "reservation", "create",
                    "以学生身份提交一条归属于自己的预约。"),
            new PermissionSeed("reservation:read-own", "reservation", "read-own",
                    "查看当前登录用户本人的预约列表。"),
            new PermissionSeed("reservation:read", "reservation", "read",
                    "查看预约详情与审核流水；学生只能查看本人的记录。"),
            new PermissionSeed("reservation:cancel-own", "reservation", "cancel-own",
                    "取消当前登录用户本人尚未开始的预约。"),
            new PermissionSeed("reservation:read-all", "reservation", "read-all",
                    "查看全站预约列表；教师端的待审核列表包含全站待审核记录，“已审核”只包含本人审核过的记录。"),
            new PermissionSeed("reservation:review", "reservation", "review",
                    "对待审核预约执行通过或驳回。"),
            new PermissionSeed("reservation:force-cancel", "reservation", "force-cancel",
                    "管理员强制取消单条预约或批量取消预约。"),
            new PermissionSeed("equipment:read", "equipment", "read",
                    "查看设备分页列表和设备分类。"),
            new PermissionSeed("equipment:manage", "equipment", "manage",
                    "新增、编辑、删除设备，或变更设备状态。"),
            new PermissionSeed("classroom:read", "classroom", "read",
                    "查看教室列表及筛选元数据。"),
            new PermissionSeed("classroom:manage", "classroom", "manage",
                    "新增、编辑、删除教室，或变更教室状态。"),
            new PermissionSeed("announcement:read", "announcement", "read",
                    "查看公告分页和最新公告。"),
            new PermissionSeed("announcement:manage", "announcement", "manage",
                    "发布、编辑和删除公告。"),
            new PermissionSeed("config:read", "config", "read",
                    "查看预约规则。"),
            new PermissionSeed("config:manage", "config", "manage",
                    "修改预约规则。"),
            new PermissionSeed("dashboard:view", "dashboard", "view",
                    "查看管理端数据看板总览。")
    );

    /** 与 docs/04-权限.md 第 2 节保持一致 */
    private static final Map<String, List<String>> ROLE_PERMISSIONS = createRolePermissions();

    private static Map<String, List<String>> createRolePermissions() {
        Map<String, List<String>> mappings = new LinkedHashMap<>();
        mappings.put(Role.STUDENT, List.of(
                "account:read",
                "account:update",
                "account:change-password",
                "auth:logout",
                "lab:read",
                "reservation:options-read",
                "reservation:create",
                "reservation:read-own",
                "reservation:read",
                "reservation:cancel-own",
                "equipment:read",
                "classroom:read",
                "announcement:read",
                "config:read"
        ));
        mappings.put(Role.TEACHER, List.of(
                "account:read",
                "account:update",
                "account:change-password",
                "auth:logout",
                "lab:read",
                "reservation:options-read",
                "reservation:read-own",
                "reservation:read",
                "reservation:read-all",
                "reservation:review",
                "equipment:read",
                "classroom:read",
                "announcement:read",
                "config:read"
        ));
        mappings.put(Role.ADMIN, List.of(
                "account:read",
                "account:update",
                "account:change-password",
                "auth:logout",
                "user:manage",
                "lab:read",
                "lab:manage",
                "reservation:options-read",
                "reservation:read-own",
                "reservation:read",
                "reservation:read-all",
                "reservation:review",
                "reservation:force-cancel",
                "equipment:read",
                "equipment:manage",
                "classroom:read",
                "classroom:manage",
                "announcement:read",
                "announcement:manage",
                "config:read",
                "config:manage",
                "dashboard:view"
        ));
        return Map.copyOf(mappings);
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Map<String, Permission> existingByCode = permissionRepository.findAll().stream()
                .collect(Collectors.toMap(Permission::getCode, Function.identity()));

        int insertedPermissions = 0;
        int updatedPermissions = 0;
        for (PermissionSeed seed : PERMISSIONS) {
            Permission permission = existingByCode.get(seed.code());
            if (permission == null) {
                permission = new Permission();
                permission.setCode(seed.code());
                applySeed(permission, seed);
                permissionRepository.save(permission);
                existingByCode.put(seed.code(), permission);
                insertedPermissions++;
            } else if (!matches(permission, seed)) {
                applySeed(permission, seed);
                permissionRepository.save(permission);
                updatedPermissions++;
            }
        }

        int insertedMappings = 0;
        for (Map.Entry<String, List<String>> entry : ROLE_PERMISSIONS.entrySet()) {
            String role = entry.getKey();
            for (String code : entry.getValue()) {
                Permission permission = existingByCode.get(code);
                if (permission == null) {
                    throw new IllegalStateException("权限点未初始化：" + code);
                }
                if (!rolePermissionRepository.existsByRoleAndPermissionId(role, permission.getId())) {
                    RolePermission rolePermission = new RolePermission();
                    rolePermission.setRole(role);
                    rolePermission.setPermissionId(permission.getId());
                    rolePermissionRepository.save(rolePermission);
                    insertedMappings++;
                }
            }
        }

        log.info("权限初始化完成：权限点 {} 个（新增 {}、更新 {}），角色映射 {} 条（新增 {}）",
                PERMISSIONS.size(), insertedPermissions, updatedPermissions,
                ROLE_PERMISSIONS.values().stream().mapToInt(List::size).sum(), insertedMappings);
    }

    private static void applySeed(Permission permission, PermissionSeed seed) {
        permission.setModule(seed.module());
        permission.setAction(seed.action());
        permission.setDescription(seed.description());
    }

    private static boolean matches(Permission permission, PermissionSeed seed) {
        return seed.module().equals(permission.getModule())
                && seed.action().equals(permission.getAction())
                && seed.description().equals(permission.getDescription());
    }
}
