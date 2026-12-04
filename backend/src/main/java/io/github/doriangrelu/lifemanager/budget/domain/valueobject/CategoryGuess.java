package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import java.util.UUID;

/**
 * Catégorie proposée pour une dépense.
 *
 * @param categoryId catégorie proposée, ou {@code null} (niveau NONE)
 * @param percent    confiance du modèle en pour cent (100 pour une règle)
 * @param word       mot qui a le plus pesé (explication), ou {@code null}
 * @param examples   nombre de dépenses de la catégorie qui contiennent ce mot
 */
public record CategoryGuess(UUID categoryId, Confidence confidence, int percent, String word, int examples) {

    public static final CategoryGuess NONE = new CategoryGuess(null, Confidence.NONE, 0, null, 0);

    public CategoryGuess {
        if (confidence == null || (categoryId == null) != (confidence == Confidence.NONE)) {
            throw new IllegalArgumentException("Une proposition a une catégorie, sauf au niveau NONE");
        }
    }

    /** Règle exacte apprise pour le commerçant. */
    public static CategoryGuess rule(UUID categoryId) {
        return new CategoryGuess(categoryId, Confidence.SURE, 100, null, 0);
    }

    /** Règle de départ (mot connu du commerçant). */
    public static CategoryGuess seed(UUID categoryId, String word) {
        return new CategoryGuess(categoryId, Confidence.LIKELY, 100, word, 0);
    }

    /** Mot générique reconnu (« pharmacie », « garage »…) : proposition à vérifier. */
    public static CategoryGuess hint(UUID categoryId, String word) {
        return new CategoryGuess(categoryId, Confidence.CHECK, 50, word, 0);
    }

    /** Vrai pour une proposition assez sûre pour être appliquée sans relecture (sûre ou probable). */
    public boolean isConfident() {
        return confidence == Confidence.SURE || confidence == Confidence.LIKELY;
    }
}
