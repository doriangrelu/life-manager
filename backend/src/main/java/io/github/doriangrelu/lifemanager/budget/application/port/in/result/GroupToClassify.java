package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;

/**
 * Commerçant à classer, la catégorie que l'appli propose pour lui, et le nom de catégorie à créer qu'elle suggère.
 *
 * @param family nom de la famille reconnue (« Assurances » pour GMF), ou {@code null}
 */
public record GroupToClassify(UnclassifiedGroup group, CategoryGuess guess, String family) {
}
