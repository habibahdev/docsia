package com.docsia.docsia.ingestion;

import com.docsia.docsia.version.DocVersion;
import com.docsia.docsia.version.DocVersionStatus;
import com.docsia.docsia.version.Technology;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "ingestion_job")
public class IngestionJob {
  /**
   * Seuil par défaut (docsia.ingestion.min-success-ratio) : en dessous, la version reste DEGRADED.
   */
  public static final double DEFAULT_MIN_SUCCESS_RATIO = 0.95;

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "technology_id")
  private Technology technology;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "doc_version_id")
  private DocVersion docVersion;

  @Enumerated(EnumType.STRING)
  @Column(name = "trigger_type", nullable = false)
  private IngestionTriggerType triggerType;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private IngestionJobStatus status = IngestionJobStatus.RUNNING;

  @Column(name = "pages_total", nullable = false)
  private int pagesTotal;

  @Column(name = "pages_ok", nullable = false)
  private int pagesOk;

  @Column(name = "pages_failed", nullable = false)
  private int pagesFailed;

  @Column(name = "pages_skipped", nullable = false)
  private int pagesSkipped;

  @Column(name = "error_summary", columnDefinition = "text")
  private String errorSummary;

  @Column(name = "started_at", nullable = false)
  private Instant startedAt;

  @Column(name = "finished_at")
  private Instant finishedAt;

  protected IngestionJob() {}

  public static IngestionJob start(
      Technology technology, DocVersion docVersion, IngestionTriggerType trigger, Instant now) {
    IngestionJob job = new IngestionJob();
    job.technology = Objects.requireNonNull(technology, "technology");
    job.docVersion = docVersion;
    job.triggerType = Objects.requireNonNull(trigger, "trigger");
    job.startedAt = Objects.requireNonNull(now, "now");
    return job;
  }

  public void recordPagesOk(int count) {
    pagesOk += count;
  }

  public void recordPagesSkipped(int count) {
    pagesSkipped += count;
  }

  public void recordPagesFailed(int count) {
    pagesFailed += count;
  }

  /**
   * Clôture le job. Les pages inchangées (ignorées) comptent comme réussies. SUCCEEDED : aucune
   * page en échec ; FAILED : rien de réussi ; PARTIAL : le reste
   */
  public void finish(Instant now) {
    pagesTotal = pagesOk + pagesSkipped + pagesFailed;
    int succeeded = pagesOk + pagesSkipped;
    if (succeeded == 0) {
      status = IngestionJobStatus.FAILED;
    } else if (pagesFailed == 0) {
      status = IngestionJobStatus.SUCCEEDED;
    } else {
      status = IngestionJobStatus.PARTIAL;
    }
    finishedAt = now;
  }

  /** Arrêt anormal (ex : quota Gemini persistant, redémarrage). */
  public void fail(String summary, Instant now) {
    pagesTotal = pagesOk + pagesSkipped + pagesFailed;
    status = IngestionJobStatus.FAILED;
    errorSummary = summary;
    finishedAt = now;
  }

  public double successRatio() {
    int total = pagesOk + pagesSkipped + pagesFailed;
    return total == 0 ? 0.0 : (double) (pagesOk + pagesSkipped) / total;
  }

  /**
   * READY seulement si le taux de réussite atteint le seuil, sinon DEGRADED (non proposée par
   * défaut).
   */
  public DocVersionStatus resultingVersionStatus(double minSuccessRatio) {
    return successRatio() >= minSuccessRatio ? DocVersionStatus.READY : DocVersionStatus.DEGRADED;
  }

  public UUID getId() {
    return id;
  }

  public Technology getTechnology() {
    return technology;
  }

  public DocVersion getDocVersion() {
    return docVersion;
  }

  public IngestionTriggerType getTriggerType() {
    return triggerType;
  }

  public IngestionJobStatus getStatus() {
    return status;
  }

  public int getPagesTotal() {
    return pagesTotal;
  }

  public int getPagesOk() {
    return pagesOk;
  }

  public int getPagesFailed() {
    return pagesFailed;
  }

  public int getPagesSkipped() {
    return pagesSkipped;
  }

  public String getErrorSummary() {
    return errorSummary;
  }

  public Instant getStartedAt() {
    return startedAt;
  }

  public Instant getFinishedAt() {
    return finishedAt;
  }

  @Override
  public boolean equals(Object o) {
    return this == o
        || (o instanceof IngestionJob j && getId() != null && getId().equals(j.getId()));
  }

  @Override
  public int hashCode() {
    return IngestionJob.class.hashCode();
  }
}
