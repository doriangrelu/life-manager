package io.github.doriangrelu.lifemanager.budget.application.usecase;

import io.github.doriangrelu.lifemanager.budget.application.port.in.GuessCategory;
import io.github.doriangrelu.lifemanager.budget.application.service.BudgetAccess;
import io.github.doriangrelu.lifemanager.budget.application.service.CategoryGuesser;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLabels;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.transaction.annotation.Transactional;
import jakarta.inject.Singleton;

import java.util.UUID;

/** Propose une catégorie pour un libellé tapé à la main : règle du commerçant, modèle ou règle de départ. */
@Singleton
class GuessCategoryUseCase implements GuessCategory {

    private static final int MAX_LABEL = 140;

    private final BudgetAccess access;
    private final CategoryGuesser guesser;

    GuessCategoryUseCase(BudgetAccess access, CategoryGuesser guesser) {
        this.access = access;
        this.guesser = guesser;
    }

    @Override
    @Transactional(transactionManager = "budget", readOnly = true)
    public CategoryGuess guess(String requesterId, UUID householdId, String label) {
        var household = access.householdOfMember(householdId, requesterId);
        if (label == null || label.isBlank() || label.length() > MAX_LABEL) {
            throw new InvalidValueException("Libellé de 1 à 140 caractères");
        }
        return guesser.forHousehold(household).guess(BankLabels.key(label), label);
    }
}
