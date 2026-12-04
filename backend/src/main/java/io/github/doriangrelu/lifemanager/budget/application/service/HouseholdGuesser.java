package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Confidence;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Propose la catégorie d'une dépense d'un foyer, dans cet ordre : règle exacte du commerçant (sûre), modèle confiant
 * (probable), règle de départ (probable), modèle hésitant (à vérifier), sinon rien (à classer).
 *
 * @param rules règles apprises : clé du commerçant → catégorie
 * @param model modèle entraîné sur les dépenses classées du foyer
 * @param seeds règles de départ : mot du commerçant → catégorie du foyer
 */
public record HouseholdGuesser(Map<String, UUID> rules, CategoryModel model, Map<String, UUID> seeds) {

    public HouseholdGuesser {
        rules = Map.copyOf(rules);
        seeds = Map.copyOf(seeds);
    }

    /** Proposition pour une dépense ; le libellé absent est remplacé par la clé du commerçant. */
    public CategoryGuess guess(String merchantKey, String label) {
        var key = merchantKey == null ? "" : merchantKey;
        var rule = rules.get(key);
        if (rule != null) {
            return CategoryGuess.rule(rule);
        }
        var guess = model.guess(label == null || label.isBlank() ? key : label);
        if (guess.confidence() == Confidence.LIKELY) {
            return guess;
        }
        var words = List.of(key.split(" "));
        return seeds.entrySet().stream()
                .filter(seed -> words.contains(seed.getKey()))
                .findFirst()
                .map(seed -> CategoryGuess.seed(seed.getValue(), seed.getKey()))
                .orElse(guess);
    }
}
