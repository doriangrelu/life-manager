package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Confidence;

import java.util.Map;
import java.util.UUID;

/**
 * Propose la catégorie d'une dépense d'un foyer, dans cet ordre : règle exacte du commerçant (sûre), modèle confiant
 * (probable), connaissances de départ (famille reconnue reliée à une catégorie du foyer : probable), modèle hésitant
 * (à vérifier), sinon rien (à classer).
 *
 * @param rules    règles apprises : clé du commerçant → catégorie
 * @param model    modèle entraîné sur les dépenses classées du foyer
 * @param families nom de famille → catégorie du foyer qui lui correspond
 */
public record HouseholdGuesser(Map<String, UUID> rules, CategoryModel model, Map<String, UUID> families) {

    public HouseholdGuesser {
        rules = Map.copyOf(rules);
        families = Map.copyOf(families);
    }

    /** Proposition pour une dépense ; le libellé absent est remplacé par la clé du commerçant. */
    public CategoryGuess guess(String merchantKey, String label) {
        var key = merchantKey == null ? "" : merchantKey;
        var rule = rules.get(key);
        if (rule != null) {
            return CategoryGuess.rule(rule);
        }
        var guess = model.guess(label == null || label.isBlank() ? key : label);
        return guess.confidence() == Confidence.LIKELY ? guess : fromFamilies(key, guess);
    }

    // Première famille reconnue reliée à une catégorie du foyer. Une enseigne connue est « probable » ; un mot
    // générique reste « à vérifier » et ne passe qu'après une hésitation du modèle.
    private CategoryGuess fromFamilies(String key, CategoryGuess modelGuess) {
        var match = CategoryFamilies.matching(key).stream()
                .filter(m -> families.containsKey(m.family().name()))
                .findFirst();
        if (match.isEmpty() || (match.get().weak() && modelGuess.confidence() != Confidence.NONE)) {
            return modelGuess;
        }
        var category = families.get(match.get().family().name());
        return match.get().weak() ? CategoryGuess.hint(category, match.get().term())
                : CategoryGuess.seed(category, match.get().term());
    }
}
