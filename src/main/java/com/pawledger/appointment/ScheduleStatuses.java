package com.pawledger.appointment;

import com.pawledger.common.error.ErrorCode;
import com.pawledger.config.AppProperties;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Parses the appointment statuses included in the clinic schedule.
 */
@Component
public final class ScheduleStatuses implements ApplicationRunner {

    private final List<AppointmentStatus> statuses;

    /**
     * Creates the parser from configuration.
     *
     * @param properties application properties
     */
    public ScheduleStatuses(AppProperties properties) {
        this.statuses = parse(properties.appointments().scheduleStatusCodes());
    }

    /**
     * Validates the configured statuses at startup.
     *
     * @param args startup arguments, unused
     */
    @Override
    public void run(ApplicationArguments args) {
        if (statuses.isEmpty()) {
            throw new IllegalStateException(ErrorCode.CONFIG_INVALID.code());
        }
    }

    /**
     * Returns the parsed statuses.
     *
     * @return statuses
     */
    public List<AppointmentStatus> statuses() {
        return statuses;
    }

    /**
     * Parses status names.
     *
     * @param codes configured names
     * @return statuses
     */
    public static List<AppointmentStatus> parse(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            throw new IllegalStateException(ErrorCode.CONFIG_INVALID.code());
        }
        List<AppointmentStatus> parsed = new ArrayList<>();
        for (String code : codes) {
            try {
                parsed.add(AppointmentStatus.valueOf(code));
            } catch (IllegalArgumentException | NullPointerException ex) {
                throw new IllegalStateException(ErrorCode.CONFIG_INVALID.code());
            }
        }
        return List.copyOf(parsed);
    }
}
