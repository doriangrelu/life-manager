package io.github.doriangrelu.lifemanager.budget.infrastructure.out.persistence.projection;

import io.micronaut.core.annotation.Introspected;

import java.time.Instant;

/** Bilan d'un import (propositions faites et gardées). */
@Introspected
public record FeedbackRow(Instant importedAt, int proposed, int accepted) {
}
