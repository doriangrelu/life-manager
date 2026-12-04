package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ApplySuggestion;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ApplySuggestionCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.SuggestionApplied;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.CategoryResolver;
import io.github.doriangrelu.lifemanager.budget.application.service.CategorySuggestions;
import io.github.doriangrelu.lifemanager.budget.application.service.MerchantClassifier;
import io.github.doriangrelu.lifemanager.budget.application.service.UnclassifiedExpenses;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

/**
 * Accepte une suggestion : la catégorie de la famille est créée (ou réutilisée, réactivée), les commerçants en
 * « Autre » de cette famille y sont rangés et leurs règles apprises.
 */
@Singleton
class ApplySuggestionUseCase implements ApplySuggestion {

    private final BudgetAccess access;
    private final UnclassifiedExpenses unclassified;
    private final CategoryResolver resolver;
    private final MerchantClassifier classifier;

    ApplySuggestionUseCase(BudgetAccess access, UnclassifiedExpenses unclassified, CategoryResolver resolver,
                           MerchantClassifier classifier) {
        this.access = access;
        this.unclassified = unclassified;
        this.resolver = resolver;
        this.classifier = classifier;
    }

    @Override
    @Transactional(transactionManager = "budget")
    public SuggestionApplied apply(ApplySuggestionCommand command) {
        var household = access.householdOfMember(command.householdId(), command.requesterId());
        var family = CategoryFamilies.named(command.family())
                .orElseThrow(() -> new InvalidValueException("Suggestion inconnue"));
        var groups = CategorySuggestions.groupsOf(family, unclassified.groups(household));
        if (groups.isEmpty()) {
            throw new InvalidValueException("Plus rien à ranger dans « " + family.name() + " »");
        }
        var target = resolver.resolve(household, CategoryKind.EXPENSE, null, family.name());
        int classified = groups.stream().mapToInt(group -> classifier.classify(household, group, target, true)).sum();
        return new SuggestionApplied(target.value(), classified);
    }
}
