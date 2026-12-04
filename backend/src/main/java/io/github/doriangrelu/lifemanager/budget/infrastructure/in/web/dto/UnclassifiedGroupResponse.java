package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.github.doriangrelu.lifemanager.budget.application.port.in.result.UnclassifiedGroup;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.time.LocalDate;

/** Commerçant à classer : clé, libellé de sa dernière dépense, nombre, total (centimes) et dernière date. */
@Serdeable
public record UnclassifiedGroupResponse(String key, @Nullable String label, int count, long totalCents,
                                        LocalDate lastDay) {

    public static UnclassifiedGroupResponse from(UnclassifiedGroup group) {
        return new UnclassifiedGroupResponse(group.key(), group.label(), group.count(), group.totalCents(),
                group.lastDay());
    }
}
