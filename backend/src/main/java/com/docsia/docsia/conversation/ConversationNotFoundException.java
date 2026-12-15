package com.docsia.docsia.conversation;

import com.docsia.docsia.common.DomainException;

public class ConversationNotFoundException extends DomainException {
  public ConversationNotFoundException(String message) {
    super("conversation-not-found", "Conversation introuvable ou expirée.");
  }
}
