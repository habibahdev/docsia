package com.docsia.docsia.conversation;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ConversationService {
  private final ConversationRepository conversations;
  private final MessageRepository messages;
  private final ConversationProperties properties;
  private final Clock clock;

  public ConversationService(
      ConversationRepository conversations,
      MessageRepository messages,
      ConversationProperties properties,
      Clock clock) {
    this.conversations = conversations;
    this.messages = messages;
    this.properties = properties;
    this.clock = clock;
  }

  /**
   * Sans identifiant : nouvelle conversation. Avec identifiant : doit exister et ne pas être
   * expirée.
   */
  public ConversationState open(UUID conversationId) {
    if (conversationId == null) {
      Conversation created =
          conversations.save(Conversation.start(clock.instant(), properties.retentionDays()));
      return stateOf(created);
    }
    return stateOf(requireActive(conversationId));
  }

  /** Mémorise la portée choisie : le visiteur n'a pas à la répéter. */
  public ConversationState changeScope(UUID conversationId, String technologySlug, String version) {
    Conversation conversation = requireActive(conversationId);
    conversation.changeScope(technologySlug, version);
    return stateOf(conversation);
  }

  public void addUserMessage(UUID conversationId, String content, String standaloneQuestion) {
    Conversation conversation = requireActive(conversationId);
    Instant now = clock.instant();
    Message message = Message.user(conversation, content, now);
    message.rewrittenAs(standaloneQuestion);
    messages.save(message);
    conversation.touch(now, properties.retentionDays());
  }

  /** Retourne l'identifiant du message, destiné à l'événement SSE « meta ». */
  public UUID addAssistantMessage(UUID conversationId, AssistantReply reply) {
    Conversation conversation = requireActive(conversationId);
    Instant now = clock.instant();
    Message saved = messages.save(Message.assistant(conversation, reply, now));
    conversation.touch(now, properties.retentionDays());
    return saved.getId();
  }

  /** Fenêtre glissante : les derniers messages, en ordre chronologique, plus le résumé. */
  @Transactional(readOnly = true)
  public ConversationContext context(UUID conversationId) {
    Conversation conversation = requireActive(conversationId);
    List<Message> latest =
        new ArrayList<>(
            messages.findByConversationIdOrderByCreatedAtDesc(
                conversationId, PageRequest.of(0, properties.windowSize())));
    Collections.reverse(latest);
    List<ChatTurn> turns =
        latest.stream().map(m -> new ChatTurn(m.getRole(), m.getContent())).toList();
    boolean summaryDue =
        messages.countByConversationId(conversationId) > properties.summaryThreshold();
    return new ConversationContext(
        stateOf(conversation), conversation.getSummary(), turns, summaryDue);
  }

  @Transactional(readOnly = true)
  public List<MessageView> history(UUID conversationId) {
    requireActive(conversationId);
    return messages.findByConversationIdOrderByCreatedAtAsc(conversationId).stream()
        .map(MessageView::from)
        .toList();
  }

  public void updateSummary(UUID conversationId, String summary) {
    requireActive(conversationId).updateSummary(summary);
  }

  /** Idempotent : supprimer une conversation absente ne lève pas d'erreur. */
  public void delete(UUID conversationId) {
    if (conversations.existsById(conversationId)) {
      conversations.deleteById(conversationId);
    }
  }

  /** Supprime les conversations expirées (messages en cascade) ; retourne leur nombre. */
  public int purgeExpired() {
    return conversations.deleteExpired(clock.instant());
  }

  private Conversation requireActive(UUID conversationId) {
    return conversations
        .findByIdAndExpiresAtAfter(conversationId, clock.instant())
        .orElseThrow(ConversationNotFoundException::new);
  }

  private ConversationState stateOf(Conversation conversation) {
    return new ConversationState(
        conversation.getId(), conversation.getTechnologySlug(), conversation.getVersion());
  }
}
