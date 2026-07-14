package com.taskhub.api.tag;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TagRepository extends JpaRepository<Tag, UUID> {

    List<Tag> findByProjectId(UUID projectId);

    Optional<Tag> findByProjectIdAndNormalizedName(UUID projectId, String normalizedName);

    boolean existsByProjectIdAndNormalizedName(UUID projectId, String normalizedName);

    void deleteByProjectId(UUID projectId);
}
