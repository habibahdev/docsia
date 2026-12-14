package com.docsia.docsia.version;

import com.docsia.docsia.common.DomainException;
import java.util.List;

public class VersionNotAvailableException extends DomainException {
  private final List<String> availableVersions;

  public VersionNotAvailableException(
      String technology, String requested, List<String> availableVresions) {
    super(
        "version-not-available",
        "La version « %s » de %s n'est pas disponible.".formatted(requested, technology));
    this.availableVersions = List.copyOf(availableVresions);
  }

  public List<String> getAvailableVersions() {
    return availableVersions;
  }
}
