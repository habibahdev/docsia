package com.docsia.docsia.version;

import com.docsia.docsia.common.DomainException;

public class VersionRequiresTechnologyException extends DomainException {
  public VersionRequiresTechnologyException() {
    super(
        "version-requires-technology",
        "Une version ne peut être précisée qu'avec une technologie.");
  }
}
