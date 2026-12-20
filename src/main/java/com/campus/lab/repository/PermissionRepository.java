package com.campus.lab.repository;

import com.campus.lab.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 权限点数据访问层
 */
public interface PermissionRepository extends JpaRepository<Permission, Long> {
}
