package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.GetClassification;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ClassificationOverview;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.GroupToClassify;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.LearnedRule;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.CategoryGuesser;
import io.github.doriangrelu.lifemanager.budget.application.service.CategorySuggestions;
import io.github.doriangrelu.lifemanager.budget.application.service.UnclassifiedExpenses;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.util.Map;
import java.util.UUID;

/** Vue du classement : commerçants à classer avec la proposition de l'appli, règles, derniers imports, suggestions. */
@Singleton
class GetClassificationUseCase implements GetClassification {

    private static final int RECENT_IMPORTS = 5;

    private final BudgetAccess access;
    private final UnclassifiedExpenses unclassified;
    private final CategoryGuesser guesser;
    private final CategorySuggestions suggestions;
    private final ClassificationData data;

    GetClassificationUseCase(BudgetAccess access, UnclassifiedExpenses unclassified, CategoryGuesser guesser,
                             CategorySuggestions suggestions, ClassificationData data) {
        this.access = access;
        this.unclassified = unclassified;
        this.guesser = guesser;
        this.suggestions = suggestions;
        this.data = data;
    }

    @Override
    @Transactional(transactionManager = "budget", readOnly = true)
    public ClassificationOverview get(String requesterId, UUID householdId) {
        var household = access.householdOfMember(householdId, requesterId);
        var groups = unclassified.groups(household);
        var proposer = guesser.forHousehold(household);
        // Un groupe « à vérifier » a déjà sa catégorie : on la propose telle quelle.
        var toClassify = groups.stream().map(group -> new GroupToClassify(group, group.toReview()
                ? CategoryGuess.rule(group.categoryId()) : proposer.guess(group.key(), group.label()),
                CategoryFamilies.of(group.key()).map(CategoryFamilies.Family::name).orElse(null))).toList();
        var rules = proposer.rules().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(rule -> new LearnedRule(rule.getKey(), rule.getValue())).toList();
        return new ClassificationOverview(toClassify, rules, data.recentFeedback(household, RECENT_IMPORTS),
                suggestions.of(household, groups));
    }
}
