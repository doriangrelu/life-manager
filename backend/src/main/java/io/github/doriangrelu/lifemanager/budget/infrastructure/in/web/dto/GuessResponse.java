package io.github.doriangrelu.lifemanager.budget.infrastructure.in.web.dto;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;
import io.micronaut.core.annotation.Nullable;
import io.micronaut.serde.annotation.Serdeable;

import java.util.UUID;

/**
 * Catégorie proposée et son explication.
 *
 * @param confidence SURE (règle du commerçant), LIKELY, CHECK ou NONE
 * @param percent    confiance en pour cent entier
 * @param word       mot qui a le plus pesé, ou {@code null} (règle exacte)
 * @param examples   nombre de dépenses de la catégorie avec ce mot (0 pour une règle de départ)
 */
@Serdeable
public record GuessResponse(@Nullable UUID categoryId, String confidence, int percent, @Nullable String word,
                            int examples) {

    public static GuessResponse from(CategoryGuess guess) {
        return new GuessResponse(guess.categoryId(), guess.confidence().name(), guess.percent(), guess.word(),
                guess.examples());
    }

    /** Explication seulement quand une catégorie est proposée. */
    public static GuessResponse explaining(CategoryGuess guess) {
        return guess.categoryId() == null ? null : from(guess);
    }
}
