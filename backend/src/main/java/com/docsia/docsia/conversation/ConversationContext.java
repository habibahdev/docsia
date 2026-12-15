package com.docsia.docsia.conversation;

import java.util.List;

/**
 * Contexte injecté dans le prompt. À lire avant d'enregistrer la question courante : recentTurns ne
 * contient alors que les échanges précédents.
 *
 * @param summaryDue vrai quand l'historique dépasse le seuil de résumé
 */
public record ConversationContext(
    ConversationState state, String summary, List<ChatTurn> recentTurns, boolean summaryDue) {}
