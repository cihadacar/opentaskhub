package com.taskhub.api.task.event;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TaskEventOutboxRepository extends JpaRepository<TaskEventOutbox, UUID> {

    @Query("SELECT o FROM TaskEventOutbox o WHERE o.publishedAt IS NULL AND o.nextAttemptAt <= :now ORDER BY o.occurredAt ASC")
    List<TaskEventOutbox> findUnpublishedEvents(Instant now);

    long countByPublishedAtIsNull();
}
