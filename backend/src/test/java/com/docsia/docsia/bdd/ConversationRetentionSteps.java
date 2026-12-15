package com.docsia.docsia.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import com.docsia.docsia.common.DomainException;
import com.docsia.docsia.conversation.Conversation;
import com.docsia.docsia.version.*;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Soit;
import java.time.Instant;

public class ConversationRetentionSteps {
  private static final Instant NOW = Instant.parse("2026-12-13T09:00:00Z");
  private int retentionDays = 30;
  private Conversation conversation;
  private Conversation other;
  private DomainException error;

  @Soit("une durée de rétention de {int} jours")
  public void uneDureeDeRetention(int days) {
    retentionDays = days;
  }

  @Soit("une conversation démarrée le {string}")
  public void uneConversationDemarreeLe(String instant) {
    conversation = Conversation.start(Instant.parse(instant), retentionDays);
  }

  @Quand("le visiteur pose une question le {string}")
  public void leVisiteurPoseUneQuestionLe(String instant) {
    conversation.touch(Instant.parse(instant), retentionDays);
  }

  @Alors("la conversation est active le {string}")
  public void laConversationEstActive(String instant) {
    assertThat(conversation.isExpiredAt(Instant.parse(instant))).isFalse();
  }

  @Et("la conversation est expirée le {string}")
  public void laConversationEstExpiree(String instant) {
    assertThat(conversation.isExpiredAt(Instant.parse(instant))).isTrue();
  }

  @Quand("je démarre deux conversations")
  public void jeDemarreDeuxConversations() {
    conversation = Conversation.start(NOW, retentionDays);
    other = Conversation.start(NOW, retentionDays);
  }

  @Alors("leurs identifiants sont différents")
  public void leursIdentifiantsSontDifferents() {
    assertThat(conversation.getId()).isNotNull().isNotEqualTo(other.getId());
  }

  @Quand("le visiteur choisit {string} en version {string}")
  public void leVisiteurChoisit(String technology, String version) {
    conversation.changeScope(technology, version);
  }

  @Quand("le visiteur choisit la version {string} sans technologie")
  public void leVisiteurChoisitLaVersionSansTechnologie(String version) {
    try {
      conversation.changeScope(null, version);
    } catch (DomainException e) {
      error = e;
    }
  }

  @Alors("la conversation mémorise {string} en version {string}")
  public void laConversationMemorise(String technology, String version) {
    assertThat(conversation.getTechnologySlug()).isEqualTo(technology);
    assertThat(conversation.getVersion()).isEqualTo(version);
  }

  @Alors("le choix est refusé avec le motif {string}")
  public void leChoixEstRefuse(String code) {
    assertThat(error).isNotNull();
    assertThat(error.code()).isEqualTo(code);
  }
}
