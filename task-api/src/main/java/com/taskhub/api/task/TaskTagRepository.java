package com.taskhub.api.task;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

public interface TaskTagRepository extends JpaRepository<TaskTag, UUID> {

    List<TaskTag> findByTaskId(UUID taskId);

    @Modifying
    @Transactional
    void deleteByTaskId(UUID taskId);

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO task_tag (task_id, tag_id) VALUES (:taskId, :tagId) ON CONFLICT DO NOTHING", nativeQuery = true)
    void addTagToTask(UUID taskId, UUID tagId);
}
