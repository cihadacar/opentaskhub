package com.taskhub.api.tag;

import com.taskhub.api.project.Project;
import com.taskhub.api.project.ProjectRepository;
import com.taskhub.api.user.User;
import com.taskhub.api.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TagRepositoryTest {

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private UserRepository userRepository;

    private Project project;

    @BeforeEach
    void setUp() {
        User owner = userRepository.save(new User("owner@example.com", "hash", "Owner"));
        project = projectRepository.save(new Project(owner, "Project", "Desc"));
    }

    @Test
    void shouldSaveAndFindTag() {
        Tag tag = tagRepository.save(new Tag(project, "bug-fix", "#FF0000"));

        List<Tag> tags = tagRepository.findByProjectId(project.getId());
        assertThat(tags).hasSize(1);
        assertThat(tags.get(0).getName()).isEqualTo("bug-fix");
    }

    @Test
    void shouldCheckExistsByNormalizedIdName() {
        tagRepository.save(new Tag(project, "urgent", "#FF0000"));

        assertThat(tagRepository.existsByProjectIdAndNormalizedName(project.getId(), "urgent")).isTrue();
        assertThat(tagRepository.existsByProjectIdAndNormalizedName(project.getId(), "low-priority")).isFalse();
    }
}
