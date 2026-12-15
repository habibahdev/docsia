package com.docsia.docsia.conversation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ConversationPurgeScheduler {
  private static final Logger log = LoggerFactory.getLogger(ConversationPurgeScheduler.class);

  private final ConversationService conversationService;

  public ConversationPurgeScheduler(ConversationService conversationService) {
    this.conversationService = conversationService;
  }

  @Scheduled(cron = "${docsia.conversation.purge-cron:0 30 3 * * *}")
  public void purge() {
    int deleted = conversationService.purgeExpired();
    log.info("Conversations expirées supprimées : {}", deleted);
  }
}
