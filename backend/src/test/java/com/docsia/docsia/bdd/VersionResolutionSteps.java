package com.docsia.docsia.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import com.docsia.docsia.common.DomainException;
import com.docsia.docsia.version.*;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Soit;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class VersionResolutionSteps {
  private static final Instant NOW = Instant.parse("2026-12-13T09:00:00Z");
  private final Map<String, VersionCatalog> catalogs = new HashMap<>();
  private DocVersion resolved;
  private DomainException error;

  @Soit("la technologie {string} avec les versions suivantes")
  public void laTechnologieAvecLesVersions(String slug, DataTable table) {
    Technology technology = new Technology(slug, slug, null, NOW);
    List<DocVersion> versions = new ArrayList<>();
    for (Map<String, String> row : table.asMaps()) {
      DocVersion version = new DocVersion(technology, row.get("version"), false, null, NOW);
      version.changeStatus(DocVersionStatus.valueOf(row.get("statut")), NOW);
      versions.add(version);
    }
    catalogs.put(slug, new VersionCatalog(slug, versions));
  }

  @Quand("je résous la version par défaut de {string}")
  public void jeResousLaVersionParDefaut(String slug) {
    resolve(() -> catalogs.get(slug).resolve(null));
  }

  @Quand("je résous la version {string} de {string}")
  public void jeResousLaVersion(String version, String slug) {
    resolve(() -> catalogs.get(slug).resolve(version));
  }

  @Quand("je résous la version {string} sans technologie")
  public void jeResousLaVersionSansTechnologie(String version) {
    resolve(
        () -> {
          VersionPolicy.requireTechnologyWhenVersionGiven(null, version);
          return null;
        });
  }

  @Alors("la version utilisée est {string}")
  public void laVersionUtiliseeEst(String expected) {
    assertThat(error).as("aucune erreur attendue").isNull();
    assertThat(resolved.getVersion()).isEqualTo(expected);
  }

  @Alors("la résolution est refusée avec le motif {string}")
  public void laResolutionEstRefusee(String code) {
    assertThat(error).as("une erreur métier était attendue").isNotNull();
    assertThat(error.code()).isEqualTo(code);
  }

  @Et("les versions proposées sont {string}")
  public void lesVersionsProposeesSont(String expected) {
    assertThat(error).isInstanceOf(VersionNotAvailableException.class);
    assertThat(String.join(", ", ((VersionNotAvailableException) error).getAvailableVersions()))
        .isEqualTo(expected);
  }

  private void resolve(Supplier<DocVersion> action) {
    try {
      resolved = action.get();
      error = null;
    } catch (DomainException e) {
      resolved = null;
      error = e;
    }
  }
}
