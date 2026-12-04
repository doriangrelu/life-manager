package io.github.doriangrelu.lifemanager.budget;

import io.github.doriangrelu.lifemanager.support.IntegrationTestSupport;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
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
import static io.github.doriangrelu.lifemanager.budget.StatementApi.multipart;
import static io.github.doriangrelu.lifemanager.budget.StatementApi.row;
import static io.github.doriangrelu.lifemanager.household.HouseholdApi.failure;
import static org.assertj.core.api.Assertions.assertThat;

/** Lot 10a : import de relevés, idempotent, avec rapprochement et catégories apprises. */
@MicronautTest(transactional = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class StatementImportIntegrationTest extends IntegrationTestSupport {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Europe/Paris"));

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
    void a_statement_is_previewed_imported_once_and_its_categories_are_learned() {
        var home = api.newHome();
        var categories = api.get(home, "/expense-categories", JSON_LIST);
        var loisirs = idOf(categories, "loisirs");
        // Déjà saisi à la main : le prélèvement de 29,99 € sera rapproché.
        api.addExpense(home, 2999, idOf(categories, "abonnements"), TODAY, null);

        var preview = api.preview(home, csv());
        assertThat(preview.get("alreadyImported")).isEqualTo(0);
        var lines = lines(preview);
        assertThat(lines).hasSize(6);
        assertThat(find(lines, "Intermarché", "label")).containsEntry("decision", "IMPORT")
                .containsEntry("categoryId", idOf(categories, "courses").toString())
                .containsEntry("confidence", "LIKELY");
        assertThat(find(lines, "Orange", "label")).containsEntry("decision", "MATCH");
        assertThat(find(lines, "WEB M.OU MME TESTEUR JEAN", "label")).containsEntry("reason", "INTERNAL_TRANSFER");

        // Le membre classe le cinéma en Loisirs et importe tout ce qui est proposé.
        var body = importBody(home, lines, Map.of("GRAND REX PARIS", loisirs));
        assertThat(api.importLines(home, body).get("created")).isEqualTo(4);
        assertThat(month(home).get("totalCents")).isEqualTo(2999 + 1787 + 200 + 200 + 950);

        // Même relevé : tout est déjà importé ; double envoi : rien de créé.
        var again = api.preview(home, csv());
        assertThat(lines(again)).isEmpty();
        assertThat(again.get("alreadyImported")).isEqualTo(6);
        assertThat(api.importLines(home, body).get("created")).isEqualTo(0);

        // Nouveau relevé : la catégorie apprise est proposée, avec une confiance « sûre ».
        var next = lines(api.preview(home, csvWith("GRAND REX PARIS", "12,00", TODAY)));
        assertThat(next.getFirst()).containsEntry("categoryId", loisirs.toString()).containsEntry("confidence", "SURE");
    }

    @Test
    void invalid_files_and_other_households_are_refused() {
        var home = api.newHome();
        var stranger = api.newHome();
        assertThat(failure(() -> api.preview(home, "pas un relevé")).getStatus().getCode())
                .isEqualTo(HttpStatus.BAD_REQUEST.getCode());
        assertThat(failure(() -> http.exchange(HttpRequest.POST("/api/households/" + home.household()
                + "/statements/preview", multipart(csv())).contentType(MediaType.MULTIPART_FORM_DATA)
                .bearerAuth(stranger.owner()))).getStatus().getCode()).isEqualTo(HttpStatus.NOT_FOUND.getCode());
        var body = Map.of("payerId", stranger.ownerId(), "lines", List.of());
        assertThat(failure(() -> api.importLines(home, body)).getStatus().getCode())
                .isEqualTo(HttpStatus.BAD_REQUEST.getCode());
    }

    // Toutes datées du jour : le total du mois ne dépend pas de la date des tests.
    private static String csv() {
        return header()
                + row(TODAY, "Paiement par carte", "X9999 DELVIL SA VENELLES 01/12 - Intermarché", "17,87", "")
                + row(TODAY, "Prélèvement", "ORANGE SA-ORANGE - Orange - Votre abonnement fibre", "29,99", "")
                + row(TODAY, "Paiement par carte", "X9999 CAFE DU COIN 01/12", "2,00", "")
                + row(TODAY, "Paiement par carte", "X9999 CAFE DU COIN 01/12", "2,00", "")
                + row(TODAY, "Virement émis", "WEB M.OU MME TESTEUR JEAN", "500,00", "")
                + row(TODAY, "Paiement par carte", "X9999 GRAND REX PARIS 02/12", "9,50", "");
    }

    private Map<String, Object> month(StatementApi.Home home) {
        return api.get(home, "/budget/" + TODAY.toString().substring(0, 7), JSON);
    }
}
