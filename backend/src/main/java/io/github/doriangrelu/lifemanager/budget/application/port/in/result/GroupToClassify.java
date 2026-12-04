package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;

/** Commerçant à classer et la catégorie que l'appli propose pour lui. */
public record GroupToClassify(UnclassifiedGroup group, CategoryGuess guess) {
}
