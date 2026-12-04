package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.controller;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ApplySuggestion;
import io.github.doriangrelu.lifemanager.budget.application.port.in.ChangeRule;
import io.github.doriangrelu.lifemanager.budget.application.port.in.DeleteRule;
import io.github.doriangrelu.lifemanager.budget.application.port.in.UndoClassification;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ApplySuggestionCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.RuleCommand;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.UndoClassificationCommand;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.RuleRequest;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.SuggestionAppliedResponse;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.UndoClassificationRequest;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Delete;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.Put;
import io.micronaut.http.annotation.Status;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.util.UUID;

/** Ce que l'appli a appris : règles par commerçant (modifier, oublier) et suggestions de catégories acceptées. */
@Controller("/api/households/{householdId}/classification")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
class LearningController {

    private final ChangeRule changeRule;
    private final DeleteRule deleteRule;
    private final ApplySuggestion applySuggestion;
    private final UndoClassification undoClassification;

    LearningController(ChangeRule changeRule, DeleteRule deleteRule, ApplySuggestion applySuggestion,
                       UndoClassification undoClassification) {
        this.changeRule = changeRule;
        this.deleteRule = deleteRule;
        this.applySuggestion = applySuggestion;
        this.undoClassification = undoClassification;
    }

    /** Défait le dernier classement de ce commerçant (bouton « Annuler » du classement à la chaîne). */
    @Post("/merchants/{key}/undo")
    @Status(HttpStatus.NO_CONTENT)
    void undo(Authentication user, UUID householdId, String key, @Valid @Body UndoClassificationRequest request) {
        undoClassification.undo(new UndoClassificationCommand(user.getName(), householdId, checked(key),
                request.expenseIds(), request.categoryId(), request.toReview(), request.previousRule()));
    }

    @Put("/rules/{key}")
    @Status(HttpStatus.NO_CONTENT)
    void change(Authentication user, UUID householdId, String key, @Valid @Body RuleRequest request) {
        changeRule.change(new RuleCommand(user.getName(), householdId, checked(key), request.categoryId()));
    }

    @Delete("/rules/{key}")
    @Status(HttpStatus.NO_CONTENT)
    void delete(Authentication user, UUID householdId, String key) {
        deleteRule.delete(new RuleCommand(user.getName(), householdId, checked(key), null));
    }

    @Post("/suggestions/{family}")
    SuggestionAppliedResponse apply(Authentication user, UUID householdId, String family) {
        var applied = applySuggestion.apply(new ApplySuggestionCommand(user.getName(), householdId, family));
        return new SuggestionAppliedResponse(applied.categoryId(), applied.classified());
    }

    private static String checked(String key) {
        if (!ClassificationController.isKey(key)) {
            throw new InvalidValueException("Commerçant inconnu");
        }
        return key;
    }
}
