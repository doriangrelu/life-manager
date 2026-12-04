package io.github.doriangrelu.lifemanager.budget.domain;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel.Example;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Confidence;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.LabelWords;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Petit modèle local de classement : il apprend, généralise sur un mot et reste prudent. */
class CategoryModelTest {

    private static final UUID COURSES = UUID.randomUUID();
    private static final UUID LOISIRS = UUID.randomUUID();
    private static final UUID SANTE = UUID.randomUUID();

    @Test
    void learns_and_generalises_on_a_shared_word() {
        var model = CategoryModel.train(household());

        var guess = model.guess("BOULANGERIE MARTIN");

        assertThat(guess.categoryId()).isEqualTo(COURSES);
        assertThat(guess.confidence()).isEqualTo(Confidence.LIKELY);
        assertThat(guess.word()).isEqualTo("boulangerie");
        assertThat(guess.examples()).isEqualTo(5);
        assertThat(guess.percent()).isBetween(75, 100);
    }

    @Test
    void stays_prudent_with_unknown_words_or_a_single_example() {
        var examples = new ArrayList<>(household());
        examples.add(new Example("FLEURISTE ROSE", LOISIRS));
        examples.add(new Example("CAFE DE LA GARE", COURSES));
        examples.add(new Example("CAFE DES SPORTS", LOISIRS));
        var model = CategoryModel.train(examples);

        assertThat(model.guess("GARAGE DU PORT")).isEqualTo(CategoryGuess.NONE);
        assertThat(model.guess("FLEURISTE LYS").confidence()).isEqualTo(Confidence.CHECK);
        // Un mot partagé à égalité entre deux catégories : rien n'est proposé.
        assertThat(model.guess("CAFE")).isEqualTo(CategoryGuess.NONE);
        assertThat(CategoryModel.train(List.of()).guess("BOULANGERIE")).isEqualTo(CategoryGuess.NONE);
    }

    @Test
    void a_big_category_does_not_swallow_the_others() {
        var examples = new ArrayList<>(household());
        for (int i = 0; i < 200; i++) {
            examples.add(new Example("SUPERMARCHE " + i, COURSES));
        }
        examples.add(new Example("PHARMACIE DU MARCHE", SANTE));

        assertThat(CategoryModel.train(examples).guess("PHARMACIE DE LA PLACE").categoryId()).isEqualTo(SANTE);
    }

    @Test
    void label_words_ignore_digits_accents_and_empty_words() {
        assertThat(LabelWords.of("X1157 PRLV SEPA Boulangerie Éclair 01/12")).containsExactly("boulangerie", "eclair");
        assertThat(LabelWords.of(null)).isEmpty();
    }

    @Test
    void families_recognise_whole_words_only() {
        assertThat(CategoryFamilies.of("leroy merlin")).map(CategoryFamilies.Family::name).contains("Bricolage");
        assertThat(CategoryFamilies.of("boulanger")).map(CategoryFamilies.Family::name).contains("Informatique");
        assertThat(CategoryFamilies.of("boulangerie paul")).map(CategoryFamilies.Family::name).contains("Courses");
        assertThat(CategoryFamilies.of("transport urbain")).isEmpty();
        assertThat(CategoryFamilies.of("totalenergies electricite et gaz")).map(CategoryFamilies.Family::name)
                .contains("Énergie");
        assertThat(CategoryFamilies.of("totalenergies")).map(CategoryFamilies.Family::name).contains("Carburant");
        assertThat(CategoryFamilies.of("grand frais")).map(CategoryFamilies.Family::name).contains("Courses");
        assertThat(CategoryFamilies.named("santé")).isPresent();
    }

    private static List<Example> household() {
        return List.of(new Example("BOULANGERIE PAUL", COURSES), new Example("BOULANGERIE PAUL", COURSES),
                new Example("BOULANGERIE PAUL", COURSES), new Example("Boulangerie Dupont", COURSES),
                new Example("Boulangerie Dupont", COURSES), new Example("CINEMA PATHE", LOISIRS),
                new Example("CINEMA PATHE", LOISIRS), new Example("CINEMA PATHE", LOISIRS),
                new Example("PHARMACIE CENTRALE", SANTE), new Example("PHARMACIE CENTRALE", SANTE));
    }
}
