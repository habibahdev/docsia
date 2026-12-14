package com.docsia.docsia.conversation;

import java.awt.print.Pageable;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, UUID> {
  List<Message> findByConversationIdOrderByCreatedAtAsc(UUID conversationId);

  /** Fenêtre glissante : passer PageRequest.of(0, windowSize), puis inverser la liste. */
  List<Message> findByConversationIdOrderByCreatedAtDesc(UUID conversationId, Pageable pageable);

  long countByConversationId(UUID conversationId);
}
