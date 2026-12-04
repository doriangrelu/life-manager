package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.controller;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ClassifyMerchant;
import io.github.doriangrelu.lifemanager.budget.application.port.in.ListUnclassified;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ClassifyMerchantCommand;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.ClassifyMerchantRequest;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.ClassifyMerchantResponse;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.UnclassifiedGroupResponse;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Get;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;

import java.util.List;
import java.util.UUID;

/** Dépenses importées restées en « Autre » : la liste par commerçant, et leur classement d'un seul choix. */
@Controller("/api/households/{householdId}/expenses/unclassified")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
class UnclassifiedController {

    private static final int MAX_KEY = 60;

    private final ListUnclassified listUnclassified;
    private final ClassifyMerchant classifyMerchant;

    UnclassifiedController(ListUnclassified listUnclassified, ClassifyMerchant classifyMerchant) {
        this.listUnclassified = listUnclassified;
        this.classifyMerchant = classifyMerchant;
    }

    @Get
    List<UnclassifiedGroupResponse> list(Authentication user, UUID householdId) {
        return listUnclassified.list(user.getName(), householdId).stream()
                .map(UnclassifiedGroupResponse::from).toList();
    }

    @Post("/{key}")
    ClassifyMerchantResponse classify(Authentication user, UUID householdId, String key,
                                      @Body ClassifyMerchantRequest request) {
        if (key.isBlank() || key.length() > MAX_KEY || !request.isValid()) {
            throw new InvalidValueException("Choisissez une catégorie, ou laissez le commerçant en « Autre »");
        }
        return new ClassifyMerchantResponse(classifyMerchant.classify(
                new ClassifyMerchantCommand(user.getName(), householdId, key, request.categoryId())));
    }
}
