package com.docsia.docsia.conversation;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "message")
public class Message {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "conversation_id", nullable = false)
  private Conversation conversation;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private MessageRole role;

  @Column(nullable = false, columnDefinition = "text")
  private String content;

  @Column(name = "standalone_question", columnDefinition = "text")
  private String standaloneQuestion;

  /** JSON des sources citées (sérialisé par la couche service). */
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(columnDefinition = "jsonb")
  private String sources;

  @Column(name = "technology_slug")
  private String technologySlug;

  @Column private String version;

  @Column private Boolean answered;

  @Column(name = "latency_ms")
  private Integer latencyMs;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Message() {}

  public static Message user(Conversation conversation, String content, Instant now) {
    Message m = new Message();
    m.conversation = Objects.requireNonNull(conversation, "conversation");
    m.role = MessageRole.USER;
    m.content = Objects.requireNonNull(content, "content");
    m.createdAt = Objects.requireNonNull(now, "now");
    return m;
  }

  public static Message assistant(
      Conversation conversation,
      String content,
      String sourcesJson,
      String technologySlug,
      String version,
      boolean answered,
      int latencyMs,
      Instant now) {
    Message m = new Message();
    m.conversation = Objects.requireNonNull(conversation, "conversation");
    m.role = MessageRole.ASSISTANT;
    m.content = Objects.requireNonNull(content, "content");
    m.sources = sourcesJson;
    m.technologySlug = technologySlug;
    m.version = version;
    m.answered = answered;
    m.latencyMs = latencyMs;
    m.createdAt = Objects.requireNonNull(now, "now");
    return m;
  }

  /** Question autonome reformulée (messages USER). */
  public void rewrittenAs(String standaloneQuestion) {
    this.standaloneQuestion = standaloneQuestion;
  }

  public UUID getId() {
    return id;
  }

  public Conversation getConversation() {
    return conversation;
  }

  public MessageRole getRole() {
    return role;
  }

  public String getContent() {
    return content;
  }

  public String getStandaloneQuestion() {
    return standaloneQuestion;
  }

  public String getSources() {
    return sources;
  }

  public String getTechnologySlug() {
    return technologySlug;
  }

  public String getVersion() {
    return version;
  }

  public Boolean getAnswered() {
    return answered;
  }

  public Integer getLatencyMs() {
    return latencyMs;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  @Override
  public boolean equals(Object o) {
    return this == o || (o instanceof Message m && getId() != null && getId().equals(m.getId()));
  }

  @Override
  public int hashCode() {
    return Message.class.hashCode();
  }
}
