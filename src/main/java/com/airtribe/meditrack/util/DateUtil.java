package com.airtribe.meditrack.util;

import com.airtribe.meditrack.exception.InvalidDataException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class DateUtil {

    public static final DateTimeFormatter APPOINTMENT_SLOT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private DateUtil() {
    }

    public static LocalDateTime parseAppointmentSlot(String text) {
        if (text == null || text.isBlank()) {
            throw new InvalidDataException("Start time is required. Use format: yyyy-MM-dd HH:mm");
        }
        try {
            return LocalDateTime.parse(text.trim(), APPOINTMENT_SLOT_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new InvalidDataException(
                    "Invalid start time. Use format: yyyy-MM-dd HH:mm",
                    ex);
        }
    }

    public static String formatAppointmentSlot(LocalDateTime dateTime) {
        if (dateTime == null) {
            return "";
        }
        return APPOINTMENT_SLOT_FORMAT.format(dateTime);
    }
}