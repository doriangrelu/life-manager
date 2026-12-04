package io.github.doriangrelu.lifemanager.budget.application.port.in.command;

import java.util.UUID;

/**
 * Lecture d'un relevé avant import.
 *
 * @param requesterId {@code sub} Keycloak du demandeur
 * @param content     contenu du fichier (OFX ou CSV), jamais conservé
 * @param holderName  nom du titulaire du compte (repérage des virements entre ses comptes), ou {@code null}
 */
public record PreviewStatementCommand(String requesterId, UUID householdId, byte[] content, String holderName) {
}
