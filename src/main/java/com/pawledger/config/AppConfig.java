package com.pawledger.config;

import com.pawledger.common.text.CsvValues;
import com.pawledger.common.text.LikePatterns;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.common.money.MoneyCalculator;
import com.pawledger.common.paging.PageRequestFactory;
import com.pawledger.common.time.InstantRange;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Shared infrastructure beans.
 */
@Configuration
public class AppConfig {

    /**
     * Creates the configuration.
     */
    public AppConfig() {
    }

    /**
     * Returns the UTC clock used for tokens and timestamps.
     *
     * @return system UTC clock
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * Returns the text normalizer.
     *
     * @return normalizer
     */
    @Bean
    public TextNormalizer textNormalizer() {
        return new TextNormalizer();
    }

    /**
     * Returns the LIKE helper.
     *
     * @return pattern helper
     */
    @Bean
    public LikePatterns likePatterns() {
        return new LikePatterns();
    }

    /**
     * Returns the CSV splitter.
     *
     * @return splitter
     */
    @Bean
    public CsvValues csvValues() {
        return new CsvValues();
    }

    /**
     * Returns the page factory.
     *
     * @return page factory
     */
    @Bean
    public PageRequestFactory pageRequestFactory() {
        return new PageRequestFactory();
    }

    /**
     * Returns the range checker.
     *
     * @return range checker
     */
    @Bean
    public InstantRange instantRange() {
        return new InstantRange();
    }

    /**
     * Returns the money calculator.
     *
     * @return calculator
     */
    @Bean
    public MoneyCalculator moneyCalculator() {
        return new MoneyCalculator();
    }
}
