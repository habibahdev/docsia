package com.docsia.docsia.ingestion;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IngestionJobRepository extends JpaRepository<IngestionJob, UUID> {
  /** Permet de réponse 409 : un seul job RUNNING par technologie. */
  boolean existsByTechnologyIdAndStatus(UUID technologyId, IngestionJobStatus status);

  /** Reprise au démarrage : jobs restés RUNNING après un arrêt. */
  List<IngestionJob> findByStatus(IngestionJobStatus status);

  Page<IngestionJob> findAllByOrderByStartedAtDesc(Pageable pageable);
}
