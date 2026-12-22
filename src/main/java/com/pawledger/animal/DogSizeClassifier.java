package com.pawledger.animal;

import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.config.AppProperties;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Maps a dog weight to the first configured size band that contains it.
 */
@Component
public final class DogSizeClassifier {

    private final List<AppProperties.SizeBand> bands;

    /**
     * Creates the classifier from configuration.
     *
     * @param properties application properties
     */
    @Autowired
    public DogSizeClassifier(AppProperties properties) {
        this(properties.animals().dogSizeBands());
    }

    /**
     * Creates the classifier from explicit bands.
     *
     * @param bands size bands
     */
    public DogSizeClassifier(List<AppProperties.SizeBand> bands) {
        this.bands = bands.stream().sorted(Comparator.comparing(AppProperties.SizeBand::maxKg)).toList();
    }

    /**
     * Returns the size code for a weight.
     *
     * @param weightKg weight in kilograms
     * @return size code
     */
    public String classify(BigDecimal weightKg) {
        for (AppProperties.SizeBand band : bands) {
            if (weightKg.compareTo(band.maxKg()) <= 0) {
                return band.code();
            }
        }
        throw ApiException.badRequest(ErrorCode.WEIGHT_OUT_OF_RANGE);
    }
}
