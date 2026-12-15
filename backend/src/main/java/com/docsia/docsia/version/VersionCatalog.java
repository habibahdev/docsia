package com.docsia.docsia.version;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Versions proposables d'une technologie : uniquement READY, de la plus récente à la plus ancienne.
 */
public final class VersionCatalog {
  private final String technologySlug;
  private final List<DocVersion> available;

  public VersionCatalog(String technologySlug, Collection<DocVersion> versions) {
    this.technologySlug = technologySlug;
    this.available =
        versions.stream()
            .filter(DocVersion::isReady)
            .sorted(Comparator.comparing(DocVersion::versionNumber, Comparator.reverseOrder()))
            .toList();
  }

  public Optional<DocVersion> latestStable() {
    return available.stream().findFirst();
  }

  public List<String> availableVersions() {
    return available.stream().map(DocVersion::getVersion).toList();
  }

  /** Sans version demandée : la dernière stable. Sinon la version exacte, si elle est prête. */
  public DocVersion resolve(String requestedVersion) {
    if (requestedVersion == null || requestedVersion.isBlank()) {
      return latestStable().orElseThrow(() -> new NoVersionAvailableException(technologySlug));
    }
    String wanted = requestedVersion.trim();
    return available.stream()
        .filter(v -> v.getVersion().equals(wanted))
        .findFirst()
        .orElseThrow(
            () -> new VersionNotAvailableException(technologySlug, wanted, availableVersions()));
  }

  /** Version proposables, de la plus récente à la plus ancienne. */
  public List<DocVersion> versions() {
    return available;
  }
}
