package com.taskhub.api.task.event;

import com.taskhub.api.project.Project;
import com.taskhub.api.project.ProjectRepository;
import com.taskhub.api.task.Task;
import com.taskhub.api.task.TaskPriority;
import com.taskhub.api.task.TaskRepository;
import com.taskhub.api.user.User;
import com.taskhub.api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskEventOutboxRepositoryTest {

    @Autowired
    private TaskEventOutboxRepository outboxRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private UserRepository userRepository;

    private User owner;
    private Project project;
    private Task task;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(new User("owner@example.com", "hash", "Owner"));
        project = projectRepository.save(new Project(owner, "Project", "Desc"));
        task = taskRepository.save(new Task(project, "Task", null, TaskPriority.MEDIUM, owner));
    }

    @Test
    void shouldSaveEvent() {
        TaskEventOutbox event = outboxRepository.save(
            new TaskEventOutbox(UUID.randomUUID().toString(), "TASK_CREATED",
                task.getId(), project.getId(), owner.getId(), owner.getId(),
                "{\"title\":\"Task\"}", Instant.now()));

        assertThat(outboxRepository.findById(event.getId())).isPresent();
    }

    @Test
    void shouldCountUnpublishedEvents() {
        outboxRepository.save(new TaskEventOutbox(UUID.randomUUID().toString(), "TASK_CREATED",
            task.getId(), project.getId(), owner.getId(), owner.getId(),
            "{}", Instant.now()));

        assertThat(outboxRepository.countByPublishedAtIsNull()).isEqualTo(1);
    }

    @Test
    void shouldMarkAsPublished() {
        TaskEventOutbox event = outboxRepository.save(
            new TaskEventOutbox(UUID.randomUUID().toString(), "TASK_CREATED",
                task.getId(), project.getId(), owner.getId(), owner.getId(),
                "{}", Instant.now()));

        event.setPublishedAt(Instant.now());
        outboxRepository.save(event);

        assertThat(outboxRepository.countByPublishedAtIsNull()).isZero();
    }
}
