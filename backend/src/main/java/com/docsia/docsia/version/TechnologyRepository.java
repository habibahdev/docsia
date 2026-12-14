package com.docsia.docsia.version;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TechnologyRepository extends JpaRepository<Technology, UUID> {
  Optional<Technology> findBySlug(String slug);

  Optional<Technology> findBySlugAndEnabledTrue(String slug);

  List<Technology> findByEnabledTrueOrderByNameAsc();
}
