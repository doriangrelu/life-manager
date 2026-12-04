package io.github.doriangrelu.lifemanager.budget.application.port.in.result;

import java.util.List;
import java.util.UUID;

/**
 * Catégorie suggérée pour des opérations à classer d'une même famille (« Bricolage » pour Leroy Merlin, Castorama…).
 *
 * @param family             nom de la famille, et de la catégorie à créer
 * @param existingCategoryId catégorie active du foyer qui porte déjà ce nom, ou {@code null} (à créer)
 * @param count              nombre d'opérations concernées
 * @param merchants          libellés des commerçants concernés (au plus 3)
 */
public record CategorySuggestion(String family, UUID existingCategoryId, int count, List<String> merchants) {

    public CategorySuggestion {
        merchants = List.copyOf(merchants);
    }
}
