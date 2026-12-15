package com.docsia.docsia.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import com.docsia.docsia.ingestion.IngestionJob;
import com.docsia.docsia.ingestion.IngestionJobStatus;
import com.docsia.docsia.ingestion.IngestionTriggerType;
import com.docsia.docsia.version.*;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Soit;
import java.time.Instant;

public class IngestionStatusSteps {
  private static final Instant NOW = Instant.parse("2026-12-13T09:00:00Z");
  private DocVersion docVersion;
  private IngestionJob job;

  @Soit("un job d'ingestion de {string} version {string}")
  public void unJobDIngestion(String slug, String version) {
    Technology technology = new Technology(slug, slug, null, NOW);
    docVersion = new DocVersion(technology, version, false, null, NOW);
    docVersion.changeStatus(DocVersionStatus.INGESTING, NOW);
    job = IngestionJob.start(technology, docVersion, IngestionTriggerType.MANUAL, NOW);
  }

  @Quand("il se termine avec {int} pages ingérées, {int} pages inchangées et {int} pages en échec")
  public void ilSeTermineAvec(int ok, int skipped, int failed) {
    job.recordPagesOk(ok);
    job.recordPagesSkipped(skipped);
    job.recordPagesFailed(failed);
    job.finish(NOW);
    docVersion.changeStatus(
        job.resultingVersionStatus(IngestionJob.DEFAULT_MIN_SUCCESS_RATIO), NOW);
  }

  @Quand("il est interrompu avec le message {string}")
  public void ilEstInterrompu(String message) {
    job.fail(message, NOW);
  }

  @Alors("le statut du job est {string}")
  public void leStatutDuJobEst(String expected) {
    assertThat(job.getStatus()).isEqualTo(IngestionJobStatus.valueOf(expected));
  }

  @Et("la version passe au statut {string}")
  public void laVersionPasseAuStatut(String expected) {
    assertThat(docVersion.getStatus()).isEqualTo(DocVersionStatus.valueOf(expected));
  }
}
