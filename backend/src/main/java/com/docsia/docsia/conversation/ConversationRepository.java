package com.docsia.docsia.conversation;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {
  /** Une conversation expirée est traitée comme inexistante (404). */
  Optional<Conversation> findByIdAndExpiresAtAfter(UUID id, Instant now);

  /** Purge planifiée ; les messages partent en cascade (ON DELETE CASCADE). */
  @Modifying
  @Query("delete from Conversation c where c.expiresAt < :now")
  int deleteExpired(@Param("now") Instant now);
}
