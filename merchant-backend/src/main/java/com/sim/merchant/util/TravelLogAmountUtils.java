package com.sim.merchant.util;

import com.sim.merchant.domain.TravelLog;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TravelLogAmountUtils {
    private static final Pattern[] POSITIVE_PATTERNS = new Pattern[] {
        Pattern.compile("探索奖励:\\s*\\+(\\d+(?:\\.\\d+)?)"),
        Pattern.compile("奖励\\+(\\d+(?:\\.\\d+)?)💰")
    };
    private static final Pattern[] NEGATIVE_PATTERNS = new Pattern[] {
        Pattern.compile("支付了(\\d+(?:\\.\\d+)?)💰救助费")
    };

    private TravelLogAmountUtils() {}

    public static BigDecimal getDisplayedProfit(TravelLog log) {
        if (log == null) return BigDecimal.ZERO;
        if (log.getDisplayProfit() != null) return log.getDisplayProfit();

        BigDecimal profit = log.getProfit() != null ? log.getProfit() : BigDecimal.ZERO;
        return profit.add(extractSupplementalAmount(log.getEventDesc())).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal extractSupplementalAmount(String eventDesc) {
        if (eventDesc == null || eventDesc.isBlank()) return BigDecimal.ZERO;

        BigDecimal total = BigDecimal.ZERO;
        for (Pattern pattern : POSITIVE_PATTERNS) {
            total = total.add(sumMatches(eventDesc, pattern));
        }
        for (Pattern pattern : NEGATIVE_PATTERNS) {
            total = total.subtract(sumMatches(eventDesc, pattern));
        }
        return total;
    }

    public static void hydrateDisplayedProfit(TravelLog log) {
        if (log == null) return;
        log.setDisplayProfit(getDisplayedProfit(log));
    }

    private static BigDecimal sumMatches(String eventDesc, Pattern pattern) {
        BigDecimal total = BigDecimal.ZERO;
        Matcher matcher = pattern.matcher(eventDesc);
        while (matcher.find()) {
            total = total.add(new BigDecimal(matcher.group(1)));
        }
        return total;
    }
}
