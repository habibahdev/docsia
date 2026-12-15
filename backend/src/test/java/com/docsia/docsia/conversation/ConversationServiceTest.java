package com.docsia.docsia.conversation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.docsia.docsia.version.VersionRequiresTechnologyException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
public class ConversationServiceTest {
  private static final Instant NOW = Instant.parse("2026-12-13T09:00:00Z");
  private static final AssistantReply REPLY =
      new AssistantReply("answer", "[]", "spring-boot", "4.1", true, 1200);

  @Mock private ConversationRepository conversations;

  @Mock private MessageRepository messages;

  private ConversationService service;

  @BeforeEach
  void setUp() {
    service =
        new ConversationService(
            conversations,
            messages,
            new ConversationProperties(30, 10, 12),
            Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void open_withoutId_createsAConversationExpiringAfterTheRetentionPeriod() {
    when(conversations.save(any(Conversation.class))).thenAnswer(call -> call.getArgument(0));

    ConversationState state = service.open(null);

    ArgumentCaptor<Conversation> saved = ArgumentCaptor.forClass(Conversation.class);
    verify(conversations).save(saved.capture());
    Instant limit = NOW.plus(Duration.ofDays(30));
    assertThat(state.id()).isEqualTo(saved.getValue().getId());
    assertThat(saved.getValue().isExpiredAt(limit.minusSeconds(1))).isFalse();
    assertThat(saved.getValue().isExpiredAt(limit)).isTrue();
  }

  @Test
  void open_withExpiredOrUnknownId_throwsNotFound() {
    UUID id = UUID.randomUUID();
    when(conversations.findByIdAndExpiresAtAfter(id, NOW)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.open(id)).isInstanceOf(ConversationNotFoundException.class);
  }

  @Test
  void addUserMessage_storesTheStandaloneQuestionAndExtendsTheConversation() {
    Conversation conversation = activeConversation(Duration.ofDays(10));

    service.addUserMessage(
        conversation.getId(),
        "Et avec Spring Boot ?",
        "Comment fonctionne la DI avec Spring Boot ?");

    ArgumentCaptor<Message> saved = ArgumentCaptor.forClass(Message.class);
    verify(messages).save(saved.capture());
    assertThat(saved.getValue().getRole()).isEqualTo(MessageRole.USER);
    assertThat(saved.getValue().getStandaloneQuestion())
        .isEqualTo("Comment fonctionne la DI avec Spring Boot ?");
    assertThat(conversation.isExpiredAt(NOW.plus(Duration.ofDays(29)))).isFalse();
  }

  @Test
  void addAssistantMessage_returnsTheMessageId() {
    Conversation conversation = activeConversation(Duration.ofDays(1));
    UUID messageId = UUID.randomUUID();
    when(messages.save(any(Message.class)))
        .thenAnswer(
            call -> {
              Message message = call.getArgument(0);
              ReflectionTestUtils.setField(message, "id", messageId);
              return message;
            });

    assertThat(service.addAssistantMessage(conversation.getId(), REPLY)).isEqualTo(messageId);
  }

  @Test
  void context_returnsTheWindowInChronologicalOrderWithTheScope() {
    Conversation conversation = activeConversation(Duration.ofDays(1));
    conversation.changeScope("spring-boot", "4.1");
    conversation.updateSummary("Résumé");
    Message first = Message.user(conversation, "q1", NOW.minusSeconds(30));
    Message second = Message.assistant(conversation, REPLY, NOW.minusSeconds(20));
    Message third = Message.user(conversation, "q2", NOW.minusSeconds(10));
    when(messages.findByConversationIdOrderByCreatedAtDesc(
            conversation.getId(), PageRequest.of(0, 10)))
        .thenReturn(List.of(third, second, first));
    when(messages.countByConversationId(conversation.getId())).thenReturn(3L);

    ConversationContext context = service.context(conversation.getId());

    assertThat(context.recentTurns())
        .extracting(ChatTurn::content)
        .containsExactly("q1", "answer", "q2");
    assertThat(context.summary()).isEqualTo("Résumé");
    assertThat(context.state().technologySlug()).isEqualTo("spring-boot");
    assertThat(context.state().version()).isEqualTo("4.1");
    assertThat(context.summaryDue()).isFalse();
  }

  @ParameterizedTest
  @CsvSource({"12,false", "13,true"})
  void context_summaryIsDueOnlyBeyondTheThreshold(long messageCount, boolean expectedDue) {
    Conversation conversation = activeConversation(Duration.ofDays(1));
    when(messages.findByConversationIdOrderByCreatedAtDesc(
            conversation.getId(), PageRequest.of(0, 10)))
        .thenReturn(List.of());
    when(messages.countByConversationId(conversation.getId())).thenReturn(messageCount);

    assertThat(service.context(conversation.getId()).summaryDue()).isEqualTo(expectedDue);
  }

  @Test
  void changeScope_versionWithoutTechnology_isRefused() {
    Conversation conversation = activeConversation(Duration.ofDays(1));

    assertThatThrownBy(() -> service.changeScope(conversation.getId(), null, "4.0"))
        .isInstanceOf(VersionRequiresTechnologyException.class);
  }

  @Test
  void delete_isIdempotent() {
    UUID id = UUID.randomUUID();
    when(conversations.existsById(id)).thenReturn(false);

    service.delete(id);

    verify(conversations, never()).deleteById(any());
  }

  @Test
  void purgeExpired_returnsTheNumberOfDeletedConversations() {
    when(conversations.deleteExpired(NOW)).thenReturn(4);

    assertThat(service.purgeExpired()).isEqualTo(4);
  }

  private Conversation activeConversation(Duration age) {
    Conversation conversation = Conversation.start(NOW.minus(age), 30);
    when(conversations.findByIdAndExpiresAtAfter(conversation.getId(), NOW))
        .thenReturn(Optional.of(conversation));
    return conversation;
  }
}
