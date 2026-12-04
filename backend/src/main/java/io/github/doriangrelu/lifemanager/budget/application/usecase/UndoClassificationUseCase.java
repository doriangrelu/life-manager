package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.UndoClassification;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.UndoClassificationCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.out.CategoryRepository;
import io.github.doriangrelu.lifemanager.budget.application.port.out.ClassificationData;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.ExpenseReclassifier;
import io.github.doriangrelu.lifemanager.budget.application.service.MerchantClassifier;
import io.github.doriangrelu.lifemanager.budget.domain.aggregate.Category;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryId;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryKind;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.HouseholdId;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.util.UUID;

/**
 * Défait le dernier classement d'un commerçant : ses dépenses retrouvent leur catégorie (seules celles du foyer
 * bougent), leur marque « à vérifier », et la règle d'avant revient (ou disparaît s'il n'y en avait pas).
 */
@Singleton
class UndoClassificationUseCase implements UndoClassification {

    private final BudgetAccess access;
    private final CategoryRepository categories;
    private final ExpenseReclassifier reclassifier;
    private final ClassificationData data;
    private final MerchantClassifier classifier;

    UndoClassificationUseCase(BudgetAccess access, CategoryRepository categories, ExpenseReclassifier reclassifier,
                              ClassificationData data, MerchantClassifier classifier) {
        this.access = access;
        this.categories = categories;
        this.reclassifier = reclassifier;
        this.data = data;
        this.classifier = classifier;
    }

    @Override
    @Transactional(transactionManager = "budget")
    public void undo(UndoClassificationCommand command) {
        var household = access.householdOfMember(command.householdId(), command.requesterId());
        var before = usable(household, command.categoryId());
        reclassifier.reclassify(household, command.expenseIds(), before);
        data.markCorrected(household, command.expenseIds(), false);
        if (command.toReview()) {
            data.markToReview(household, command.expenseIds());
        }
        if (command.previousRule() == null) {
            data.forgetRule(household, command.merchantKey());
        } else {
            classifier.learn(household, command.merchantKey(), usable(household, command.previousRule()));
        }
    }

    private CategoryId usable(HouseholdId household, UUID categoryId) {
        if (categoryId == null) {
            throw new InvalidValueException("Choisissez une catégorie de dépenses du foyer");
        }
        return categories.findById(new CategoryId(categoryId))
                .filter(category -> category.isUsableFor(household, CategoryKind.EXPENSE))
                .map(Category::id)
                .orElseThrow(() -> new InvalidValueException("Choisissez une catégorie de dépenses du foyer"));
    }
}
