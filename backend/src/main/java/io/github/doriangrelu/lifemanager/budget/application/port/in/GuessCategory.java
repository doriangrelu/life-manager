package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;

import java.util.UUID;

/** Catégorie proposée pour un libellé tapé à la main. */
public interface GuessCategory {

    CategoryGuess guess(String requesterId, UUID householdId, String label);
}
