package com.docsia.docsia.common;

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
}
