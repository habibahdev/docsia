package com.docsia.docsia.common;

import java.util.Map;

/** Erreur métier portant un code stable, traduit plus tard en ProblemDetail */
public abstract class DomainException extends RuntimeException {
  private final String code;

  public DomainException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String code() {
    return code;
  }

  /** Informations complémentaires exposées dans l'erreur API (vide par défaut). */
  public Map<String, Object> details() {
    return Map.of();
  }
}
