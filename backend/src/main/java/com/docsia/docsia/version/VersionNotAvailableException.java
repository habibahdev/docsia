package com.docsia.docsia.version;

import com.docsia.docsia.common.DomainException;
import java.util.List;
import java.util.Map;

public class VersionNotAvailableException extends DomainException {
  private final List<String> availableVersions;

  public VersionNotAvailableException(
      String technology, String requested, List<String> availableVersions) {
    super(
        "version-not-available",
        "La version « %s » de %s n'est pas disponible.".formatted(requested, technology));
    this.availableVersions = List.copyOf(availableVersions);
  }

  public List<String> getAvailableVersions() {
    return availableVersions;
  }

  @Override
  public Map<String, Object> details() {
    return Map.of("availableVersions", getAvailableVersions());
  }
}
