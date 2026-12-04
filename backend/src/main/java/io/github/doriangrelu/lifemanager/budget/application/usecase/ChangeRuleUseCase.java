package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ChangeRule;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.RuleCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.MerchantClassifier;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

/** Change la catégorie d'une règle apprise ; les dépenses déjà classées ne bougent pas. */
@Singleton
class ChangeRuleUseCase implements ChangeRule {

    private final BudgetAccess access;
    private final CategoryRepository categories;
    private final MerchantClassifier classifier;

    ChangeRuleUseCase(BudgetAccess access, CategoryRepository categories, MerchantClassifier classifier) {
        this.access = access;
        this.categories = categories;
        this.classifier = classifier;
    }

    @Override
    @Transactional(transactionManager = "budget")
    public void change(RuleCommand command) {
        var household = access.householdOfMember(command.householdId(), command.requesterId());
        var target = categories.findById(new CategoryId(command.categoryId()))
                .filter(category -> category.isUsableFor(household, CategoryKind.EXPENSE))
                .orElseThrow(() -> new InvalidValueException("Choisissez une catégorie de dépenses du foyer"));
        classifier.learn(household, command.merchantKey(), target.id());
    }
}
