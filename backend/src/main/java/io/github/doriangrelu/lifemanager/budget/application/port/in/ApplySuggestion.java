package io.github.doriangrelu.lifemanager.budget.application.port.in;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ApplySuggestionCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.SuggestionApplied;

/** Crée la catégorie suggérée et y range les dépenses de sa famille. */
public interface ApplySuggestion {

    SuggestionApplied apply(ApplySuggestionCommand command);
}
