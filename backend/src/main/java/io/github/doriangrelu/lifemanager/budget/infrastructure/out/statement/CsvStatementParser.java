package io.github.doriangrelu.lifemanager.budget.infrastructure.out.statement;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLabels;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLine;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.OperationKind;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Lecteur du CSV de la banque : en-têtes (titulaire, solde) puis « Date d'opération;Libellé;Débit euros;Crédit euros; ».
 * Le libellé tient sur plusieurs lignes entre guillemets : la 1re donne le type, la 2e le détail.
 * Sans identifiant bancaire, l'empreinte combine compte, date, montant, libellé et rang parmi les opérations
 * identiques du jour (deux cafés identiques le même jour restent deux opérations).
 */
final class CsvStatementParser {

    private static final Pattern ACCOUNT = Pattern.compile("(\\d{6,})");
    private static final Pattern DATE = Pattern.compile("\\d{2}/\\d{2}/\\d{4}");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int COLUMNS = 4;

    private CsvStatementParser() {
    }

    static boolean accepts(String text) {
        return OperationKind.plain(text).contains("date d'operation;libelle;");
    }

    /**
     * Un export peut contenir plusieurs comptes, chacun avec ses en-têtes : le compte courant suit la dernière
     * ligne « Compte … n° », et seules les lignes commençant par une date sont des opérations.
     */
    static List<BankLine> parse(String text) {
        var records = CsvRecords.split(text, ';');
        headerIndex(records);
        var account = StatementText.hash("").substring(0, 12);
        var ranks = new HashMap<String, Integer>();
        var lines = new ArrayList<BankLine>();
        for (var record : records) {
            var number = account(List.of(record));
            if (!number.isEmpty()) {
                account = StatementText.hash(number).substring(0, 12);
            } else if (record.size() >= COLUMNS && DATE.matcher(record.get(0).strip()).matches()) {
                lines.add(line(account, record, ranks));
            }
        }
        return lines;
    }

    private static BankLine line(String account, List<String> record, Map<String, Integer> ranks) {
        var date = date(record.get(0));
        var amount = StatementText.cents(record.get(3)) - StatementText.cents(record.get(2));
        var rows = record.get(1).strip().split("\\R");
        var kind = OperationKind.fromLabel(rows[0]);
        var detail = rows.length > 1 ? rows[1] : rows[0];
        var label = BankLabels.merchant(kind, detail);
        var full = OperationKind.plain(record.get(1));
        var identity = account + "|" + date + "|" + amount + "|" + full;
        int rank = ranks.merge(identity, 1, Integer::sum);
        return new BankLine("csv:" + StatementText.hash(identity + "|" + rank), date, amount, kind, label,
                BankLabels.key(label), full);
    }

    private static int headerIndex(List<List<String>> records) {
        for (int i = 0; i < records.size(); i++) {
            if (OperationKind.plain(String.join(";", records.get(i))).startsWith("date d'operation;libelle")) {
                return i;
            }
        }
        throw new InvalidValueException("Relevé CSV non reconnu (ligne « Date d'opération;Libellé » absente)");
    }

    /** Numéro de compte d'une ligne d'en-tête (« Compte de Dépôt carte n° … ») ; vide sinon. */
    private static String account(List<List<String>> headers) {
        for (var record : headers) {
            var text = String.join(" ", record);
            var plain = OperationKind.plain(text);
            var matcher = ACCOUNT.matcher(text);
            if (plain.startsWith("compte") && matcher.find()) {
                return matcher.group(1);
            }
        }
        return "";
    }

    private static LocalDate date(String value) {
        try {
            return LocalDate.parse(value.strip(), DAY);
        } catch (DateTimeParseException invalid) {
            throw new InvalidValueException("Date illisible dans le relevé CSV : " + value);
        }
    }
}
