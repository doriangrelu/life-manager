package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

/** Niveau de confiance d'une catégorie proposée. */
public enum Confidence {
    /** Règle apprise pour ce commerçant. */
    SURE,
    /** Le modèle est confiant, ou une règle de départ s'applique. */
    LIKELY,
    /** Le modèle hésite : à faire vérifier. */
    CHECK,
    /** Rien à proposer : à classer. */
    NONE
}
