package com.docsia.docsia.bdd;

import com.docsia.docsia.common.DomainException;
import com.docsia.docsia.common.GlobalExceptionHandler;
import com.docsia.docsia.conversation.ConversationNotFoundException;
import com.docsia.docsia.version.NoVersionAvailableException;
import com.docsia.docsia.version.TechnologyNotFoundException;
import com.docsia.docsia.version.VersionNotAvailableException;
import com.docsia.docsia.version.VersionRequiresTechnologyException;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import org.springframework.http.ProblemDetail;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

public class ErrorMappingSteps {
    /** Une vraie exception par code : le scénario vérifie la correspondance du code réel, pas d'un texte. */
    private static final Map<String, Supplier<DomainException>> ERRORS = Map.of(
            "technology-not-found", () -> new TechnologyNotFoundException("inconnue"),
            "conversation-not-found", ConversationNotFoundException::new,
            "version-not-available",
            () -> new VersionNotAvailableException("spring-boot", "9.9", List.of("4.1", "4.0")),
            "version-requires-technology", VersionRequiresTechnologyException::new,
            "no-version-available", () -> new NoVersionAvailableException("spring-boot"));

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private ProblemDetail problem;

    @Quand("l'erreur métier {string} est levée")
    public void lErreurMetierEstLevee(String code) {
        Supplier<DomainException> factory = ERRORS.get(code);
        assertThat(factory).as("code d'erreur inconnu du scénario : " + code).isNotNull();
        problem = handler.handleDomain(factory.get());
    }

    @Quand("une erreur inattendue est levée avec le message {string}")
    public void uneErreurInattendueEstLevee(String message) {
        problem = handler.handleUnexpected(new IllegalStateException(message));
    }

    @Alors("le statut HTTP est {int}")
    public void leStatutHttpEst(int status) {
        assertThat(problem.getStatus()).isEqualTo(status);
    }

    @Et("le type de l'erreur est {string}")
    public void leTypeDeLErreurEst(String type) {
        assertThat(problem.getType()).hasToString(type);
    }

    @Alors("l'erreur expose les versions disponibles {string}")
    public void lErreurExposeLesVersionsDisponibles(String expected) {
        Object versions = problem.getProperties().get("availableVersions");
        assertThat(String.join(", ", (List<String>) versions)).isEqualTo(expected);
    }

    @Et("le détail de l'erreur ne contient pas {string}")
    public void leDetailNeContientPas(String forbidden) {
        assertThat(problem.getDetail()).doesNotContain(forbidden);
    }
}
