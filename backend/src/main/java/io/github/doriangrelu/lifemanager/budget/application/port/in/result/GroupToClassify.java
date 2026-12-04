package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;

import java.util.List;
import java.util.UUID;

/**
 * Commerçant à classer, la catégorie que l'appli propose pour lui, et le nom de catégorie à créer qu'elle suggère.
 *
 * @param family       nom de la famille reconnue (« Assurances » pour GMF), ou {@code null}
 * @param alternatives jusqu'à 4 autres catégories probables (classement à la chaîne)
 */
public record GroupToClassify(UnclassifiedGroup group, CategoryGuess guess, String family, List<UUID> alternatives) {

    public GroupToClassify {
        alternatives = List.copyOf(alternatives);
    }
}
