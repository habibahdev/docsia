package com.docsia.docsia.common;

import java.net.URI;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Traduit toutes les erreurs en application/problem+json (RFC 9457), sans jamais exposer de détail
 * interne.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
  private static final String URN_PREFIX = "urn:docsia:error:";
  private static final URI ABOUT_BLANK = URI.create("about:blank");
  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  private record ErrorRule(HttpStatus status, String title) {}

  /** Code métier (DomainException.code) vers statut HTTP et titre. */
  private static final Map<String, ErrorRule> RULES =
      Map.ofEntries(
          Map.entry(
              "technology-not-found",
              new ErrorRule(HttpStatus.NOT_FOUND, "Technology introuvable")),
          Map.entry(
              "conversation-not-found",
              new ErrorRule(HttpStatus.NOT_FOUND, "Conversation introuvable")),
          Map.entry(
              "version-not-available",
              new ErrorRule(HttpStatus.UNPROCESSABLE_CONTENT, "Version indisponible")),
          Map.entry(
              "version-requires-technology",
              new ErrorRule(HttpStatus.UNPROCESSABLE_CONTENT, "Version sans technologie")),
          Map.entry(
              "no-version-available",
              new ErrorRule(HttpStatus.UNPROCESSABLE_CONTENT, "Aucune version disponible")));

  @ExceptionHandler(DomainException.class)
  public ProblemDetail handleDomain(DomainException exception) {
    ErrorRule rule = RULES.get(exception.code());
    if (rule == null) {
      log.error("Code d'erreur métier sans correspondance HTTP : {}", exception.code(), exception);
      return internalError();
    }
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(rule.status(), exception.getMessage());
    problem.setType(URI.create(URN_PREFIX + exception.code()));
    problem.setTitle(rule.title());
    exception.details().forEach(problem::setProperty);
    return problem;
  }

  /** Dernier filet : le détail reste dans les logs serveur, jamais dans la réponse. */
  @ExceptionHandler(Exception.class)
  public ProblemDetail handleUnexpected(Exception exception) {
    log.error("Erreur inattendue", exception);
    return internalError();
  }

  @Override
  protected ResponseEntity<Object> handleHandlerMethodValidationException(
      HandlerMethodValidationException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {

    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "Un ou plusieurs paramètres sont invalides.");

    problem.setType(URI.create(URN_PREFIX + "validation"));
    problem.setTitle("Erreur de validation");

    return handleExceptionInternal(exception, problem, headers, status, request);
  }

  @Override
  protected ResponseEntity<Object> handleTypeMismatch(
      TypeMismatchException exception,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {

    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "Un ou plusieurs paramètres sont invalides.");

    problem.setType(URI.create(URN_PREFIX + "validation"));
    problem.setTitle("Erreur de validation");

    return handleExceptionInternal(exception, problem, headers, status, request);
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(
      Exception exception,
      Object body,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    if (body instanceof ProblemDetail problem && ABOUT_BLANK.equals(problem.getType())) {
      String slug =
          status.value() == HttpStatus.BAD_REQUEST.value()
              ? "validation"
              : "http-" + status.value();
      problem.setType(URI.create(URN_PREFIX + slug));
    }
    return super.handleExceptionInternal(exception, body, headers, status, request);
  }

  private ProblemDetail internalError() {
    ProblemDetail problem =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue.");
    problem.setType(URI.create(URN_PREFIX + "internal"));
    problem.setTitle("Erreur interne");
    return problem;
  }
}
