package com.docsia.docsia.conversation;

import java.time.Instant;
import java.util.UUID;

/** Message tel qu'exposé par GET /conversations/{id}/messages ; sources JSON brut. */
public record MessageView(
    UUID id,
    MessageRole role,
    String content,
    String sources,
    Boolean answered,
    Instant createdAt) {
  static MessageView from(Message m) {
    return new MessageView(
        m.getId(), m.getRole(), m.getContent(), m.getSources(), m.getAnswered(), m.getCreatedAt());
  }
}
