package com.docsia.docsia.version;

import com.docsia.docsia.common.DomainException;

public class InvalidVersionException extends DomainException {
  public InvalidVersionException(String version) {

    super(
        "version-not-available",
        "La version « %s » est invalide ou n'est pas une version stable.".formatted(version));
  }
}
