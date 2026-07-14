package com.taskhub.api.task;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "task_tag")
public class TaskTag {

    @EmbeddedId
    private TaskTagId id;

    @MapsId("taskId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id")
    private Task task;

    @MapsId("tagId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tag_id")
    private com.taskhub.api.tag.Tag tag;

    protected TaskTag() {}

    public TaskTag(Task task, com.taskhub.api.tag.Tag tag) {
        this.id = new TaskTagId(task.getId(), tag.getId());
        this.task = task;
        this.tag = tag;
    }

    public Task getTask() { return task; }
    public com.taskhub.api.tag.Tag getTag() { return tag; }
}
