package com.pawledger.common.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Calculates invoice amounts at a fixed scale.
 */
public final class MoneyCalculator {

    private static final int SCALE = 2;

    /**
     * Creates a calculator.
     */
    public MoneyCalculator() {
    }

    /**
     * Multiplies a unit price by a quantity.
     *
     * @param quantity item count
     * @param unitPrice price of one item
     * @return line total rounded half up to two decimals
     */
    public BigDecimal lineTotal(int quantity, BigDecimal unitPrice) {
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Sums line totals.
     *
     * @param lines line totals
     * @return sum rounded half up to two decimals
     */
    public BigDecimal sum(List<BigDecimal> lines) {
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal line : lines) {
            total = total.add(line);
        }
        return total.setScale(SCALE, RoundingMode.HALF_UP);
    }
}
