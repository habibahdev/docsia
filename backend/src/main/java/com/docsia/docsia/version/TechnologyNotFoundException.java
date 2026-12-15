package com.docsia.docsia.version;

import com.docsia.docsia.common.DomainException;

public class TechnologyNotFoundException extends DomainException {
  public TechnologyNotFoundException(String slug) {
    super("technology-not-found", "Technology inconnue ou désactivée : « %s ».".formatted(slug));
  }
}
