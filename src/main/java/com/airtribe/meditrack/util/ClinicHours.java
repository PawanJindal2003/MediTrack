package com.airtribe.meditrack.util;

import com.airtribe.meditrack.constants.Constants;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

public final class ClinicHours {

    private ClinicHours() {
    }

    public static String validateSlot(LocalDateTime start, double durationHours) {
        if (start == null) {
            return "Start time is required.";
        }
        if (durationHours <= 0) {
            return "Invalid duration. Duration must be greater than 0 hours.";
        }

        LocalDateTime end = start.plus(Duration.ofSeconds(Math.round(durationHours * 3600)));
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            return "Appointment must start and end on the same day within clinic hours ("
                    + workingHoursDescription() + ").";
        }

        LocalTime open = LocalTime.of(Constants.CLINIC_OPEN_HOUR, 0);
        LocalTime close = LocalTime.of(Constants.CLINIC_CLOSE_HOUR, 0);
        if (start.toLocalTime().isBefore(open)) {
            return "Appointment must start at or after " + formatHour(Constants.CLINIC_OPEN_HOUR)
                    + " (clinic hours).";
        }
        if (end.toLocalTime().isAfter(close)) {
            return "Appointment must end by " + formatHour(Constants.CLINIC_CLOSE_HOUR) + " (clinic hours).";
        }
        return null;
    }

    public static String workingHoursDescription() {
        return formatHour(Constants.CLINIC_OPEN_HOUR) + " – " + formatHour(Constants.CLINIC_CLOSE_HOUR)
                + " daily (same for all doctors)";
    }

    private static String formatHour(int hour) {
        return String.format("%02d:00", hour);
    }
}