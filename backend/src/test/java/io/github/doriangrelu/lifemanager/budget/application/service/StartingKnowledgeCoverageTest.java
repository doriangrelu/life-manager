package io.github.doriangrelu.lifemanager.budget.application.service;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLabels;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryFamilies;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.CategoryModel;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.Confidence;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Couverture des connaissances de départ sur des libellés fictifs d'un relevé courant (foyer neuf : catégories par
 * défaut, aucune règle, rien d'appris). Avant = règles de départ de la v0.19.0 ; après = dictionnaire des familles.
 */
class StartingKnowledgeCoverageTest {

    // Règles de départ de la v0.19.0 (mot exact de la clé du commerçant).
    private static final Set<String> OLD_SEEDS = Set.of("intermarche", "carrefour", "lidl", "leclerc", "auchan",
            "picard", "franprix", "monoprix", "aldi", "orange", "spotify", "netflix", "deezer", "bouygues", "sfr",
            "esso", "totalenergies", "autoroutes", "pharmacie", "restaurant", "pizza", "sushi", "burger", "brasserie");

    private static final List<String> LABELS = List.of(
            "EDF", "ENGIE", "GMF ASSURANCES", "MAAF ASSURANCES", "MACIF", "AXA FRANCE IARD", "HARMONIE MUTUELLE",
            "FREE MOBILE", "ORANGE", "SFR", "BOUYGUES TELECOM", "NETFLIX COM", "SPOTIFY", "AMAZON PRIME",
            "CANAL PLUS", "DISNEY PLUS", "INTERMARCHE", "CARREFOUR MARKET", "E.LECLERC", "LIDL", "SUPER U",
            "AUCHAN", "MONOPRIX", "GRAND FRAIS", "PICARD", "BIOCOOP", "BOULANGERIE DU CENTRE", "BOUCHERIE MARTIN",
            "TOTALENERGIES", "ESSO EXPRESS", "STATION U", "SHELL", "VINCI AUTOROUTES", "SANEF", "PARKING INDIGO",
            "SNCF CONNECT", "RATP", "UBER", "BLABLACAR", "NORAUTO", "FEU VERT", "GARAGE DU CENTRE",
            "CONTROLE TECHNIQUE DEKRA", "PHARMACIE DE LA GARE", "DR DUPONT", "CABINET DENTAIRE",
            "LABORATOIRE CERBALLIANCE", "DOCTOLIB", "OPTIC 2000", "DGFIP IMPOT", "TRESOR PUBLIC AMENDES",
            "FRAIS BANCAIRES", "COTISATION CARTE", "MCDONALD S", "BURGER KING", "DELIVEROO", "UBER EATS",
            "PIZZERIA NAPOLI", "RESTAURANT LE MARAIS", "STARBUCKS", "LEROY MERLIN", "CASTORAMA", "IKEA",
            "BRICOMARCHE", "JARDILAND", "ZARA", "H&M", "KIABI", "DECATHLON", "BASIC FIT", "INTERSPORT",
            "KING JOUET", "VERTBAUDET", "MAXI ZOO", "ZOOPLUS", "CLINIQUE VETERINAIRE", "AIRBNB", "BOOKING COM",
            "EASYJET", "IBIS", "FNAC", "DARTY", "BOULANGER", "LDLC", "AMAZON MARKETPLACE", "CDISCOUNT",
            "VINTED", "LEBONCOIN", "COIFFEUR TCHIP", "SEPHORA", "INTERFLORA", "PAYPAL", "CHEZ MARCEL",
            "ASSOCIATION SPORTIVE", "SARL DUPUIS", "VIR MAMAN",
            // v0.20.0 : familles ajoutées
            "FONCIA LYON", "RESTOS DU COEUR", "PATHE BELLECOUR", "MARIE BLACHERE", "KILOUTOU", "LA POSTE",
            "FDJ", "RELAY GARE", "UGC CINE CITE", "POPEYES", "LOYER SCI", "CROUS");

    // Catégories par défaut d'un foyer neuf.
    private final Map<String, UUID> defaults = Map.of("courses", UUID.randomUUID(), "logement", UUID.randomUUID(),
            "transport", UUID.randomUUID(), "santé", UUID.randomUUID(), "loisirs", UUID.randomUUID(),
            "restaurants", UUID.randomUUID(), "abonnements", UUID.randomUUID());

    @Test
    void the_starting_knowledge_classifies_most_common_operations_of_a_new_household() {
        var guesser = new HouseholdGuesser(Map.of(), CategoryModel.train(List.of()),
                CategoryFamilies.categoriesFor(defaults));
        int before = 0;
        var after = new HashMap<Confidence, Integer>();
        int recognised = 0;
        for (var label : LABELS) {
            var key = BankLabels.key(label);
            before += List.of(key.split(" ")).stream().anyMatch(OLD_SEEDS::contains) ? 1 : 0;
            after.merge(guesser.guess(key, label).confidence(), 1, Integer::sum);
            recognised += CategoryFamilies.of(key).isPresent() ? 1 : 0;
        }
        int proposed = LABELS.size() - after.getOrDefault(Confidence.NONE, 0);
        System.out.printf("COUVERTURE sur %d libellés : avant %d (%d %%), après %d (%d %%) dont %d probables et %d à "
                        + "vérifier ; familles reconnues %d (%d %%)%n", LABELS.size(), before,
                before * 100 / LABELS.size(), proposed, proposed * 100 / LABELS.size(),
                after.getOrDefault(Confidence.LIKELY, 0), after.getOrDefault(Confidence.CHECK, 0), recognised,
                recognised * 100 / LABELS.size());
        assertThat(proposed).isGreaterThan(before * 2);
        assertThat(recognised * 100 / LABELS.size()).isGreaterThanOrEqualTo(85);
    }
}
