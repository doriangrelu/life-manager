package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Mots utiles d'un libellé pour le classement : sans accents ni chiffres, 3 lettres et plus, sans mots creux. */
public final class LabelWords {

    private static final int MIN_LENGTH = 3;
    private static final Set<String> IGNORED = Set.of("carte", "prlv", "sepa", "paiement", "prelevement", "virement",
            "vir", "achat", "facture", "sas", "sarl", "les", "des", "aux", "pour", "avec", "www", "com", "the", "and");

    private LabelWords() {
    }

    /** Mots distincts, dans l'ordre du libellé ; liste vide pour un libellé vide ou absent. */
    public static List<String> of(String label) {
        if (label == null || label.isBlank()) {
            return List.of();
        }
        return Arrays.stream(BankLabels.key(label).split(" "))
                .filter(word -> word.length() >= MIN_LENGTH && !IGNORED.contains(word))
                .distinct()
                .toList();
    }
}
