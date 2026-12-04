package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.micronaut.serde.annotation.Serdeable;

/** Nombre de dépenses reclassées. */
@Serdeable
public record ClassifyMerchantResponse(int reclassified) {
}
