package com.campus.lab.repository;

import com.campus.lab.entity.Lab;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 实验室数据访问层
 */
public interface LabRepository extends JpaRepository<Lab, Long>, JpaSpecificationExecutor<Lab> {

    Optional<Lab> findByCode(String code);

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    List<Lab> findByStatusOrderByIdAsc(String status);

    List<Lab> findAllByOrderByIdAsc();

    /** 悲观写锁：提交预约时锁住实验室行，串行化同实验室的时段冲突检测 */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Lab l where l.id = :id")
    Optional<Lab> findByIdForUpdate(@Param("id") Long id);
}
