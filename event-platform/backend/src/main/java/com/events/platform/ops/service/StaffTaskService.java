package com.events.platform.ops.service;

import com.events.platform.common.exception.BadRequestException;
import com.events.platform.common.exception.ResourceNotFoundException;
import com.events.platform.common.notification.Notification;
import com.events.platform.common.notification.NotificationService;
import com.events.platform.ops.dto.OpsDtos;
import com.events.platform.ops.entity.StaffTask;
import com.events.platform.ops.repository.StaffTaskRepository;
import com.events.platform.user.entity.RoleType;
import com.events.platform.user.entity.User;
import com.events.platform.user.repository.OrganizationRepository;
import com.events.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StaffTaskService {

    private final StaffTaskRepository taskRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public StaffTask getById(Long id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("StaffTask", id));
    }

    @Transactional(readOnly = true)
    public Page<StaffTask> list(Long organizationId, StaffTask.Status status, Pageable pageable) {
        if (status != null) return taskRepository.findByOrganizationIdAndStatus(organizationId, status, pageable);
        return taskRepository.findByOrganizationId(organizationId, pageable);
    }

    @Transactional(readOnly = true)
    public List<StaffTask> myTasks(Long userId) {
        return taskRepository.findByAssigneeIdOrderByDueAtAsc(userId);
    }

    @Transactional(readOnly = true)
    public OpsDtos.TaskBoardSummary summary(Long organizationId) {
        return OpsDtos.TaskBoardSummary.builder()
                .todo(taskRepository.countByOrganizationIdAndStatus(organizationId, StaffTask.Status.TODO))
                .inProgress(taskRepository.countByOrganizationIdAndStatus(organizationId, StaffTask.Status.IN_PROGRESS))
                .blocked(taskRepository.countByOrganizationIdAndStatus(organizationId, StaffTask.Status.BLOCKED))
                .done(taskRepository.countByOrganizationIdAndStatus(organizationId, StaffTask.Status.DONE))
                .cancelled(taskRepository.countByOrganizationIdAndStatus(organizationId, StaffTask.Status.CANCELLED))
                .build();
    }

    @Transactional
    public StaffTask create(Long organizationId, User creator, OpsDtos.TaskCreate req) {
        var org = organizationRepository.findById(organizationId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", organizationId));
        StaffTask t = StaffTask.builder()
                .organization(org)
                .title(req.title()).description(req.description())
                .category(req.category())
                .priority(req.priority() == null ? StaffTask.Priority.NORMAL : req.priority())
                .status(StaffTask.Status.TODO)
                .createdBy(creator)
                .location(req.location())
                .dueAt(req.dueAt())
                .build();
        if (req.assigneeId() != null) {
            User a = userRepository.findById(req.assigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", req.assigneeId()));
            t.setAssignee(a);
        }
        StaffTask saved = taskRepository.save(t);
        if (saved.getAssignee() != null) notifyAssignee(saved);
        return saved;
    }

    @Transactional
    public StaffTask update(Long id, OpsDtos.TaskUpdate req) {
        StaffTask t = getById(id);
        if (req.title() != null) t.setTitle(req.title());
        if (req.description() != null) t.setDescription(req.description());
        if (req.category() != null) t.setCategory(req.category());
        if (req.priority() != null) t.setPriority(req.priority());
        if (req.location() != null) t.setLocation(req.location());
        if (req.dueAt() != null) t.setDueAt(req.dueAt());
        if (req.completionNotes() != null) t.setCompletionNotes(req.completionNotes());

        if (req.assigneeId() != null) {
            User a = userRepository.findById(req.assigneeId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", req.assigneeId()));
            boolean changed = t.getAssignee() == null || !t.getAssignee().getId().equals(a.getId());
            t.setAssignee(a);
            if (changed) notifyAssignee(t);
        }

        if (req.status() != null) {
            t.setStatus(req.status());
            if (req.status() == StaffTask.Status.DONE && t.getCompletedAt() == null) {
                t.setCompletedAt(Instant.now());
            }
        }
        return t;
    }

    @Transactional
    public void delete(Long id) {
        taskRepository.delete(getById(id));
    }

    /**
     * Round-robin assignment engine: assigns the task to the STAFF user in this org
     * who currently has the fewest open (TODO/IN_PROGRESS) tasks. Ties broken by id.
     */
    @Transactional
    public StaffTask autoAssign(Long taskId) {
        StaffTask task = getById(taskId);
        if (task.getStatus() == StaffTask.Status.DONE || task.getStatus() == StaffTask.Status.CANCELLED) {
            throw new BadRequestException("Cannot auto-assign a finished task");
        }
        Long orgId = task.getOrganization().getId();

        List<User> staff = userRepository.findAll().stream()
                .filter(u -> u.isEnabled())
                .filter(u -> u.getOrganization() != null && orgId.equals(u.getOrganization().getId()))
                .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName() == RoleType.STAFF))
                .toList();

        if (staff.isEmpty()) {
            throw new BadRequestException("No STAFF members available for auto-assignment");
        }

        User pick = staff.stream()
                .min(Comparator
                        .comparingLong((User u) -> openTaskCount(orgId, u.getId()))
                        .thenComparing(User::getId))
                .orElseThrow();

        task.setAssignee(pick);
        if (task.getStatus() == StaffTask.Status.TODO) {
            // leave as TODO; staff member moves it to IN_PROGRESS when they pick it up
        }
        notifyAssignee(task);
        log.info("Auto-assigned task id={} to user id={} ({})", task.getId(), pick.getId(), pick.getEmail());
        return task;
    }

    private long openTaskCount(Long orgId, Long userId) {
        return taskRepository.findByAssigneeIdOrderByDueAtAsc(userId).stream()
                .filter(t -> t.getOrganization().getId().equals(orgId))
                .filter(t -> t.getStatus() == StaffTask.Status.TODO || t.getStatus() == StaffTask.Status.IN_PROGRESS)
                .count();
    }

    private void notifyAssignee(StaffTask t) {
        User a = t.getAssignee();
        if (a == null || a.getEmail() == null) return;
        notificationService.send(t.getOrganization(),
                Notification.Channel.EMAIL, a.getEmail(),
                "[Working Bee] " + t.getTitle(),
                "You've been assigned a task: " + t.getTitle()
                        + (t.getDueAt() == null ? "" : "\nDue: " + t.getDueAt())
                        + (t.getLocation() == null ? "" : "\nWhere: " + t.getLocation())
                        + (t.getDescription() == null ? "" : "\n\n" + t.getDescription()),
                "StaffTask", String.valueOf(t.getId()));
    }
}
