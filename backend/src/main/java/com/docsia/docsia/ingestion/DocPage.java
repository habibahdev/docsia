package com.docsia.docsia.ingestion;

import com.docsia.docsia.version.DocVersion;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "doc_page")
public class DocPage {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "doc_version_id", nullable = false)
  private DocVersion docVersion;

  @Column(nullable = false, columnDefinition = "text")
  private String url;

  @Column(columnDefinition = "text")
  private String title;

  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(name = "content_hash", nullable = false, length = 64)
  private String contentHash;

  @Column(name = "chunk_count", nullable = false)
  private int chunkCount;

  @Column(name = "last_ingested_at", nullable = false)
  private Instant lastIngestedAt;

  protected DocPage() {}

  public DocPage(
      DocVersion docVersion,
      String url,
      String title,
      String contentHash,
      int chunkCount,
      Instant now) {
    this.docVersion = Objects.requireNonNull(docVersion, "docVersion");
    this.url = Objects.requireNonNull(url, "url");
    this.title = title;
    this.contentHash = Objects.requireNonNull(contentHash, "contentHash");
    this.chunkCount = chunkCount;
    this.lastIngestedAt = Objects.requireNonNull(now, "now");
  }

  /** Ingestion incrémentale : une page au contenu identique est ignorée. */
  public boolean hasSameContent(String hash) {
    return contentHash.equals(hash);
  }

  public void refresh(String title, String contentHash, int chunkCount, Instant now) {
    this.title = title;
    this.contentHash = Objects.requireNonNull(contentHash, "contentHash");
    this.chunkCount = chunkCount;
    this.lastIngestedAt = now;
  }

  public UUID getId() {
    return id;
  }

  public DocVersion getDocVersion() {
    return docVersion;
  }

  public String getUrl() {
    return url;
  }

  public String getTitle() {
    return title;
  }

  public String getContentHash() {
    return contentHash;
  }

  public int getChunkCount() {
    return chunkCount;
  }

  public Instant getLastIngestedAt() {
    return lastIngestedAt;
  }

  @Override
  public boolean equals(Object o) {
    return this == o || (o instanceof DocPage p && getId() != null && getId().equals(p.getId()));
  }

  @Override
  public int hashCode() {
    return DocPage.class.hashCode();
  }
}
