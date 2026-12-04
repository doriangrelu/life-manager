package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.util.UUID;

/** Catégorie choisie pour un commerçant, ou {@code keep = true} pour le laisser en « Autre ». */
@Serdeable
public record ClassifyMerchantRequest(@Nullable UUID categoryId, @Nullable Boolean keep) {

    /** Vrai si la demande est cohérente : soit une catégorie, soit « laisser en Autre ». */
    public boolean isValid() {
        return Boolean.TRUE.equals(keep) == (categoryId == null);
    }
}
