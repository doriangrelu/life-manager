package io.github.doriangrelu.lifemanager.budget.infrastructure.out.statement;

import java.util.ArrayList;
import java.util.List;

/** Découpage CSV minimal : séparateur choisi, champs entre guillemets pouvant contenir séparateurs et retours. */
final class CsvRecords {

    private final char separator;
    private final List<List<String>> records = new ArrayList<>();
    private List<String> record = new ArrayList<>();
    private final StringBuilder field = new StringBuilder();
    private boolean quoted;

    private CsvRecords(char separator) {
        this.separator = separator;
    }

    static List<List<String>> split(String text, char separator) {
        var reader = new CsvRecords(separator);
        for (int i = 0; i < text.length(); i++) {
            i += reader.accept(text.charAt(i), i + 1 < text.length() ? text.charAt(i + 1) : 0);
        }
        reader.endRecord();
        return reader.records;
    }

    /** Lit un caractère ; renvoie 1 s'il faut sauter le suivant (guillemet doublé). */
    private int accept(char c, char next) {
        if (quoted) {
            return inQuotes(c, next);
        }
        if (c == '"') {
            quoted = true;
        } else if (c == separator) {
            endField();
        } else if (c == '\n' || c == '\r') {
            endRecord();
        } else {
            field.append(c);
        }
        return 0;
    }

    private int inQuotes(char c, char next) {
        if (c == '"' && next == '"') {
            field.append('"');
            return 1;
        }
        if (c == '"') {
            quoted = false;
        } else {
            field.append(c);
        }
        return 0;
    }

    private void endField() {
        record.add(field.toString());
        field.setLength(0);
    }

    private void endRecord() {
        if (!record.isEmpty() || !field.isEmpty()) {
            endField();
            records.add(record);
            record = new ArrayList<>();
        }
        field.setLength(0);
    }
}
