package com.docsia.docsia.version;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class VersionService {
  private final TechnologyRepository technologies;
  private final DocVersionRepository docVersions;
  private final Clock clock;

  public VersionService(
      TechnologyRepository technologies, DocVersionRepository docVersions, Clock clock) {
    this.technologies = technologies;
    this.docVersions = docVersions;
    this.clock = clock;
  }

  /**
   * Recalcule le drapeau « dernière stable » d'une technologie : à appeler après ingestion.
   * Idempotent : ne touche pas à la base si l'état est déjà cohérent.
   */
  @Transactional
  public void refreshLatestStable(UUID technologyId) {
    Technology technology =
        technologies.findById(technologyId).orElseThrow(() -> new TechnologyNotFoundException("?"));
    List<DocVersion> all = docVersions.findByTechnologyId(technologyId);
    Optional<UUID> expected =
        new VersionCatalog(technology.getSlug(), all).latestStable().map(DocVersion::getId);
    List<UUID> flagged =
        all.stream().filter(DocVersion::isLatestStable).map(DocVersion::getId).toList();
    if (flagged.equals(expected.stream().toList())) {
      return;
    }
    Instant now = clock.instant();
    docVersions.clearLatestStable(technologyId, now);
    expected.flatMap(docVersions::findById).ifPresent(v -> v.markLatestStable(true, now));
  }

  /** Technologies activées, avec leur dernière version stable prête (null si aucune). */
  public List<TechnologySummary> lisTechnologies() {
    return technologies.findByEnabledTrueOrderByNameAsc().stream()
        .map(t -> new TechnologySummary(t.getSlug(), t.getName(), latestVersionOf(t).orElse(null)))
        .toList();
  }

  /** Versions stables prêtes d'une technologie, de la plus récente à la plus ancienne. */
  public TechnologyVersions listVersions(String technologySlug) {
    Technology technology = requireTechnology(technologySlug);
    VersionCatalog catalog = catalogOf(technology);
    String latest = catalog.latestStable().map(DocVersion::getVersion).orElse(null);
    List<VersionSummary> summaries =
        catalog.versions().stream()
            .map(
                v ->
                    new VersionSummary(
                        v.getVersion(),
                        v.getVersion().equals(latest),
                        v.isLts(),
                        v.getReleasedAt()))
            .toList();
    return new TechnologyVersions(technology.getSlug(), latest, summaries);
  }

  /**
   * Portée de recherche effective : technologie précisée, la version demandée ou la dernière stable
   * ; mode Auto (aucune technologie), la dernière stable de chaque technologie. La liste est vide
   * en mode Auto si aucune version n'est prête.
   */
  public List<ResolvedVersion> resolveScope(String technologySlug, String requestedVersion) {
    VersionPolicy.requireTechnologyWhenVersionGiven(technologySlug, requestedVersion);
    if (technologySlug == null || technologySlug.isBlank()) {
      return latestStableOfEachTechnology();
    }
    Technology technology = requireTechnology(technologySlug);
    DocVersion version = catalogOf(technology).resolve(requestedVersion);
    return List.of(new ResolvedVersion(technology.getSlug(), version.getVersion()));
  }

  private List<ResolvedVersion> latestStableOfEachTechnology() {
    return technologies.findByEnabledTrueOrderByNameAsc().stream()
        .flatMap(t -> latestVersionOf(t).stream().map(v -> new ResolvedVersion(t.getSlug(), v)))
        .toList();
  }

  private Optional<String> latestVersionOf(Technology technology) {
    return catalogOf(technology).latestStable().map(DocVersion::getVersion);
  }

  private VersionCatalog catalogOf(Technology technology) {
    return new VersionCatalog(
        technology.getSlug(), docVersions.findByTechnologyId(technology.getId()));
  }

  private Technology requireTechnology(String slug) {
    return technologies
        .findBySlugAndEnabledTrue(slug.trim())
        .orElseThrow(() -> new TechnologyNotFoundException(slug));
  }
}
