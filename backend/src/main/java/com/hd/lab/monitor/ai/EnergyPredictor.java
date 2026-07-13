package com.hd.lab.monitor.ai;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Moving-average helper used by deterministic rule analysis. */
public class EnergyPredictor {
    public BigDecimal movingAverage(List<BigDecimal> values) {
        if (values == null || values.isEmpty()) return BigDecimal.ZERO.setScale(4);
        List<BigDecimal> sample = values.subList(Math.max(0, values.size() - 12), values.size());
        return sample.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(sample.size()), 4, RoundingMode.HALF_UP);
    }

    public BigDecimal confidence(List<BigDecimal> values) {
        return BigDecimal.valueOf(values != null && values.size() >= 7 ? 0.85 : 0.60).setScale(4, RoundingMode.HALF_UP);
    }
}
