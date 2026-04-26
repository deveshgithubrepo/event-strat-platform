package com.events.platform.ops.repository;

import com.events.platform.ops.entity.StaffTask;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StaffTaskRepository extends JpaRepository<StaffTask, Long> {

    @EntityGraph(attributePaths = {"assignee", "createdBy"})
    Page<StaffTask> findByOrganizationId(Long organizationId, Pageable pageable);

    @EntityGraph(attributePaths = {"assignee", "createdBy"})
    Page<StaffTask> findByOrganizationIdAndStatus(Long organizationId, StaffTask.Status status, Pageable pageable);

    @EntityGraph(attributePaths = {"assignee", "createdBy"})
    List<StaffTask> findByAssigneeIdOrderByDueAtAsc(Long assigneeId);

    long countByOrganizationIdAndStatus(Long organizationId, StaffTask.Status status);
}
