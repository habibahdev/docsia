package com.docsia.docsia.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.docsia.docsia.conversation.ConversationNotFoundException;
import com.docsia.docsia.version.NoVersionAvailableException;
import com.docsia.docsia.version.TechnologyNotFoundException;
import com.docsia.docsia.version.VersionNotAvailableException;
import com.docsia.docsia.version.VersionRequiresTechnologyException;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.ProblemDetail;

public class GlobalExceptionHandlerTest {
  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  static Stream<Arguments> mappedErrors() {
    return Stream.of(
        Arguments.of(new TechnologyNotFoundException("inconnue"), 404),
        Arguments.of(new ConversationNotFoundException(), 404),
        Arguments.of(new VersionNotAvailableException("spring-boot", "9.9", List.of("4.1")), 422),
        Arguments.of(new VersionRequiresTechnologyException(), 422),
        Arguments.of(new NoVersionAvailableException("spring-boot"), 422));
  }

  @ParameterizedTest
  @MethodSource("mappedErrors")
  void handleDomain_mapsEachBusinessErrorToItsStatusAndUrn(
      DomainException error, int expectedStatus) {
    ProblemDetail problem = handler.handleDomain(error);
    assertThat(problem.getStatus()).isEqualTo(expectedStatus);
    assertThat(problem.getType()).hasToString("urn:docsia:error:" + error.code());
    assertThat(problem.getTitle()).isNotBlank();
  }

  @Test
  void handleDomain_versionNotAvailable_exposesTheAvailableVersions() {
    ProblemDetail problem =
        handler.handleDomain(
            new VersionNotAvailableException("spring-boot", "9.9", List.of("4.1", "4.0")));

    assertThat(problem.getProperties()).containsEntry("availableVersions", List.of("4.1", "4.0"));
  }

  @Test
  void handleDomain_unmappedCode_becomesAnInternalError() {
    DomainException unmapped = new DomainException("code-inconnu", "détail interne") {};

    ProblemDetail problem = handler.handleDomain(unmapped);

    assertThat(problem.getStatus()).isEqualTo(500);
    assertThat(problem.getType()).hasToString("urn:docsia:error:internal");
    assertThat(problem.getDetail()).doesNotContain("détail interne");
  }

  @Test
  void handleUnexpected_neverLeaksTheExceptionMessage() {
    ProblemDetail problem =
        handler.handleUnexpected(new IllegalStateException("mot de passe en clair"));

    assertThat(problem.getStatus()).isEqualTo(500);
    assertThat(problem.getDetail()).doesNotContain("mot de passe");
  }
}
