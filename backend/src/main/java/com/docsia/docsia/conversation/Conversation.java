package com.docsia.docsia.conversation;

import com.docsia.docsia.version.VersionPolicy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "conversation")
public class Conversation {
  @Id private UUID id;

  @Column(name = "technology_slug")
  private String technologySlug;

  @Column private String version;

  @Column(columnDefinition = "text")
  private String summary;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "last_activity_at", nullable = false)
  private Instant lastActivityAt;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  protected Conversation() {}

  /** Identifiant UUID v4 aléatoire : il fait office de jeton d'accès (ADR-004). */
  public static Conversation start(Instant now, int retentionDays) {
    Conversation c = new Conversation();
    c.id = UUID.randomUUID();
    c.createdAt = Objects.requireNonNull(now, "now");
    c.touch(now, retentionDays);
    return c;
  }

  /** Toute activité repousse l'expiration. */
  public void touch(Instant now, int retentionDays) {
    this.lastActivityAt = now;
    this.expiresAt = now.plus(Duration.ofDays(retentionDays));
  }

  public boolean isExpiredAt(Instant now) {
    return !now.isBefore(expiresAt);
  }

  /** Mémorise la portée choisie : le visiteur n'a pas à la répéter. */
  public void changeScope(String technologySlug, String version) {
    VersionPolicy.requireTechnologyWhenVersionGiven(technologySlug, version);
    this.technologySlug = technologySlug;
    this.version = version;
  }

  public void updateSummary(String summary) {
    this.summary = summary;
  }

  public UUID getId() {
    return id;
  }

  public String getTechnologySlug() {
    return technologySlug;
  }

  public String getVersion() {
    return version;
  }

  public String getSummary() {
    return summary;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getLastActivityAt() {
    return lastActivityAt;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  @Override
  public boolean equals(Object o) {
    return this == o
        || (o instanceof Conversation c && getId() != null && getId().equals(c.getId()));
  }

  @Override
  public int hashCode() {
    return Conversation.class.hashCode();
  }
}
