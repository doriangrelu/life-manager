package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportCandidate;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.PreviewLine;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.StatementPreview;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Relevé lu : opérations jamais vues avec la décision proposée, et nombre d'opérations déjà importées.
 * Montant signé en centimes : négatif = dépense, positif = rentrée.
 */
@Serdeable
public record StatementPreviewResponse(List<Line> lines, int alreadyImported) {

    public static StatementPreviewResponse from(StatementPreview preview) {
        return new StatementPreviewResponse(preview.lines().stream().map(Line::from).toList(),
                preview.alreadyImported());
    }

    /**
     * @param decision   IMPORT, IGNORE, MATCH (déjà dans le budget) ou CONFIRM (rentrée récurrente à confirmer)
     * @param reason     INTERNAL_TRANSFER, SAVING ou WITHDRAWAL pour une ligne ignorée
     * @param confidence niveau de la catégorie proposée : SURE, LIKELY, CHECK ou NONE
     * @param guess      explication de la proposition du modèle, ou {@code null}
     */
    @Serdeable
    public record Line(String fingerprint, LocalDate date, long amountCents, String kind, String label,
                       String merchantKey, String decision, @Nullable String reason, @Nullable UUID categoryId,
                       @Nullable String newCategoryName, @Nullable Match match, String confidence,
                       @Nullable GuessResponse guess) {

        static Line from(PreviewLine line) {
            return new Line(line.fingerprint(), line.date(), line.amountCents(), line.kind(), line.label(),
                    line.merchantKey(), line.decision(), line.reason(), line.categoryId(), line.newCategoryName(),
                    line.match() == null ? null : Match.from(line.match()), line.guess().confidence().name(),
                    GuessResponse.explaining(line.guess()));
        }
    }

    /** Dépense ou rentrée déjà dans le budget ; {@code recurring} : elle vient d'une échéance récurrente. */
    @Serdeable
    public record Match(String type, UUID id, long amountCents, LocalDate date, @Nullable String label,
                        boolean recurring) {

        static Match from(ImportCandidate candidate) {
            return new Match(candidate.type(), candidate.id(), candidate.amountCents(), candidate.day(),
                    candidate.label(), candidate.recurring());
        }
    }
}
