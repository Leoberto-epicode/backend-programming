package com.pawledger.integration.weather;

import com.pawledger.config.AppProperties;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

/**
 * Classifies a forecast using configured thresholds.
 */
@Component
public final class WeatherRiskEvaluator {

    /**
     * Creates the evaluator.
     */
    public WeatherRiskEvaluator() {
    }

    /**
     * Classifies temperature and precipitation.
     *
     * <p>Heat wins over cold, and cold wins over precipitation.
     *
     * @param temperatureCelsius temperature
     * @param precipitationPercent precipitation probability in percent
     * @param thresholds configured thresholds
     * @return risk
     */
    public WeatherRisk evaluate(
            BigDecimal temperatureCelsius,
            BigDecimal precipitationPercent,
            AppProperties.Weather thresholds
    ) {
        if (temperatureCelsius.compareTo(thresholds.heatCelsius()) >= 0) {
            return WeatherRisk.HEAT;
        }
        if (temperatureCelsius.compareTo(thresholds.coldCelsius()) <= 0) {
            return WeatherRisk.COLD;
        }
        if (precipitationPercent.compareTo(thresholds.precipitationPercentThreshold()) >= 0) {
            return WeatherRisk.PRECIPITATION;
        }
        return WeatherRisk.NONE;
    }
}
