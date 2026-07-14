package com.taskhub.api.project;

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

import java.util.Optional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProjectRepositoryTest {

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private UserRepository userRepository;

    private User owner;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(new User("owner@example.com", "hash123", "Owner"));
    }

    @Test
    void shouldSaveAndFindProject() {
        Project project = new Project(owner, "My Project", "Description");
        projectRepository.save(project);

        Optional<Project> found = projectRepository.findById(project.getId());
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("My Project");
    }

    @Test
    void shouldFindProjectsByOwnerId() {
        projectRepository.save(new Project(owner, "Project 1", "Desc 1"));
        projectRepository.save(new Project(owner, "Project 2", "Desc 2"));

        Page<Project> projects = projectRepository.findByOwnerId(
            owner.getId(), PageRequest.of(0, 10));

        assertThat(projects.getTotalElements()).isEqualTo(2);
    }

    @Test
    void shouldCheckUniqueProjectNamePerOwner() {
        projectRepository.save(new Project(owner, "Unique Name", "Desc"));

        assertThat(projectRepository.existsByOwnerIdAndNameIgnoreCase(
            owner.getId(), "unique name")).isTrue();
        assertThat(projectRepository.existsByOwnerIdAndNameIgnoreCase(
            owner.getId(), "different name")).isFalse();
    }
}
