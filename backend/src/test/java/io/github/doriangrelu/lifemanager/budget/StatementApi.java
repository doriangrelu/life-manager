package io.github.doriangrelu.lifemanager.budget;

import io.github.doriangrelu.lifemanager.household.HouseholdApi;
import io.github.doriangrelu.lifemanager.support.FakeKeycloak;
import io.micronaut.core.type.Argument;
import io.micronaut.http.HttpRequest;
import io.micronaut.http.MediaType;
import io.micronaut.http.client.BlockingHttpClient;
import io.micronaut.http.client.multipart.MultipartBody;

import java.nio.charset.Charset;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Outils des tests d'import de relevés et de classement : foyers jetables, relevés CSV fictifs, appels. */
final class StatementApi {

    static final Argument<Map<String, Object>> JSON = Argument.mapOf(String.class, Object.class);
    static final Argument<List<Map<String, Object>>> JSON_LIST = Argument.listOf(JSON);
    private static final DateTimeFormatter FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final BlockingHttpClient http;
    private final HouseholdApi households;
    private final FakeKeycloak keycloak;

    StatementApi(BlockingHttpClient http, FakeKeycloak keycloak) {
        this.http = http;
        this.households = new HouseholdApi(http);
        this.keycloak = keycloak;
    }

    record Home(String owner, UUID ownerId, UUID household) {
    }

    Home newHome() {
        var token = "token-" + UUID.randomUUID();
        keycloak.activeToken(token, UUID.randomUUID() + "@example.org", "Jean Testeur");
        var ownerId = UUID.fromString(String.valueOf(http.retrieve(HttpRequest.GET("/api/whoami").bearerAuth(token),
                Map.class).get("userId")));
        return new Home(token, ownerId, households.create(token, "Maison").id());
    }

    Map<String, Object> preview(Home home, String content) {
        return http.retrieve(HttpRequest.POST(route(home, "/statements/preview"), multipart(content))
                .contentType(MediaType.MULTIPART_FORM_DATA).bearerAuth(home.owner()), JSON);
    }

    static MultipartBody multipart(String content) {
        return MultipartBody.builder()
                .addPart("file", "releve.csv", MediaType.TEXT_PLAIN_TYPE, content.getBytes(Charset.forName("windows-1252")))
                .addPart("holderName", "Jean Testeur")
                .build();
    }

    /** Valide le relevé : la catégorie proposée, sauf celles choisies par libellé ; rien de proposé → « Autre ». */
    static Map<String, Object> importBody(Home home, List<Map<String, Object>> lines, Map<String, UUID> chosen) {
        var out = lines.stream().map(line -> {
            var row = new HashMap<String, Object>();
            for (var field : List.of("fingerprint", "date", "amountCents", "label", "merchantKey", "decision",
                    "confidence")) {
                row.put(field, line.get(field));
            }
            row.put("proposedCategoryId", line.get("categoryId"));
            row.put("categoryId", chosen.getOrDefault(String.valueOf(line.get("label")), uuid(line.get("categoryId"))));
            row.put("matchId", line.get("match") == null ? null : ((Map<?, ?>) line.get("match")).get("id"));
            if (row.get("categoryId") == null && "IMPORT".equals(line.get("decision"))) {
                row.put("newCategoryName", "Autre");
            }
            return row;
        }).toList();
        return Map.of("payerId", home.ownerId(), "lines", out);
    }

    Map<String, Object> importLines(Home home, Object body) {
        return http.retrieve(HttpRequest.POST(route(home, "/statements/import"), body).bearerAuth(home.owner()), JSON);
    }

    /** Prévisualise puis importe tout ce qui est proposé. */
    void importAll(Home home, String content) {
        importLines(home, importBody(home, lines(preview(home, content)), Map.of()));
    }

    void addExpense(Home home, long cents, UUID category, LocalDate day, String label) {
        var body = new HashMap<String, Object>(Map.of("amountCents", cents, "categoryId", category,
                "spentOn", day.toString(), "paidBy", home.ownerId()));
        if (label != null) {
            body.put("label", label);
        }
        http.exchange(HttpRequest.POST(route(home, "/expenses"), body).bearerAuth(home.owner()));
    }

    <T> T get(Home home, String path, Argument<T> type) {
        return http.retrieve(HttpRequest.GET(route(home, path)).bearerAuth(home.owner()), type);
    }

    // ---------- relevés fictifs ----------

    static String csvWith(String merchant, String amount, LocalDate day) {
        return header() + row(day, "Paiement par carte", "X9999 " + merchant + " 01/12", amount, "");
    }

    static String header() {
        return "\nJEAN TESTEUR\nCompte de Dépôt carte n° 99999999999;\n\n"
                + "Date d'opération;Libellé;Débit euros;Crédit euros;\n";
    }

    static String row(LocalDate day, String kind, String detail, String debit, String credit) {
        return FR.format(day) + ";\"" + kind + "\n" + detail + "\n\n\";" + debit + ";" + credit + ";\n";
    }

    // ---------- lecture des réponses ----------

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> lines(Map<String, Object> body) {
        return list(body, "lines");
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> list(Map<String, Object> body, String field) {
        return (List<Map<String, Object>>) body.get(field);
    }

    static Map<String, Object> find(List<Map<String, Object>> rows, String value, String field) {
        return rows.stream().filter(l -> value.equals(l.get(field))).findFirst().orElseThrow();
    }

    static UUID idOf(List<Map<String, Object>> categories, String name) {
        return UUID.fromString(String.valueOf(find(categories.stream()
                .map(c -> Map.<String, Object>of("id", c.get("id"), "name", String.valueOf(c.get("name")).toLowerCase()))
                .toList(), name.toLowerCase(), "name").get("id")));
    }

    static UUID uuid(Object value) {
        return value == null ? null : UUID.fromString(String.valueOf(value));
    }

    static String route(Home home, String path) {
        return "/api/households/" + home.household() + path;
    }
}
