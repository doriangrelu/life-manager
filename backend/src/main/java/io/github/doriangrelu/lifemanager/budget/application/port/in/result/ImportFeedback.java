package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import java.time.Instant;

/**
 * Bilan d'un import de relevé.
 *
 * @param proposed nombre de dépenses pour lesquelles l'appli proposait une catégorie
 * @param accepted nombre de propositions gardées telles quelles
 */
public record ImportFeedback(Instant importedAt, int proposed, int accepted) {
}
