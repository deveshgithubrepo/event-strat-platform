package com.events.platform.ops.repository;

import com.events.platform.ops.entity.AccessLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AccessLogRepository extends JpaRepository<AccessLog, Long> {

    @EntityGraph(attributePaths = {"scannedBy"})
    Page<AccessLog> findByOrganizationId(Long organizationId, Pageable pageable);

    @EntityGraph(attributePaths = {"scannedBy"})
    Page<AccessLog> findByQrToken(String qrToken, Pageable pageable);
}
