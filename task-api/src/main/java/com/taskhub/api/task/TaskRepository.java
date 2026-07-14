package com.taskhub.api.task;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<Task, UUID> {

    Page<Task> findByProjectId(UUID projectId, Pageable pageable);

    Page<Task> findByProjectIdAndStatus(UUID projectId, TaskStatus status, Pageable pageable);

    Page<Task> findByAssigneeId(UUID assigneeId, Pageable pageable);

    Page<Task> findByAssigneeIdAndStatus(UUID assigneeId, TaskStatus status, Pageable pageable);

    @Query("SELECT t FROM Task t WHERE t.project.id = :projectId AND " +
           "(t.createdBy.id = :userId OR t.assignee.id = :userId)")
    Page<Task> findVisibleTasks(UUID projectId, UUID userId, Pageable pageable);
}
