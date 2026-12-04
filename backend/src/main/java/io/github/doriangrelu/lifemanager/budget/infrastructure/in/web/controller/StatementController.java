package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.controller;

import io.github.doriangrelu.lifemanager.budget.application.port.in.ImportStatement;
import io.github.doriangrelu.lifemanager.budget.application.port.in.PreviewStatement;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.PreviewStatementCommand;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.StatementImportRequest;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.StatementImportResponse;
import io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto.StatementPreviewResponse;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.http.MediaType;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Part;
import io.micronaut.http.annotation.Post;
import io.micronaut.http.multipart.CompletedFileUpload;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.authentication.Authentication;
import io.micronaut.security.rules.SecurityRule;
import jakarta.validation.Valid;

import java.io.IOException;
import java.util.UUID;

/** Import de relevés bancaires : lecture et propositions (rien n'est enregistré), puis validation. */
@Controller("/api/households/{householdId}/statements")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
class StatementController {

    private final PreviewStatement previewStatement;
    private final ImportStatement importStatement;

    StatementController(PreviewStatement previewStatement, ImportStatement importStatement) {
        this.previewStatement = previewStatement;
        this.importStatement = importStatement;
    }

    /** Fichier OFX ou CSV de la banque ; {@code holderName} repère les virements entre les comptes du titulaire. */
    @Post(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA)
    StatementPreviewResponse preview(Authentication user, UUID householdId, CompletedFileUpload file,
                                     @Nullable @Part("holderName") String holderName) throws IOException {
        return StatementPreviewResponse.from(previewStatement.preview(
                new PreviewStatementCommand(user.getName(), householdId, file.getBytes(), holderName)));
    }

    @Post("/import")
    StatementImportResponse importLines(Authentication user, UUID householdId,
                                        @Body @Valid StatementImportRequest request) {
        return new StatementImportResponse(importStatement.importLines(request.toCommand(user.getName(),
                householdId)));
    }
}
