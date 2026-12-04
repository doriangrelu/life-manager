package io.github.doriangrelu.lifemanager.budget.application.port.in.command;

import java.util.List;
import java.util.UUID;

/**
 * Validation d'un relevé.
 *
 * @param requesterId {@code sub} Keycloak du demandeur
 * @param payerId     membre qui tient ce compte : payeur des dépenses, bénéficiaire des rentrées
 * @param lines       opérations et décisions
 */
public record ImportStatementCommand(String requesterId, UUID householdId, UUID payerId,
                                     List<ImportLineInput> lines) {
}
