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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.github.doriangrelu.lifemanager.budget.StatementApi.JSON;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.JSON_LIST;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.csvWith;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.find;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.header;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.idOf;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.list;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.route;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.row;
import static io.github.doriangrelu.lifemanager.household.HouseholdApi.failure;
import static org.assertj.core.api.Assertions.assertThat;

/** v0.20.0 : classement à la chaîne (annuler, autres catégories, commerçant mensuel) et correction depuis le Budget. */
@MicronautTest(transactional = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ClassificationRunIntegrationTest extends IntegrationTestSupport {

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
    void correcting_an_imported_expense_from_the_budget_updates_its_merchant_rule() {
        var home = api.newHome();
        var categories = api.get(home, "/expense-categories", JSON_LIST);
        api.importAll(home, csvWith("CAFE DU COIN", "3,00", TODAY));
        var expenseId = expenseIds(group(home, "cafe du coin")).getFirst();

        correct(home, expenseId, idOf(categories, "restaurants"));

        assertThat(list(overview(home), "groups")).isEmpty();
        assertThat(find(list(overview(home), "rules"), "cafe du coin", "key"))
                .containsEntry("categoryId", idOf(categories, "restaurants").toString());
        // Une 2e correction déplace la règle : les prochains imports suivent.
        correct(home, expenseId, idOf(categories, "loisirs"));
        var next = StatementApi.lines(api.preview(home, csvWith("CAFE DU COIN", "4,00", TODAY.minusDays(1))));
        assertThat(next.getFirst()).containsEntry("categoryId", idOf(categories, "loisirs").toString())
                .containsEntry("confidence", "SURE");
    }

    @Test
    void the_last_classification_can_be_undone() {
        var home = api.newHome();
        var categories = api.get(home, "/expense-categories", JSON_LIST);
        api.importAll(home, header() + row(TODAY, "Paiement par carte", "X9999 BAR DU PORT 01/12", "4,00", "")
                + row(TODAY, "Paiement par carte", "X9999 BAR DU PORT 02/12", "5,00", ""));
        var before = group(home, "bar du port");
        var other = UUID.fromString(String.valueOf(before.get("categoryId")));
        assertThat(((List<?>) before.get("alternatives")).stream().map(String::valueOf).toList()).isNotEmpty()
                .doesNotContain(other.toString());

        post(home, "/merchants/bar%20du%20port", Map.of("categoryId", idOf(categories, "restaurants")));
        assertThat(list(overview(home), "groups")).isEmpty();
        var undo = new HashMap<String, Object>(Map.of("expenseIds", expenseIds(before), "categoryId", other,
                "toReview", false));
        var stranger = api.newHome();
        var foreign = HttpRequest.POST(route(home, CLASSIFICATION + "/merchants/bar%20du%20port/undo"), undo)
                .bearerAuth(stranger.owner());
        assertThat(failure(() -> http.exchange(foreign)).getStatus().getCode()).isEqualTo(404);
        http.exchange(HttpRequest.POST(route(home, CLASSIFICATION + "/merchants/bar%20du%20port/undo"), undo)
                .bearerAuth(home.owner()));

        assertThat(group(home, "bar du port")).containsEntry("count", 2).containsEntry("categoryId", other.toString());
        assertThat(list(overview(home), "rules")).isEmpty();
    }

    @Test
    void a_merchant_back_every_month_is_proposed_as_a_subscription() {
        var home = api.newHome();
        var abonnements = idOf(api.get(home, "/expense-categories", JSON_LIST), "abonnements");
        var csv = header();
        for (int month = 0; month < 3; month++) {
            csv += row(TODAY.minusMonths(month), "Paiement par carte", "X9999 STREAMZ 01/12", "9,99", "");
        }
        api.importAll(home, csv);

        assertThat(group(home, "streamz")).containsEntry("monthly", true).containsEntry("count", 3);
        @SuppressWarnings("unchecked")
        var guess = (Map<String, Object>) group(home, "streamz").get("guess");
        assertThat(guess).containsEntry("categoryId", abonnements.toString()).containsEntry("confidence", "CHECK");
    }

    private Map<String, Object> overview(StatementApi.Home home) {
        return api.get(home, CLASSIFICATION, JSON);
    }

    private Map<String, Object> group(StatementApi.Home home, String key) {
        return find(list(overview(home), "groups"), key, "key");
    }

    private static List<String> expenseIds(Map<String, Object> group) {
        return ((List<?>) group.get("expenseIds")).stream().map(String::valueOf).toList();
    }

    private void correct(StatementApi.Home home, String expenseId, UUID category) {
        var body = Map.<String, Object>of("amountCents", 300, "categoryId", category, "spentOn", TODAY.toString(),
                "paidBy", home.ownerId(), "label", "CAFE DU COIN");
        http.exchange(HttpRequest.PUT(route(home, "/expenses/" + expenseId), body).bearerAuth(home.owner()));
    }

    private void post(StatementApi.Home home, String path, Object body) {
        http.exchange(HttpRequest.POST(route(home, CLASSIFICATION + path), body).bearerAuth(home.owner()));
    }
}
