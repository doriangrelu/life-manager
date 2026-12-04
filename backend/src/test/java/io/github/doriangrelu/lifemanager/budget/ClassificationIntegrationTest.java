package io.github.doriangrelu.lifemanager.budget;

import io.github.doriangrelu.lifemanager.support.IntegrationTestSupport;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.client.BlockingHttpClient;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static io.github.doriangrelu.lifemanager.budget.StatementApi.JSON;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.JSON_LIST;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.csvWith;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.find;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.header;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.idOf;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.importBody;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.lines;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.list;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.route;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.row;
import static io.github.doriangrelu.lifemanager.household.HouseholdApi.failure;
import static org.assertj.core.api.Assertions.assertThat;

/** v0.19.0 : classement en tout temps, petit modèle local, règles apprises, suggestions de catégories. */
@MicronautTest(transactional = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ClassificationIntegrationTest extends IntegrationTestSupport {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Europe/Paris"));
    private static final String CLASSIFICATION = "/classification";

    @Inject
    @Client("/")
    HttpClient client;

    BlockingHttpClient http;
    StatementApi api;

    @BeforeAll
    void setUp() {
        http = client.toBlocking();
        api = new StatementApi(http, KEYCLOAK);
    }

    @Test
    void merchants_left_in_other_are_classified_in_one_choice() {
        var home = api.newHome();
        var restaurants = idOf(api.get(home, "/expense-categories", JSON_LIST), "restaurants");
        api.importAll(home, header() + row(TODAY, "Paiement par carte", "X9999 CAFE DU COIN 01/12", "2,00", "")
                + row(TODAY, "Paiement par carte", "X9999 CAFE DU COIN 02/12", "2,00", ""));
        api.importAll(home, csvWith("BOUTIQUE INCONNUE", "5,00", TODAY));

        // Les deux cafés en « Autre » forment un seul groupe ; le badge compte 3 opérations.
        assertThat(find(groups(home), "cafe du coin", "key")).containsEntry("count", 2).containsEntry("totalCents", 400)
                .containsEntry("toReview", false);
        assertThat(api.get(home, CLASSIFICATION + "/count", JSON)).containsEntry("count", 3);

        // Un choix les reclasse tous et devient la règle des imports suivants.
        assertThat(classify(home, "cafe du coin", Map.of("categoryId", restaurants))).containsEntry("reclassified", 2);
        var next = lines(api.preview(home, csvWith("CAFE DU COIN", "3,00", TODAY.minusDays(1))));
        assertThat(next.getFirst()).containsEntry("categoryId", restaurants.toString());

        // « Laisser en Autre » : rien ne bouge, mais le commerçant ne revient plus.
        assertThat(classify(home, "boutique inconnue", Map.of("keep", true))).containsEntry("reclassified", 0);
        assertThat(groups(home)).isEmpty();
    }

    @Test
    void the_model_learns_from_manual_expenses_and_a_doubtful_proposal_stays_to_check() {
        var home = api.newHome();
        var categories = api.get(home, "/expense-categories", JSON_LIST);
        var courses = idOf(categories, "courses");
        var loisirs = idOf(categories, "loisirs");
        api.addExpense(home, 120, courses, TODAY, "Boulangerie Paul");
        api.addExpense(home, 250, courses, TODAY, "Boulangerie Dupont");
        api.addExpense(home, 1500, loisirs, TODAY, "Fleuriste Rose");

        var guess = api.get(home, CLASSIFICATION + "/guess?label=Boulangerie%20Martin", JSON);
        assertThat(guess).containsEntry("categoryId", courses.toString()).containsEntry("confidence", "LIKELY")
                .containsEntry("word", "boulangerie").containsEntry("examples", 2);

        // Import : une seule fleuriste connue, la proposition est « à vérifier ».
        var preview = lines(api.preview(home, csvWith("FLEURISTE LYS", "20,00", TODAY)));
        assertThat(preview.getFirst()).containsEntry("categoryId", loisirs.toString())
                .containsEntry("confidence", "CHECK");
        api.importLines(home, importBody(home, preview, Map.of()));

        // Gardée telle quelle : elle reste à confirmer, et le bilan de l'import est gardé.
        var overview = api.get(home, CLASSIFICATION, JSON);
        assertThat(find(list(overview, "groups"), "fleuriste lys", "key")).containsEntry("toReview", true)
                .containsEntry("categoryId", loisirs.toString());
        assertThat(list(overview, "imports").getFirst()).containsEntry("proposed", 1).containsEntry("accepted", 1)
                .containsEntry("percent", 100);

        // Confirmée : elle quitte la liste et le commerçant a désormais sa règle.
        assertThat(classify(home, "fleuriste lys", Map.of("categoryId", loisirs))).containsEntry("reclassified", 0);
        overview = api.get(home, CLASSIFICATION, JSON);
        assertThat(list(overview, "groups")).isEmpty();
        assertThat(find(list(overview, "rules"), "fleuriste lys", "key")).containsEntry("categoryId", loisirs.toString());
    }

    @Test
    void suggestions_create_categories_and_rules_can_be_changed_or_forgotten() {
        var home = api.newHome();
        var loisirs = idOf(api.get(home, "/expense-categories", JSON_LIST), "loisirs");
        api.importAll(home, header() + row(TODAY, "Paiement par carte", "X9999 LEROY MERLIN 01/12", "45,00", "")
                + row(TODAY, "Paiement par carte", "X9999 CASTORAMA 02/12", "12,00", ""));

        var suggestion = list(api.get(home, CLASSIFICATION, JSON), "suggestions").getFirst();
        assertThat(suggestion).containsEntry("family", "Bricolage").containsEntry("count", 2);
        assertThat(suggestion.get("existingCategoryId")).isNull();

        var applied = post(home, CLASSIFICATION + "/suggestions/Bricolage", Map.of());
        assertThat(applied).containsEntry("classified", 2);
        var bricolage = idOf(api.get(home, "/expense-categories", JSON_LIST), "bricolage");
        var overview = api.get(home, CLASSIFICATION, JSON);
        assertThat(list(overview, "groups")).isEmpty();
        assertThat(find(list(overview, "rules"), "castorama", "key")).containsEntry("categoryId", bricolage.toString());

        http.exchange(HttpRequest.PUT(route(home, CLASSIFICATION + "/rules/castorama"), Map.of("categoryId", loisirs))
                .bearerAuth(home.owner()));
        assertThat(find(rules(home), "castorama", "key")).containsEntry("categoryId", loisirs.toString());
        http.exchange(HttpRequest.DELETE(route(home, CLASSIFICATION + "/rules/castorama")).bearerAuth(home.owner()));
        assertThat(rules(home)).extracting(rule -> rule.get("key")).containsExactly("leroy merlin");
    }

    @Test
    void known_organisations_are_proposed_and_a_new_category_is_created_from_a_merchant() {
        var home = api.newHome();
        var logement = idOf(api.get(home, "/expense-categories", JSON_LIST), "logement");
        var csv = header() + row(TODAY, "Paiement par carte", "X9999 EDF 01/12", "80,00", "");
        for (int i = 0; i < 3; i++) {
            csv += row(TODAY, "Paiement par carte", "X9999 GMF ASSURANCES 0" + (i + 1) + "/12", "45,00", "");
        }
        var preview = lines(api.preview(home, csv));
        assertThat(find(preview, "EDF", "label")).containsEntry("categoryId", logement.toString())
                .containsEntry("confidence", "LIKELY");
        assertThat(find(preview, "GMF ASSURANCES", "label")).containsEntry("confidence", "NONE");
        api.importLines(home, importBody(home, preview, Map.of()));

        // GMF reste à classer : la famille « Assurances » est reconnue et sa création suggérée.
        var overview = api.get(home, CLASSIFICATION, JSON);
        assertThat(find(list(overview, "groups"), "gmf assurances", "key")).containsEntry("family", "Assurances");
        assertThat(find(list(overview, "suggestions"), "Assurances", "family")).containsEntry("count", 3);

        // Nouvelle catégorie en un geste depuis le commerçant.
        assertThat(classify(home, "gmf assurances", Map.of("newCategoryName", "Assurances")))
                .containsEntry("reclassified", 3);
        var assurances = idOf(api.get(home, "/expense-categories", JSON_LIST), "assurances");
        assertThat(find(rules(home), "gmf assurances", "key")).containsEntry("categoryId", assurances.toString());
    }

    @Test
    void other_households_and_invalid_requests_are_refused() {
        var home = api.newHome();
        var stranger = api.newHome();
        for (var path : List.of(CLASSIFICATION, CLASSIFICATION + "/count", CLASSIFICATION + "/guess?label=pain")) {
            var request = HttpRequest.GET(route(home, path)).bearerAuth(stranger.owner());
            assertThat(failure(() -> http.exchange(request)).getStatus().getCode()).as(path).isEqualTo(404);
        }
        var keep = HttpRequest.POST(route(home, CLASSIFICATION + "/merchants/cafe"), Map.of("keep", true));
        assertThat(failure(() -> http.exchange(keep.bearerAuth(stranger.owner()))).getStatus().getCode()).isEqualTo(404);
        var forget = HttpRequest.DELETE(route(home, CLASSIFICATION + "/rules/cafe")).bearerAuth(stranger.owner());
        assertThat(failure(() -> http.exchange(forget)).getStatus().getCode()).isEqualTo(404);
        var both = HttpRequest.POST(route(home, CLASSIFICATION + "/merchants/cafe"), Map.of()).bearerAuth(home.owner());
        assertThat(failure(() -> http.exchange(both)).getStatus().getCode()).isEqualTo(400);
        var noLabel = HttpRequest.GET(route(home, CLASSIFICATION + "/guess")).bearerAuth(home.owner());
        assertThat(failure(() -> http.exchange(noLabel)).getStatus().getCode()).isEqualTo(400);
        var unknown = HttpRequest.POST(route(home, CLASSIFICATION + "/suggestions/Jardinage"), Map.of())
                .bearerAuth(home.owner());
        assertThat(failure(() -> http.exchange(unknown)).getStatus().getCode()).isEqualTo(400);
    }

    private List<Map<String, Object>> groups(StatementApi.Home home) {
        return list(api.get(home, CLASSIFICATION, JSON), "groups");
    }

    private List<Map<String, Object>> rules(StatementApi.Home home) {
        return list(api.get(home, CLASSIFICATION, JSON), "rules");
    }

    private Map<String, Object> classify(StatementApi.Home home, String key, Map<String, Object> body) {
        return post(home, CLASSIFICATION + "/merchants/" + key.replace(" ", "%20"), body);
    }

    private Map<String, Object> post(StatementApi.Home home, String path, Object body) {
        return http.retrieve(HttpRequest.POST(route(home, path), body).bearerAuth(home.owner()), JSON);
    }
}
