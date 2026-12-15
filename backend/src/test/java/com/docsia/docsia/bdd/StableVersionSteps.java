package com.docsia.docsia.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import com.docsia.docsia.version.DocVersion;
import com.docsia.docsia.version.InvalidVersionException;
import com.docsia.docsia.version.Technology;
import com.docsia.docsia.version.VersionPolicy;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import java.time.Instant;

public class StableVersionSteps {
  private static final Instant NOW = Instant.parse("2026-12-13T09:00:00Z");
  private boolean stable;
  private Exception error;

  @Quand("je vérifie le numéro de version {string}")
  public void jeVerifieLeNumeroDeVersion(String version) {
    stable = VersionPolicy.isStable(version);
  }

  @Alors("la version est considérée comme {string}")
  public void laVersionEstConsideree(String expected) {
    assertThat(stable ? "stable" : "non stable").isEqualTo(expected);
  }

  @Quand("je tente d'enregistrer la version {string} de {string}")
  public void jeTenteDEnregistrer(String version, String slug) {
    try {
      new DocVersion(new Technology(slug, slug, null, NOW), version, false, null, NOW);
    } catch (InvalidVersionException e) {
      error = e;
    }
  }

  @Alors("l'enregistrement est accepté")
  public void lEnregistrementEstAccepte() {
    assertThat(error).isNull();
  }

  @Alors("l'enregistrement est refusé")
  public void lEnregistrementEstRefuse() {
    assertThat(error).isInstanceOf(InvalidVersionException.class);
  }
}
