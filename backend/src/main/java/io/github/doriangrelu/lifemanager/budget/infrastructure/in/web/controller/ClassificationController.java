package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.controller;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ClassifyMerchant;
import io.github.doriangrelu.lifemanager.budget.application.port.in.CountToClassify;
import io.github.doriangrelu.lifemanager.budget.application.port.in.GetClassification;
import io.github.doriangrelu.lifemanager.budget.application.port.in.GuessCategory;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ClassifyMerchantCommand;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.ClassificationResponse;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.ClassifyMerchantRequest;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.ClassifyMerchantResponse;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.CountResponse;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.GuessResponse;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.annotation.QueryValue;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;

import java.util.UUID;

/** Classement des dépenses : vue d'ensemble, badge, proposition pour un libellé et classement d'un commerçant. */
@Controller("/api/households/{householdId}/classification")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
class ClassificationController {

    static final int MAX_KEY = 60;

    private final GetClassification getClassification;
    private final CountToClassify countToClassify;
    private final GuessCategory guessCategory;
    private final ClassifyMerchant classifyMerchant;

    ClassificationController(GetClassification getClassification, CountToClassify countToClassify,
                             GuessCategory guessCategory, ClassifyMerchant classifyMerchant) {
        this.getClassification = getClassification;
        this.countToClassify = countToClassify;
        this.guessCategory = guessCategory;
        this.classifyMerchant = classifyMerchant;
    }

    @Get
    ClassificationResponse overview(Authentication user, UUID householdId) {
        return ClassificationResponse.from(getClassification.get(user.getName(), householdId));
    }

    @Get("/count")
    CountResponse count(Authentication user, UUID householdId) {
        return new CountResponse(countToClassify.count(user.getName(), householdId));
    }

    /** Le libellé est contrôlé par le use case, après le contrôle d'accès (un étranger reçoit toujours 404). */
    @Get("/guess")
    GuessResponse guess(Authentication user, UUID householdId, @Nullable @QueryValue String label) {
        return GuessResponse.from(guessCategory.guess(user.getName(), householdId, label));
    }

    @Post("/merchants/{key}")
    ClassifyMerchantResponse classify(Authentication user, UUID householdId, String key,
                                      @Body ClassifyMerchantRequest request) {
        if (!isKey(key) || !request.isValid()) {
            throw new InvalidValueException("Choisissez une catégorie, ou laissez le commerçant en « Autre »");
        }
        return new ClassifyMerchantResponse(classifyMerchant.classify(
                new ClassifyMerchantCommand(user.getName(), householdId, key, request.categoryId(),
                        request.newCategoryName())));
    }

    static boolean isKey(String key) {
        return !key.isBlank() && key.length() <= MAX_KEY;
    }
}
