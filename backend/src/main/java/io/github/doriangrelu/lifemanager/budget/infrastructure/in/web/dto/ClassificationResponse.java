package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.CategorySuggestion;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ClassificationOverview;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.GroupToClassify;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportFeedback;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.LearnedRule;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Classement d'un foyer : à classer, règles apprises, derniers imports et suggestions de catégories. */
@Serdeable
public record ClassificationResponse(List<Group> groups, List<Rule> rules, List<Import> imports,
                                     List<Suggestion> suggestions) {

    public static ClassificationResponse from(ClassificationOverview overview) {
        return new ClassificationResponse(overview.groups().stream().map(Group::from).toList(),
                overview.rules().stream().map(Rule::from).toList(),
                overview.imports().stream().map(Import::from).toList(),
                overview.suggestions().stream().map(Suggestion::from).toList());
    }

    /**
     * Commerçant à classer.
     *
     * @param toReview   vrai s'il s'agit de confirmer la catégorie actuelle (proposition à vérifier d'un import)
     * @param categoryId catégorie actuelle de sa dépense la plus récente
     * @param guess      catégorie proposée par l'appli (niveau NONE si rien)
     * @param family       nom de catégorie à créer suggéré (famille reconnue), ou {@code null}
     * @param alternatives jusqu'à 4 autres catégories probables
     * @param monthly      revient chaque mois avec un montant proche
     * @param expenseIds   dépenses du groupe (pour annuler un classement)
     */
    @Serdeable
    public record Group(String key, @Nullable String label, int count, long totalCents, LocalDate lastDay,
                        boolean toReview, UUID categoryId, GuessResponse guess, @Nullable String family,
                        List<UUID> alternatives, boolean monthly, List<UUID> expenseIds) {

        static Group from(GroupToClassify item) {
            var group = item.group();
            return new Group(group.key(), group.label(), group.count(), group.totalCents(), group.lastDay(),
                    group.toReview(), group.categoryId(), GuessResponse.from(item.guess()), item.family(),
                    item.alternatives(), group.monthly(), group.expenseIds());
        }
    }

    /** Règle apprise : clé du commerçant et catégorie. */
    @Serdeable
    public record Rule(String key, UUID categoryId) {

        static Rule from(LearnedRule rule) {
            return new Rule(rule.key(), rule.categoryId());
        }
    }

    /** Bilan d'un import : propositions faites, gardées, et part gardée en pour cent entier. */
    @Serdeable
    public record Import(Instant importedAt, int proposed, int accepted, int percent) {

        private static final int HUNDRED = 100;

        static Import from(ImportFeedback feedback) {
            return new Import(feedback.importedAt(), feedback.proposed(), feedback.accepted(),
                    feedback.accepted() * HUNDRED / feedback.proposed());
        }
    }

    /** Catégorie suggérée ; {@code existingCategoryId} si le foyer l'a déjà. */
    @Serdeable
    public record Suggestion(String family, @Nullable UUID existingCategoryId, int count, List<String> merchants) {

        static Suggestion from(CategorySuggestion suggestion) {
            return new Suggestion(suggestion.family(), suggestion.existingCategoryId(), suggestion.count(),
                    suggestion.merchants());
        }
    }
}
