package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ImportLineInput;
import io.github.doriangrelu.lifemanager.budget.application.port.in.command.ImportStatementCommand;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Validation d'un relevé : membre qui tient le compte et décision par opération.
 *
 * @param payerId membre qui tient ce compte (payeur des dépenses, bénéficiaire des rentrées)
 */
@Serdeable
public record StatementImportRequest(@NotNull UUID payerId, @NotNull @Size(max = 2000) List<@Valid Line> lines) {

    public ImportStatementCommand toCommand(String requesterId, UUID householdId) {
        return new ImportStatementCommand(requesterId, householdId, payerId,
                lines.stream().map(Line::toInput).toList());
    }

    /**
     * @param decision           IMPORT, IGNORE, MATCH ou LINK_RECURRING
     * @param proposedCategoryId catégorie que l'appli proposait (bilan de l'import), ou {@code null}
     * @param confidence         niveau de cette proposition, ou {@code null}
     */
    @Serdeable
    public record Line(@NotBlank @Size(max = 120) String fingerprint,
                       @NotNull LocalDate date,
                       long amountCents,
                       @Nullable @Size(max = 140) String label,
                       @Nullable @Size(max = 60) String merchantKey,
                       @NotBlank @Pattern(regexp = "IMPORT|IGNORE|MATCH|LINK_RECURRING") String decision,
                       @Nullable UUID categoryId,
                       @Nullable @Size(max = 40) String newCategoryName,
                       @Nullable UUID matchId,
                       @Nullable UUID proposedCategoryId,
                       @Nullable @Pattern(regexp = "SURE|LIKELY|CHECK|NONE") String confidence) {

        ImportLineInput toInput() {
            return new ImportLineInput(fingerprint, date, amountCents, label, merchantKey, decision, categoryId,
                    newCategoryName, matchId, proposedCategoryId, confidence);
        }
    }
}
