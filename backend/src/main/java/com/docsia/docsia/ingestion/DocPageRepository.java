package com.docsia.docsia.ingestion;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocPageRepository extends JpaRepository<DocPage, UUID> {
  Optional<DocPage> findByDocVersionIdAndUrl(UUID docVersionId, String url);

  List<DocPage> findByDocVersionId(UUID docVersionId);

  long countByDocVersionId(UUID docVersionId);
}
