package io.github.doriangrelu.lifemanager.budget.infrastructure.out.statement;

import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLabels;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.BankLine;
import io.github.doriangrelu.lifemanager.budget.domain.valueobject.OperationKind;
import io.github.doriangrelu.lifemanager.kernel.domain.exception.InvalidValueException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Lecteur OFX 1.x (SGML) et 2.x (XML) : un bloc STMTTRN par opération ; l'identifiant FITID de la banque
 * donne l'empreinte. Le type d'opération est lu au début de MEMO (TRNTYPE vaut souvent OTHER).
 */
final class OfxStatementParser {

    private static final Pattern TRANSACTION = Pattern.compile("<STMTTRN>(.*?)</STMTTRN>", Pattern.DOTALL);
    private static final DateTimeFormatter DAY = DateTimeFormatter.BASIC_ISO_DATE;
    private static final int DATE_LENGTH = 8;

    private OfxStatementParser() {
    }

    static boolean accepts(String text) {
        return text.contains("<OFX>") && text.contains("<STMTTRN>");
    }

    static List<BankLine> parse(String text) {
        var account = StatementText.hash(tag(text, "ACCTID")).substring(0, 12);
        var lines = new ArrayList<BankLine>();
        var matcher = TRANSACTION.matcher(text);
        while (matcher.find()) {
            lines.add(line(account, matcher.group(1)));
        }
        return lines;
    }

    private static BankLine line(String account, String block) {
        var fitId = tag(block, "FITID");
        if (fitId.isEmpty()) {
            throw new InvalidValueException("Opération OFX sans identifiant (FITID)");
        }
        var memo = tag(block, "MEMO");
        var name = tag(block, "NAME");
        var kind = OperationKind.fromLabel(memo);
        var label = BankLabels.merchant(kind, name.isEmpty() ? memo : name);
        return new BankLine("ofx:" + account + ":" + fitId, date(tag(block, "DTPOSTED")),
                StatementText.cents(tag(block, "TRNAMT")), kind, label, BankLabels.key(label),
                OperationKind.plain(memo + " " + name));
    }

    /** Valeur d'une balise : jusqu'à la fin de ligne ou la balise suivante (SGML sans balise fermante). */
    private static String tag(String text, String name) {
        var matcher = Pattern.compile("<" + name + ">([^<\\r\\n]*)").matcher(text);
        return matcher.find() ? matcher.group(1).strip() : "";
    }

    private static LocalDate date(String value) {
        try {
            return LocalDate.parse(value.substring(0, Math.min(DATE_LENGTH, value.length())), DAY);
        } catch (DateTimeParseException | StringIndexOutOfBoundsException invalid) {
            throw new InvalidValueException("Date illisible dans le relevé OFX : " + value);
        }
    }
}
