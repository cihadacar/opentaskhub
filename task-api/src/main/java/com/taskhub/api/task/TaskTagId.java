package com.taskhub.api.task;

import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.UUID;

@Embeddable
public class TaskTagId implements Serializable {

    private UUID taskId;
    private UUID tagId;

    protected TaskTagId() {}

    public TaskTagId(UUID taskId, UUID tagId) {
        this.taskId = taskId;
        this.tagId = tagId;
    }

    public UUID getTaskId() { return taskId; }
    public UUID getTagId() { return tagId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TaskTagId that = (TaskTagId) o;
        return taskId.equals(that.taskId) && tagId.equals(that.tagId);
    }

    @Override
    public int hashCode() {
        return 31 * taskId.hashCode() + tagId.hashCode();
    }
}
