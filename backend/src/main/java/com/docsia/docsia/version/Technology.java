package com.docsia.docsia.version;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "technology")
public class Technology {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false, unique = true)
  private String slug;

  @Column(nullable = false)
  private String name;

  @Column(columnDefinition = "text")
  private String description;

  @Column(nullable = false)
  private boolean enabled = true;

  @Column(nullable = false, name = "created_at", updatable = false)
  private Instant createdAt;

  protected Technology() {}

  public Technology(String slug, String name, String description, Instant now) {
    this.slug = Objects.requireNonNull(slug, "slug");
    this.name = Objects.requireNonNull(name, "name");
    this.description = description;
    this.createdAt = Objects.requireNonNull(now, "now");
  }

  public void enable() {
    this.enabled = true;
  }

  public void disable() {
    this.enabled = false;
  }

  public UUID getId() {
    return id;
  }

  public String getSlug() {
    return slug;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public boolean isEnabled() {
    return enabled;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  @Override
  public boolean equals(Object o) {
    return this == o || (o instanceof Technology t && getId() != null && getId().equals(t.getId()));
  }

  @Override
  public int hashCode() {
    return Technology.class.hashCode();
  }
}
