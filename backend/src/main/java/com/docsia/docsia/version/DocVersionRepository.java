package com.docsia.docsia.version;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocVersionRepository extends JpaRepository<DocVersion, UUID> {
  List<DocVersion> findByTechnologyId(UUID technologyId);

  List<DocVersion> findByTechnologyIdAndStatus(UUID technologyId, DocVersionStatus status);

  Optional<DocVersion> findByTechnologyIdAndVersion(UUID technologyId, String version);

  /**
   * À appeler (puis flush) avant de marquer une nouvelle "dernière stable" : l'index unique partiel
   * n'autorise qu'une seule ligne true par technologie.
   */
  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query(
      """
        update DocVersion v
        set v.latestStable = false, v.updatedAt = :now
        where v.technology.id = :technologyId and v.latestStable = true
    """)
  int clearLatestStable(@Param("technologyId") UUID technologyId, @Param("now") Instant now);
}
