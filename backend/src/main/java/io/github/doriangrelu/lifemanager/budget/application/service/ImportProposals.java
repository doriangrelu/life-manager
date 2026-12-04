package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportCandidate;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.PreviewLine;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLine;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.OperationKind;

import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Décision proposée pour une opération du relevé, dans cet ordre : ignorée (virement entre les comptes du titulaire,
 * épargne, retrait), déjà dans le budget (même montant à 4 jours près), rentrée récurrente à confirmer (7 jours et
 * 25 % près), sinon à importer avec la catégorie proposée. Une dépense ou rentrée n'est rapprochée qu'une fois.
 *
 * @param holderWords mots du nom du titulaire du compte (repérage des virements internes)
 * @param candidates  dépenses et rentrées encore libres (la liste est consommée au fil des rapprochements)
 * @param expenses    proposeur de catégories des dépenses (règle, modèle, règles de départ)
 * @param incomeRules catégorie apprise par clé de marchand (rentrées)
 */
public record ImportProposals(List<String> holderWords, List<ImportCandidate> candidates,
                              HouseholdGuesser expenses, Map<String, UUID> incomeRules) {

    private static final int EXACT_DAYS = 4;
    private static final int RECURRING_DAYS = 7;
    private static final int RECURRING_GAP_PERCENT = 25;
    private static final String REFUND_CATEGORY = "Remboursement";

    /** Mots significatifs (3 lettres et plus) d'un nom, sans accents. */
    public static List<String> words(String holderName) {
        return Arrays.stream(OperationKind.plain(holderName).split("[^a-z]+")).filter(w -> w.length() >= 3).toList();
    }

    public PreviewLine propose(BankLine line) {
        var reason = ignoredReason(line);
        if (reason != null) {
            return build(line, "IGNORE", reason, null, null);
        }
        var exact = take(line, EXACT_DAYS, 0, false);
        if (exact.isPresent()) {
            return build(line, "MATCH", null, null, exact.get());
        }
        if (line.isCredit()) {
            var recurring = take(line, RECURRING_DAYS, RECURRING_GAP_PERCENT, true);
            if (recurring.isPresent()) {
                return build(line, "CONFIRM", null, null, recurring.get());
            }
        }
        return build(line, "IMPORT", null, category(line), null);
    }

    private String ignoredReason(BankLine line) {
        return switch (line.kind()) {
            case SAVING -> "SAVING";
            case WITHDRAWAL -> "WITHDRAWAL";
            case TRANSFER_IN, TRANSFER_OUT -> isInternal(line) ? "INTERNAL_TRANSFER" : null;
            default -> null;
        };
    }

    // Virement dont le libellé porte tous les mots du nom du titulaire : de l'argent qui change de compte.
    private boolean isInternal(BankLine line) {
        return !holderWords.isEmpty() && holderWords.stream().allMatch(word -> line.rawText().contains(word));
    }

    /** Écart de montant toléré en pour cent (0 = montant identique). */
    private Optional<ImportCandidate> take(BankLine line, int days, int gapPercent, boolean recurringOnly) {
        var wanted = line.isCredit() ? "INCOME" : "EXPENSE";
        var found = candidates.stream()
                .filter(c -> c.type().equals(wanted) && (!recurringOnly || c.recurring()))
                .filter(c -> Math.abs(ChronoUnit.DAYS.between(c.day(), line.date())) <= days)
                .filter(c -> Math.abs(c.amountCents() - line.absoluteCents()) * 100 <= gapPercent * line.absoluteCents())
                .min((a, b) -> Long.compare(distance(a, line), distance(b, line)));
        found.ifPresent(candidates::remove);
        return found;
    }

    private static long distance(ImportCandidate candidate, BankLine line) {
        return Math.abs(candidate.amountCents() - line.absoluteCents()) * 100
                + Math.abs(ChronoUnit.DAYS.between(candidate.day(), line.date()));
    }

    private CategoryGuess category(BankLine line) {
        if (line.isCredit()) {
            var rule = incomeRules.get(line.merchantKey());
            return rule == null ? CategoryGuess.NONE : CategoryGuess.rule(rule);
        }
        return expenses.guess(line.merchantKey(), line.label(), Math.abs(line.amountCents()));
    }

    private static PreviewLine build(BankLine line, String decision, String reason, CategoryGuess guess,
                                     ImportCandidate match) {
        var proposal = guess == null ? CategoryGuess.NONE : guess;
        var refund = line.kind() == OperationKind.REFUND && proposal.categoryId() == null && "IMPORT".equals(decision);
        return new PreviewLine(line.fingerprint(), line.date(), line.amountCents(), line.kind().name(), line.label(),
                line.merchantKey(), decision, reason, refund ? REFUND_CATEGORY : null, match, proposal);
    }
}
