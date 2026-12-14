package com.docsia.docsia.version;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "doc_version")
public class DocVersion {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "technology_id", nullable = false)
  private Technology technology;

  @Column(nullable = false)
  private String version;

  @Column(name = "is_lts", nullable = false)
  private boolean lts;

  @Column(name = "is_latest_stable", nullable = false)
  private boolean latestStable;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private DocVersionStatus status = DocVersionStatus.PENDING;

  @Column(name = "docs_base_url", columnDefinition = "text")
  private String docsBaseUrl;

  @Column(name = "released_at")
  private LocalDate releasedAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected DocVersion() {}

  public DocVersion(
      Technology technology, String version, boolean lts, String docsBaseUrl, Instant now) {
    VersionPolicy.requireStable(version);
    this.technology = Objects.requireNonNull(technology, "technology");
    this.version = version;
    this.lts = lts;
    this.docsBaseUrl = docsBaseUrl;
    this.createdAt = Objects.requireNonNull(now, "now");
    this.updatedAt = now;
  }

  public VersionNumber versionNumber() {
    return VersionNumber.parse(version);
  }

  public boolean isReady() {
    return status == DocVersionStatus.READY;
  }

  public void changeStatus(DocVersionStatus newStatus, Instant now) {
    this.status = Objects.requireNonNull(newStatus, "status");
    this.updatedAt = now;
  }

  public void markLatestStable(boolean value, Instant now) {
    this.latestStable = value;
    this.updatedAt = now;
  }

  public void setReleasedAt(LocalDate releasedAt) {
    this.releasedAt = releasedAt;
  }

  public UUID getId() {
    return id;
  }

  public Technology getTechnology() {
    return technology;
  }

  public String getVersion() {
    return version;
  }

  public boolean isLts() {
    return lts;
  }

  public boolean isLatestStable() {
    return latestStable;
  }

  public DocVersionStatus getStatus() {
    return status;
  }

  public String getDocsBaseUrl() {
    return docsBaseUrl;
  }

  public LocalDate getReleasedAt() {
    return releasedAt;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @Override
  public boolean equals(Object o) {
    return this == o || (o instanceof DocVersion v && getId() != null && getId().equals(v.getId()));
  }

  @Override
  public int hashCode() {
    return DocVersion.class.hashCode();
  }
}
