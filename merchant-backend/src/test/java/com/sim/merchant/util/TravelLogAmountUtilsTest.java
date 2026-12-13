package com.sim.merchant.util;

import com.sim.merchant.domain.TravelLog;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

class TravelLogAmountUtilsTest {

    @Test
    void addsFirstVisitRewardBackForLegacyLogProfit() throws Exception {
        TravelLog log = new TravelLog();
        log.setProfit(new BigDecimal("228.75"));
        log.setEventDesc("🔍 首次抵达敦煌！\n敦煌，丝路明珠。\n🎁 探索奖励: +52💰\n在路边发现了一个被遗落的宝箱，获得0金币！（过路费 -56💰）");

        assertEquals(0, new BigDecimal("280.75").compareTo(invokeDisplayedProfit(log)));
    }

    @Test
    void keepsProfitUnchangedWhenNoSupplementalAmountExists() throws Exception {
        TravelLog log = new TravelLog();
        log.setProfit(new BigDecimal("-74"));
        log.setEventDesc("关口守兵拦下商队细细盘查，幸好村中护卫挺身而出，被没收了3件大米。（过路费 -24💰） 你选择了【贿赂官兵 (-50)】");

        assertEquals(0, new BigDecimal("-74").compareTo(invokeDisplayedProfit(log)));
    }

    private BigDecimal invokeDisplayedProfit(TravelLog log) throws Exception {
        try {
            Class<?> utilsClass = Class.forName("com.sim.merchant.util.TravelLogAmountUtils");
            Method method = utilsClass.getMethod("getDisplayedProfit", TravelLog.class);
            return (BigDecimal) method.invoke(null, log);
        } catch (ClassNotFoundException e) {
            fail("TravelLogAmountUtils is missing", e);
        } catch (NoSuchMethodException e) {
            fail("TravelLogAmountUtils.getDisplayedProfit(TravelLog) is missing", e);
        } catch (InvocationTargetException e) {
            throw (e.getCause() instanceof Exception ex) ? ex : e;
        }
        throw new IllegalStateException("unreachable");
    }
}
