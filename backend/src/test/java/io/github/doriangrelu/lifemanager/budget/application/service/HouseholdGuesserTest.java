package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel.Example;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Confidence;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Ordre des propositions : règle exacte, modèle confiant, règle de départ, modèle hésitant. */
class HouseholdGuesserTest {

    private static final UUID COURSES = UUID.randomUUID();
    private static final UUID LOISIRS = UUID.randomUUID();
    private static final UUID ABONNEMENTS = UUID.randomUUID();

    private final CategoryModel model = CategoryModel.train(List.of(
            new Example("ORANGE BLEUE CINEMA", LOISIRS), new Example("ORANGE BLEUE CINEMA", LOISIRS),
            new Example("ORANGE BLEUE CINEMA", LOISIRS), new Example("FLEURISTE", LOISIRS),
            new Example("MARCHE", COURSES)));

    private final HouseholdGuesser guesser = new HouseholdGuesser(Map.of("intermarche", LOISIRS), model,
            Map.of("intermarche", COURSES, "orange", ABONNEMENTS, "fleuriste", COURSES));

    @Test
    void the_exact_rule_comes_first() {
        var guess = guesser.guess("intermarche", "Intermarché");
        assertThat(guess.categoryId()).isEqualTo(LOISIRS);
        assertThat(guess.confidence()).isEqualTo(Confidence.SURE);
    }

    @Test
    void a_confident_model_beats_the_starting_rules() {
        assertThat(guesser.guess("orange bleue cinema", "ORANGE BLEUE CINEMA").categoryId()).isEqualTo(LOISIRS);
    }

    @Test
    void the_starting_rules_beat_a_hesitant_model() {
        var guess = guesser.guess("fleuriste", "FLEURISTE");
        assertThat(guess.categoryId()).isEqualTo(COURSES);
        assertThat(guess.confidence()).isEqualTo(Confidence.LIKELY);
    }

    @Test
    void nothing_known_means_nothing_proposed() {
        assertThat(guesser.guess("garage", null).confidence()).isEqualTo(Confidence.NONE);
    }
}
