package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import java.util.List;

/**
 * Relevé lu, prêt à valider.
 *
 * @param lines           opérations jamais vues, dans l'ordre du relevé
 * @param alreadyImported opérations déjà traitées lors d'un import précédent (non renvoyées)
 */
public record StatementPreview(List<PreviewLine> lines, int alreadyImported) {
}
