package io.github.doriangrelu.lifemanager.budget.domain.valueobject;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Reconnaît une dépense qui revient chaque mois (abonnement, loyer…) : au moins 3 mois consécutifs, et des montants
 * proches (15 % d'écart au plus avec le montant du milieu).
 */
public final class MonthlyPattern {

    private static final int MIN_MONTHS = 3;
    private static final int MAX_GAP_PERCENT = 15;
    private static final int HUNDRED = 100;

    private MonthlyPattern() {
    }

    /** @param amountsByDay une entrée par dépense : jour → montant en centimes */
    public static boolean isMonthly(Collection<Map.Entry<LocalDate, Long>> amountsByDay) {
        if (amountsByDay.size() < MIN_MONTHS) {
            return false;
        }
        var amounts = amountsByDay.stream().map(Map.Entry::getValue).sorted().toList();
        long middle = amounts.get(amounts.size() / 2);
        boolean close = amounts.stream()
                .allMatch(amount -> Math.abs(amount - middle) * HUNDRED <= middle * MAX_GAP_PERCENT);
        return close && longestRun(amountsByDay.stream().map(e -> YearMonth.from(e.getKey())).distinct().sorted()
                .toList()) >= MIN_MONTHS;
    }

    private static int longestRun(List<YearMonth> months) {
        int best = 1;
        int run = 1;
        for (int i = 1; i < months.size(); i++) {
            run = months.get(i - 1).plusMonths(1).equals(months.get(i)) ? run + 1 : 1;
            best = Math.max(best, run);
        }
        return best;
    }
}
