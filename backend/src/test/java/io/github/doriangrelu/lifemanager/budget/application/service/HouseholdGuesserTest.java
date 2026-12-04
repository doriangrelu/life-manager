package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel.Example;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Confidence;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Ordre des propositions : règle exacte, modèle confiant, connaissances de départ, modèle hésitant. */
class HouseholdGuesserTest {

    private static final UUID COURSES = UUID.randomUUID();
    private static final UUID LOISIRS = UUID.randomUUID();
    private static final UUID LOGEMENT = UUID.randomUUID();
    private static final UUID ABONNEMENTS = UUID.randomUUID();

    private final CategoryModel model = CategoryModel.train(List.of(
            new Example("ORANGE BLEUE CINEMA", LOISIRS), new Example("ORANGE BLEUE CINEMA", LOISIRS),
            new Example("ORANGE BLEUE CINEMA", LOISIRS), new Example("CARREFOUR CITY", LOISIRS),
            new Example("MARCHE", COURSES)));

    // Catégories par défaut d'un foyer : pas d'« Énergie » ni d'« Assurances ».
    private final HouseholdGuesser guesser = new HouseholdGuesser(Map.of("intermarche", LOISIRS), model,
            CategoryFamilies.categoriesFor(Map.of("courses", COURSES, "logement", LOGEMENT,
                    "abonnements", ABONNEMENTS, "loisirs", LOISIRS)));

    @Test
    void the_exact_rule_comes_first() {
        var guess = guesser.guess("intermarche", "Intermarché");
        assertThat(guess.categoryId()).isEqualTo(LOISIRS);
        assertThat(guess.confidence()).isEqualTo(Confidence.SURE);
    }

    @Test
    void a_confident_model_beats_the_starting_knowledge() {
        assertThat(guesser.guess("orange bleue cinema", "ORANGE BLEUE CINEMA").categoryId()).isEqualTo(LOISIRS);
    }

    @Test
    void the_starting_knowledge_beats_a_hesitant_model() {
        var guess = guesser.guess("carrefour", "CARREFOUR");
        assertThat(guess.categoryId()).isEqualTo(COURSES);
        assertThat(guess.confidence()).isEqualTo(Confidence.LIKELY);
        assertThat(guess.word()).isEqualTo("carrefour");
    }

    @Test
    void known_organisations_go_to_the_matching_household_category() {
        // EDF : pas de catégorie « Énergie », la famille se rabat sur « Logement ».
        assertThat(guesser.guess("edf", "EDF").categoryId()).isEqualTo(LOGEMENT);
        assertThat(guesser.guess("prlv sepa edf clients particuliers", null).categoryId()).isEqualTo(LOGEMENT);
        // GMF : aucune catégorie « Assurances », rien d'imposé (la création sera suggérée).
        assertThat(guesser.guess("gmf assurances", "GMF ASSURANCES").confidence()).isEqualTo(Confidence.NONE);
        assertThat(CategoryFamilies.of("gmf assurances")).map(CategoryFamilies.Family::name).contains("Assurances");
    }

    @Test
    void nothing_known_means_nothing_proposed() {
        assertThat(guesser.guess("garage", null).confidence()).isEqualTo(Confidence.NONE);
    }
}
