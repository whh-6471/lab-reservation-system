package com.campus.lab.repository;

import com.campus.lab.entity.RolePermission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 角色权限数据访问层
 */
public interface RolePermissionRepository extends JpaRepository<RolePermission, Long> {

    boolean existsByRoleAndPermissionId(String role, Long permissionId);

    @Query("""
            select p.code
            from RolePermission rp, Permission p
            where p.id = rp.permissionId and rp.role = :role
            order by p.code
            """)
    List<String> findPermissionCodesByRole(@Param("role") String role);
}
