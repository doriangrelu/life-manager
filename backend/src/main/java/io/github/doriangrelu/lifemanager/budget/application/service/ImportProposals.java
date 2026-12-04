package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.ImportCandidate;
import io.github.doriangrelu.lifemanager.budget.application.port.in.result.PreviewLine;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLine;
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
 * 25 % près), sinon à importer avec la catégorie apprise. Une dépense ou rentrée n'est rapprochée qu'une fois.
 *
 * @param holderWords mots du nom du titulaire du compte (repérage des virements internes)
 * @param candidates  dépenses et rentrées encore libres (la liste est consommée au fil des rapprochements)
 * @param expenseRules catégorie apprise par clé de marchand (dépenses)
 * @param incomeRules  catégorie apprise par clé de marchand (rentrées)
 * @param expenseSeeds règles de départ : mot du marchand → catégorie (seulement si rien n'a été appris)
 */
public record ImportProposals(List<String> holderWords, List<ImportCandidate> candidates,
                              Map<String, UUID> expenseRules, Map<String, UUID> incomeRules,
                              Map<String, UUID> expenseSeeds) {

    /** Règles de départ : mot cherché dans la clé du marchand → nom de catégorie par défaut. */
    public static final Map<String, String> SEED_WORDS = Map.ofEntries(
            Map.entry("intermarche", "Courses"), Map.entry("carrefour", "Courses"), Map.entry("lidl", "Courses"),
            Map.entry("leclerc", "Courses"), Map.entry("auchan", "Courses"), Map.entry("picard", "Courses"),
            Map.entry("franprix", "Courses"), Map.entry("monoprix", "Courses"), Map.entry("aldi", "Courses"),
            Map.entry("orange", "Abonnements"), Map.entry("spotify", "Abonnements"),
            Map.entry("netflix", "Abonnements"), Map.entry("deezer", "Abonnements"),
            Map.entry("bouygues", "Abonnements"), Map.entry("sfr", "Abonnements"),
            Map.entry("esso", "Transport"), Map.entry("totalenergies", "Transport"), Map.entry("autoroutes", "Transport"),
            Map.entry("pharmacie", "Santé"), Map.entry("restaurant", "Restaurants"), Map.entry("pizza", "Restaurants"),
            Map.entry("sushi", "Restaurants"), Map.entry("burger", "Restaurants"), Map.entry("brasserie", "Restaurants"));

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

    private UUID category(BankLine line) {
        if (line.isCredit()) {
            return incomeRules.get(line.merchantKey());
        }
        var learned = expenseRules.get(line.merchantKey());
        if (learned != null) {
            return learned;
        }
        var words = List.of(line.merchantKey().split(" "));
        return expenseSeeds.entrySet().stream()
                .filter(seed -> words.contains(seed.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(null);
    }

    private static PreviewLine build(BankLine line, String decision, String reason, UUID categoryId,
                                     ImportCandidate match) {
        var refund = line.kind() == OperationKind.REFUND && categoryId == null && "IMPORT".equals(decision);
        return new PreviewLine(line.fingerprint(), line.date(), line.amountCents(), line.kind().name(), line.label(),
                line.merchantKey(), decision, reason, categoryId, refund ? REFUND_CATEGORY : null, match);
    }
}
