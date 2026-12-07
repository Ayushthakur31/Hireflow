package com.hireflow.repository;

import com.hireflow.entity.AdminAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AdminAuditLogRepository extends JpaRepository<AdminAuditLog, Long> {

    List<AdminAuditLog> findTop15ByOrderByCreatedAtDescIdDesc();

    Page<AdminAuditLog> findAllByOrderByCreatedAtDescIdDesc(Pageable pageable);
}
