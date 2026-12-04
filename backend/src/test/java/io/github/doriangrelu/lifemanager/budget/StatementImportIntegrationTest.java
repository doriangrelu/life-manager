package io.github.doriangrelu.lifemanager.budget;

import io.github.doriangrelu.lifemanager.household.HouseholdApi;
import io.github.doriangrelu.lifemanager.support.IntegrationTestSupport;
import io.micronaut.core.type.Argument;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.BlockingHttpClient;
import io.micronaut.http.client.HttpClient;
import io.micronaut.http.client.annotation.Client;
import io.micronaut.http.client.multipart.MultipartBody;
import io.micronaut.test.extensions.junit5.annotation.MicronautTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.nio.charset.Charset;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.github.doriangrelu.lifemanager.household.HouseholdApi.failure;
import static org.assertj.core.api.Assertions.assertThat;

/** Lot 10a : import de relevés, idempotent, avec rapprochement et catégories apprises. */
@MicronautTest(transactional = false)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class StatementImportIntegrationTest extends IntegrationTestSupport {

    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Europe/Paris"));
    private static final DateTimeFormatter FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Argument<Map<String, Object>> JSON = Argument.mapOf(String.class, Object.class);
    private static final Argument<List<Map<String, Object>>> JSON_LIST = Argument.listOf(JSON);

    @Inject
    @Client("/")
    HttpClient client;

    BlockingHttpClient http;
    HouseholdApi households;

    @BeforeAll
    void setUp() {
        http = client.toBlocking();
        households = new HouseholdApi(http);
    }

    @Test
    void a_statement_is_previewed_imported_once_and_its_categories_are_learned() {
        var home = newHome();
        var categories = get(home, "/expense-categories", JSON_LIST);
        var loisirs = idOf(categories, "loisirs");
        // Déjà saisi à la main : le prélèvement de 29,99 € sera rapproché.
        addExpense(home, 2999, idOf(categories, "abonnements"), TODAY);

        var preview = preview(home, csv());
        assertThat(preview.get("alreadyImported")).isEqualTo(0);
        var lines = lines(preview);
        assertThat(lines).hasSize(6);
        assertThat(decision(lines, "Intermarché")).containsEntry("decision", "IMPORT")
                .containsEntry("categoryId", idOf(categories, "courses").toString());
        assertThat(decision(lines, "Orange")).containsEntry("decision", "MATCH");
        assertThat(decision(lines, "WEB M.OU MME TESTEUR JEAN")).containsEntry("reason", "INTERNAL_TRANSFER");

        // Le membre classe le cinéma en Loisirs et importe tout ce qui est proposé.
        var body = importBody(home, lines, Map.of("CINEMA DU PARC", loisirs));
        assertThat(importLines(home, body).get("created")).isEqualTo(4);
        assertThat(month(home).get("totalCents")).isEqualTo(2999 + 1787 + 200 + 200 + 950);

        // Même relevé : tout est déjà importé ; double envoi : rien de créé.
        var again = preview(home, csv());
        assertThat(lines(again)).isEmpty();
        assertThat(again.get("alreadyImported")).isEqualTo(6);
        assertThat(importLines(home, body).get("created")).isEqualTo(0);

        // Nouveau relevé : la catégorie apprise est proposée.
        var next = lines(preview(home, csvWith("CINEMA DU PARC", "12,00", TODAY)));
        assertThat(next.getFirst()).containsEntry("categoryId", loisirs.toString());
    }

    @Test
    void merchants_left_in_other_are_classified_in_one_choice() {
        var home = newHome();
        var categories = get(home, "/expense-categories", JSON_LIST);
        var restaurants = idOf(categories, "restaurants");
        importLines(home, importBody(home, lines(preview(home, csv())), Map.of()));
        importLines(home, importBody(home, lines(preview(home, csvWith("BOUTIQUE INCONNUE", "5,00", TODAY))),
                Map.of()));

        // Les deux cafés en « Autre » forment un seul groupe.
        var cafe = group(unclassified(home), "cafe du coin");
        assertThat(cafe).containsEntry("count", 2).containsEntry("totalCents", 400);

        // Un choix les reclasse tous et devient la règle des imports suivants.
        assertThat(classify(home, "cafe du coin", Map.of("categoryId", restaurants)).get("reclassified"))
                .isEqualTo(2);
        var byCategory = month(home).get("byCategory").toString();
        assertThat(byCategory).contains(restaurants.toString());
        var next = lines(preview(home, csvWith("CAFE DU COIN", "3,00", TODAY.minusDays(1))));
        assertThat(next.getFirst()).containsEntry("categoryId", restaurants.toString());

        // « Laisser en Autre » : rien ne bouge, mais le commerçant ne revient plus.
        assertThat(classify(home, "boutique inconnue", Map.of("keep", true)).get("reclassified")).isEqualTo(0);
        assertThat(unclassified(home)).extracting(g -> g.get("key")).doesNotContain("cafe du coin",
                "boutique inconnue");
    }

    @Test
    void unclassified_merchants_of_another_household_are_hidden() {
        var home = newHome();
        var stranger = newHome();
        var list = HttpRequest.GET(route(home, "/expenses/unclassified")).bearerAuth(stranger.owner);
        assertThat(failure(() -> http.exchange(list)).getStatus().getCode()).isEqualTo(HttpStatus.NOT_FOUND.getCode());
        var keep = HttpRequest.POST(route(home, "/expenses/unclassified/cafe"), Map.of("keep", true))
                .bearerAuth(stranger.owner);
        assertThat(failure(() -> http.exchange(keep)).getStatus().getCode()).isEqualTo(HttpStatus.NOT_FOUND.getCode());
        var both = HttpRequest.POST(route(home, "/expenses/unclassified/cafe"), Map.of()).bearerAuth(home.owner);
        assertThat(failure(() -> http.exchange(both)).getStatus().getCode())
                .isEqualTo(HttpStatus.BAD_REQUEST.getCode());
    }

    private List<Map<String, Object>> unclassified(Home home) {
        return get(home, "/expenses/unclassified", JSON_LIST);
    }

    private Map<String, Object> classify(Home home, String key, Map<String, Object> body) {
        var path = route(home, "/expenses/unclassified/" + key.replace(" ", "%20"));
        return http.retrieve(HttpRequest.POST(path, body).bearerAuth(home.owner), JSON);
    }

    private static Map<String, Object> group(List<Map<String, Object>> groups, String key) {
        return groups.stream().filter(g -> key.equals(g.get("key"))).findFirst().orElseThrow();
    }

    @Test
    void invalid_files_and_other_households_are_refused() {
        var home = newHome();
        var stranger = newHome();
        assertThat(failure(() -> preview(home, "pas un relevé")).getStatus().getCode())
                .isEqualTo(HttpStatus.BAD_REQUEST.getCode());
        assertThat(failure(() -> http.exchange(HttpRequest.POST("/api/households/" + home.household
                + "/statements/preview", multipart(csv())).contentType(MediaType.MULTIPART_FORM_DATA)
                .bearerAuth(stranger.owner))).getStatus().getCode()).isEqualTo(HttpStatus.NOT_FOUND.getCode());
        var body = Map.of("payerId", stranger.ownerId, "lines", List.of());
        assertThat(failure(() -> importLines(home, body)).getStatus().getCode())
                .isEqualTo(HttpStatus.BAD_REQUEST.getCode());
    }

    // ---------- relevés fictifs ----------

    // Toutes datées du jour : le total du mois ne dépend pas de la date des tests.
    private static String csv() {
        return header()
                + row(TODAY, "Paiement par carte", "X9999 DELVIL SA VENELLES 01/12 - Intermarché", "17,87", "")
                + row(TODAY, "Prélèvement", "ORANGE SA-ORANGE - Orange - Votre abonnement fibre", "29,99", "")
                + row(TODAY, "Paiement par carte", "X9999 CAFE DU COIN 01/12", "2,00", "")
                + row(TODAY, "Paiement par carte", "X9999 CAFE DU COIN 01/12", "2,00", "")
                + row(TODAY, "Virement émis", "WEB M.OU MME TESTEUR JEAN", "500,00", "")
                + row(TODAY, "Paiement par carte", "X9999 CINEMA DU PARC 02/12", "9,50", "");
    }

    private static String csvWith(String merchant, String amount, LocalDate day) {
        return header() + row(day, "Paiement par carte", "X9999 " + merchant + " 01/12", amount, "");
    }

    private static String header() {
        return "\nJEAN TESTEUR\nCompte de Dépôt carte n° 99999999999;\n\n"
                + "Date d'opération;Libellé;Débit euros;Crédit euros;\n";
    }

    private static String row(LocalDate day, String kind, String detail, String debit, String credit) {
        return FR.format(day) + ";\"" + kind + "\n" + detail + "\n\n\";" + debit + ";" + credit + ";\n";
    }

    // ---------- outils ----------

    private record Home(String owner, UUID ownerId, UUID household) {
    }

    private Home newHome() {
        var token = "token-" + UUID.randomUUID();
        KEYCLOAK.activeToken(token, UUID.randomUUID() + "@example.org", "Jean Testeur");
        var ownerId = UUID.fromString(String.valueOf(http.retrieve(HttpRequest.GET("/api/whoami").bearerAuth(token),
                Map.class).get("userId")));
        return new Home(token, ownerId, households.create(token, "Maison").id());
    }

    private Map<String, Object> preview(Home home, String content) {
        return http.retrieve(HttpRequest.POST(route(home, "/statements/preview"), multipart(content))
                .contentType(MediaType.MULTIPART_FORM_DATA).bearerAuth(home.owner), JSON);
    }

    private static MultipartBody multipart(String content) {
        return MultipartBody.builder()
                .addPart("file", "releve.csv", MediaType.TEXT_PLAIN_TYPE, content.getBytes(Charset.forName("windows-1252")))
                .addPart("holderName", "Jean Testeur")
                .build();
    }

    private Map<String, Object> importBody(Home home, List<Map<String, Object>> lines, Map<String, UUID> chosen) {
        var out = lines.stream().map(line -> {
            var row = new HashMap<String, Object>();
            row.put("fingerprint", line.get("fingerprint"));
            row.put("date", line.get("date"));
            row.put("amountCents", line.get("amountCents"));
            row.put("label", line.get("label"));
            row.put("merchantKey", line.get("merchantKey"));
            row.put("decision", line.get("decision"));
            row.put("categoryId", chosen.getOrDefault(String.valueOf(line.get("label")), uuid(line.get("categoryId"))));
            row.put("matchId", line.get("match") == null ? null : ((Map<?, ?>) line.get("match")).get("id"));
            if (row.get("categoryId") == null && "IMPORT".equals(line.get("decision"))) {
                row.put("newCategoryName", "Autre");
            }
            return row;
        }).toList();
        return Map.of("payerId", home.ownerId, "lines", out);
    }

    private Map<String, Object> importLines(Home home, Object body) {
        return http.retrieve(HttpRequest.POST(route(home, "/statements/import"), body).bearerAuth(home.owner), JSON);
    }

    private void addExpense(Home home, long cents, UUID category, LocalDate day) {
        http.exchange(HttpRequest.POST(route(home, "/expenses"), Map.of("amountCents", cents, "categoryId", category,
                "spentOn", day.toString(), "paidBy", home.ownerId)).bearerAuth(home.owner));
    }

    private Map<String, Object> month(Home home) {
        return get(home, "/budget/" + TODAY.toString().substring(0, 7), JSON);
    }

    private <T> T get(Home home, String path, Argument<T> type) {
        return http.retrieve(HttpRequest.GET(route(home, path)).bearerAuth(home.owner), type);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> lines(Map<String, Object> preview) {
        return (List<Map<String, Object>>) preview.get("lines");
    }

    private static Map<String, Object> decision(List<Map<String, Object>> lines, String label) {
        return lines.stream().filter(l -> label.equals(l.get("label"))).findFirst().orElseThrow();
    }

    private static UUID idOf(List<Map<String, Object>> categories, String name) {
        return UUID.fromString(String.valueOf(categories.stream()
                .filter(c -> name.equalsIgnoreCase(String.valueOf(c.get("name"))))
                .findFirst().orElseThrow().get("id")));
    }

    private static UUID uuid(Object value) {
        return value == null ? null : UUID.fromString(String.valueOf(value));
    }

    private static String route(Home home, String path) {
        return "/api/households/" + home.household + path;
    }
}
