package io.github.doriangrelu.lifemanager.budget.domain;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLabels;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryGuess;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel.Example;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Confidence;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.MonthlyPattern;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.OperationKind;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** v0.20.0 : indices en plus des mots (montant, mots tronqués, corrections, prudence) et petits correctifs. */
class ClassificationHintsTest {

    private static final UUID COURSES = UUID.randomUUID();
    private static final UUID LOISIRS = UUID.randomUUID();
    private static final UUID LOGEMENT = UUID.randomUUID();

    @Test
    void a_direct_debit_with_a_too_short_name_keeps_the_creditor() {
        assertThat(BankLabels.merchant(OperationKind.DIRECT_DEBIT, "FREE MOBILE - C - REF 123")).isEqualTo("FREE MOBILE");
        assertThat(BankLabels.merchant(OperationKind.DIRECT_DEBIT, "ORANGE SA-ORANGE - Orange - Facture"))
                .isEqualTo("Orange");
    }

    @Test
    void a_truncated_word_finds_the_known_word() {
        var model = CategoryModel.train(List.of(new Example("INTERMARCHE SUPER", COURSES),
                new Example("INTERMARCHE CONTACT", COURSES), new Example("CINEMA PATHE", LOISIRS)));

        var guess = model.guess("INTERMARC");

        assertThat(guess.categoryId()).isEqualTo(COURSES);
        assertThat(guess.word()).isEqualTo("intermarche");
        // Moins de 5 lettres : pas de rapprochement.
        assertThat(model.guess("INTE")).isEqualTo(CategoryGuess.NONE);
    }

    @Test
    void the_amount_helps_but_never_decides_alone() {
        var examples = new ArrayList<Example>();
        for (int i = 0; i < 3; i++) {
            examples.add(new Example("SCI LES TILLEULS", LOGEMENT, 85_000, false));
            examples.add(new Example("BOUTIQUE DU PORT", COURSES, 1_200, false));
        }
        examples.add(new Example("VIREMENT MARTIN", LOGEMENT, 85_000, false));
        examples.add(new Example("VIREMENT MARTIN", COURSES, 1_500, false));
        var model = CategoryModel.train(examples);

        // « martin » est partagé à égalité : le montant départage.
        assertThat(model.guess("VIREMENT MARTIN", 85_000).categoryId()).isEqualTo(LOGEMENT);
        assertThat(model.guess("VIREMENT MARTIN", 1_400).categoryId()).isEqualTo(COURSES);
        // Aucun mot connu : rien, quel que soit le montant.
        assertThat(model.guess("XYZ", 85_000)).isEqualTo(CategoryGuess.NONE);
    }

    @Test
    void a_correction_counts_double_and_strictness_raises_the_bar() {
        var corrected = List.of(new Example("BRICOMAX", LOISIRS, 0, true), new Example("BRICOMAX", LOISIRS, 0, true),
                new Example("BRICOMAX", COURSES, 0, false), new Example("CINEMA PATHE", COURSES, 0, false));

        var guess = CategoryModel.train(corrected).guess("BRICOMAX");

        assertThat(guess.categoryId()).isEqualTo(LOISIRS);
        assertThat(guess.examples()).isEqualTo(2);
        // 88 % de confiance : probable d'ordinaire, à vérifier quand l'appli doit être prudente.
        var plain = List.of(new Example("CAFE", LOISIRS), new Example("CAFE", LOISIRS), new Example("CAFE", LOISIRS),
                new Example("PAIN", COURSES));
        assertThat(CategoryModel.train(plain).guess("CAFE").confidence()).isEqualTo(Confidence.LIKELY);
        assertThat(CategoryModel.train(plain, true).guess("CAFE").confidence()).isEqualTo(Confidence.CHECK);
    }

    @Test
    void ranking_and_popular_categories() {
        var model = CategoryModel.train(List.of(new Example("CINEMA PATHE", LOISIRS),
                new Example("CINEMA UGC", LOISIRS), new Example("CINEMA DU COIN", COURSES),
                new Example("PAIN", COURSES), new Example("PAIN", COURSES)));

        assertThat(model.ranking("CINEMA GAUMONT", 0)).startsWith(LOISIRS, COURSES);
        assertThat(model.ranking("XYZ", 0)).isEmpty();
        assertThat(model.popular()).containsExactly(COURSES, LOISIRS);
    }

    @Test
    void monthly_pattern_needs_three_consecutive_months_and_close_amounts() {
        var start = LocalDate.of(2026, 9, 5);
        assertThat(MonthlyPattern.isMonthly(List.of(Map.entry(start, 999L), Map.entry(start.plusMonths(1), 999L),
                Map.entry(start.plusMonths(2), 1049L)))).isTrue();
        assertThat(MonthlyPattern.isMonthly(List.of(Map.entry(start, 999L), Map.entry(start.plusMonths(1), 999L),
                Map.entry(start.plusMonths(3), 999L)))).isFalse();
        assertThat(MonthlyPattern.isMonthly(List.of(Map.entry(start, 999L), Map.entry(start.plusMonths(1), 2500L),
                Map.entry(start.plusMonths(2), 999L)))).isFalse();
        assertThat(MonthlyPattern.isMonthly(List.of(Map.entry(start, 999L), Map.entry(start.plusMonths(1), 999L))))
                .isFalse();
    }

    @Test
    void new_families_are_recognised() {
        assertThat(CategoryFamilies.of("foncia")).map(CategoryFamilies.Family::name).contains("Logement");
        assertThat(CategoryFamilies.of("restos du coeur")).map(CategoryFamilies.Family::name).contains("Dons");
        assertThat(CategoryFamilies.of("kiloutou")).map(CategoryFamilies.Family::name).contains("Location de matériel");
        assertThat(CategoryFamilies.of("mondial relay")).map(CategoryFamilies.Family::name).contains("Poste");
        assertThat(CategoryFamilies.of("relay gare")).map(CategoryFamilies.Family::name).contains("Tabac et presse");
        assertThat(CategoryFamilies.of("pathe")).map(CategoryFamilies.Family::name).contains("Loisirs");
        assertThat(CategoryFamilies.of("marie blachere")).map(CategoryFamilies.Family::name).contains("Courses");
    }
}
