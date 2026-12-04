package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * Choix pour un commerçant, un seul parmi : une catégorie existante, une nouvelle catégorie à créer
 * ({@code newCategoryName}), ou {@code keep = true} pour le laisser en « Autre ».
 */
@Serdeable
public record ClassifyMerchantRequest(@Nullable UUID categoryId, @Nullable @Size(max = 40) String newCategoryName,
                                      @Nullable Boolean keep) {

    /** Vrai si la demande est cohérente : exactement un des trois choix. */
    public boolean isValid() {
        int choices = (categoryId != null ? 1 : 0) + (hasNewName() ? 1 : 0) + (Boolean.TRUE.equals(keep) ? 1 : 0);
        return choices == 1;
    }

    private boolean hasNewName() {
        return newCategoryName != null && !newCategoryName.isBlank();
    }
}
