package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.micronaut.serde.annotation.Serdeable;

/** Nombre d'éléments (badge). */
@Serdeable
public record CountResponse(int count) {
}
