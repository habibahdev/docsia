package com.docsia.docsia.version;

import com.docsia.docsia.common.DomainException;

public class NoVersionAvailableException extends DomainException {
  public NoVersionAvailableException(String technology) {

    super(
        "no-version-available",
        "Aucune version prête n'est disponible pour %s.".formatted(technology));
  }
}
