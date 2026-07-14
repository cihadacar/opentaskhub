package com.taskhub.api.task;

import com.taskhub.api.project.Project;
import com.taskhub.api.project.ProjectRepository;
import com.taskhub.api.user.User;
import com.taskhub.api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TaskRepositoryTest {

    @Autowired
    private TaskRepository taskRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private UserRepository userRepository;

    private User owner;
    private Project project;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(new User("owner@example.com", "hash123", "Owner"));
        project = projectRepository.save(new Project(owner, "Test Project", "Description"));
    }

    @Test
    void shouldSaveAndFindTask() {
        Task task = new Task(project, "Test Task", "Description", TaskPriority.HIGH, owner);
        taskRepository.save(task);

        assertThat(taskRepository.findById(task.getId())).isPresent();
    }

    @Test
    void shouldFindTasksByProjectId() {
        taskRepository.save(new Task(project, "Task 1", null, TaskPriority.LOW, owner));
        taskRepository.save(new Task(project, "Task 2", null, TaskPriority.HIGH, owner));

        Page<Task> tasks = taskRepository.findByProjectId(
            project.getId(), PageRequest.of(0, 10));

        assertThat(tasks.getTotalElements()).isEqualTo(2);
    }

    @Test
    void shouldFindTasksByAssignee() {
        User assignee = userRepository.save(new User("assignee@example.com", "hash", "Assignee"));
        Task task = new Task(project, "Assigned Task", null, TaskPriority.MEDIUM, owner);
        task.setAssignee(assignee);
        taskRepository.save(task);

        Page<Task> tasks = taskRepository.findByAssigneeId(
            assignee.getId(), PageRequest.of(0, 10));

        assertThat(tasks.getTotalElements()).isEqualTo(1);
    }
}
