package com.docsia.docsia.conversation;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ConversationController.class)
public class ConversationControllerTest {
  private static final UUID ID = UUID.fromString("3f0c1c9e-8a4d-4b7e-9d52-1c2a6f0b7e11");
  private static final Instant CREATED = Instant.parse("2026-12-13T09:00:00Z");

  @Autowired private MockMvc mockMvc;

  @MockitoBean private ConversationService conversationService;

  @Test
  void messages_returnsTheHistoryWithSourcesAsJsonAndNoStoreCaching() throws Exception {
    when(conversationService.history(ID))
        .thenReturn(
            List.of(
                new MessageView(
                    UUID.randomUUID(), MessageRole.USER, "Question", null, null, CREATED),
                new MessageView(
                    UUID.randomUUID(),
                    MessageRole.ASSISTANT,
                    "Réponse",
                    "[{\"id\":\"S1\",\"title\":\"IoC Container\"}]",
                    true,
                    CREATED)));

    mockMvc
        .perform(get("/api/v1/conversations/{id}/messages", ID))
        .andExpect(status().isOk())
        .andExpect(header().string("Cache-Control", "no-store"))
        .andExpect(jsonPath("$[0].role").value("USER"))
        .andExpect(jsonPath("$[1].role").value("ASSISTANT"))
        .andExpect(jsonPath("$[1].answered").value(true))
        .andExpect(jsonPath("$[1].sources[0].id").value("S1"))
        .andExpect(jsonPath("$[1].createdAt").value("2026-12-13T09:00:00Z"));
  }

  @Test
  void messages_unknownOrExpiredConversation_returns404Problem() throws Exception {
    when(conversationService.history(ID)).thenThrow(new ConversationNotFoundException());

    mockMvc
        .perform(get("/api/v1/conversations/{id}/messages", ID))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.type").value("urn:docsia:error:conversation-not-found"));
  }

  @Test
  void messages_invalidUuid_returnsAValidationProblem() throws Exception {
    mockMvc
        .perform(get("/api/v1/conversations/pas-un-uuid/messages"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.type").value("urn:docsia:error:validation"));
  }

  @Test
  void delete_returns204() throws Exception {
    doNothing().when(conversationService).delete(ID);

    mockMvc.perform(delete("/api/v1/conversations/{id}", ID)).andExpect(status().isNoContent());

    verify(conversationService).delete(ID);
  }

  @Test
  void delete_invalidUuid_returnsAValidationProblem() throws Exception {
    mockMvc
        .perform(delete("/api/v1/conversations/pas-un-uuid"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.type").value("urn:docsia:error:validation"));
  }
}
