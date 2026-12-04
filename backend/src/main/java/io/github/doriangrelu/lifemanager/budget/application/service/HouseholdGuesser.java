package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.UnclassifiedGroup;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Confidence;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Propose la catégorie d'une dépense d'un foyer, dans cet ordre : règle exacte du commerçant (sûre), modèle confiant
 * (probable), connaissances de départ (famille reconnue reliée à une catégorie du foyer : probable), modèle hésitant
 * (à vérifier), sinon rien (à classer).
 *
 * @param rules    règles apprises : clé du commerçant → catégorie
 * @param model    modèle entraîné sur les dépenses classées du foyer
 * @param families nom de famille → catégorie du foyer qui lui correspond
 * @param active   catégories actives du foyer hors « Autre », dernier recours des autres catégories à proposer
 */
public record HouseholdGuesser(Map<String, UUID> rules, CategoryModel model, Map<String, UUID> families,
                               List<UUID> active) {

    private static final int ALTERNATIVES = 4;
    private static final String SUBSCRIPTIONS = "Abonnements";

    public HouseholdGuesser {
        rules = Map.copyOf(rules);
        families = Map.copyOf(families);
        active = List.copyOf(active);
    }

    public HouseholdGuesser(Map<String, UUID> rules, CategoryModel model, Map<String, UUID> families) {
        this(rules, model, families, List.of());
    }

    /** Proposition pour une dépense ; le libellé absent est remplacé par la clé du commerçant. */
    public CategoryGuess guess(String merchantKey, String label) {
        return guess(merchantKey, label, 0);
    }

    /** Idem, avec le montant (en centimes, 0 si inconnu) comme indice de plus. */
    public CategoryGuess guess(String merchantKey, String label, long amountCents) {
        var key = merchantKey == null ? "" : merchantKey;
        var rule = rules.get(key);
        if (rule != null) {
            return CategoryGuess.rule(rule);
        }
        var guess = model.guess(textOf(key, label), amountCents);
        return guess.confidence() == Confidence.LIKELY ? guess : fromFamilies(key, guess);
    }

    /**
     * Proposition pour un commerçant à classer. Un groupe « à vérifier » a déjà sa catégorie : on la propose telle
     * quelle. Un commerçant qui revient chaque mois, sans autre idée, est proposé en abonnement (à vérifier).
     */
    public CategoryGuess forGroup(UnclassifiedGroup group) {
        if (group.toReview()) {
            return CategoryGuess.rule(group.categoryId());
        }
        var guess = guess(group.key(), group.label(), group.averageCents());
        var subscriptions = families.get(SUBSCRIPTIONS);
        if (guess.confidence() == Confidence.NONE && group.monthly() && subscriptions != null) {
            return CategoryGuess.hint(subscriptions, null);
        }
        return guess;
    }

    /**
     * Jusqu'à 4 autres catégories à proposer : les plus probables selon le modèle, la famille reconnue, les plus
     * utilisées du foyer, puis ses autres catégories.
     */
    public List<UUID> alternatives(UnclassifiedGroup group, UUID proposed) {
        var ranked = model.ranking(textOf(group.key(), group.label()), group.averageCents());
        var family = CategoryFamilies.of(group.key()).map(f -> families.get(f.name())).stream();
        var all = new LinkedHashSet<UUID>();
        Stream.of(ranked.stream(), family, model.popular().stream(), active.stream()).flatMap(s -> s)
                .filter(Objects::nonNull).filter(id -> !id.equals(proposed)).forEach(all::add);
        return all.stream().limit(ALTERNATIVES).toList();
    }

    private static String textOf(String key, String label) {
        return label == null || label.isBlank() ? key : label;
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
