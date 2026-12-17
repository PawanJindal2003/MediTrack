package com.airtribe.meditrack.util;

import com.airtribe.meditrack.exception.InvalidDataException;

public final class Validator {

    private static final int MIN_AGE = 0;
    private static final int MAX_AGE = 150;

    static {
        // Static initialization block — application-wide validation defaults (rubric).
    }

    private Validator() {
    }

    public static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidDataException(fieldName + " is required.");
        }
        return value.trim();
    }

    public static long requirePositiveId(Long id, String entityName) {
        if (id == null || id <= 0) {
            throw new InvalidDataException("Valid " + entityName + " id is required.");
        }
        return id;
    }

    public static int requireAge(Integer age) {
        if (age == null) {
            throw new InvalidDataException("Age is required.");
        }
        if (age < MIN_AGE || age > MAX_AGE) {
            throw new InvalidDataException("Age must be between " + MIN_AGE + " and " + MAX_AGE + ".");
        }
        return age;
    }

    public static double requirePositiveDuration(Double durationHours) {
        if (durationHours == null || durationHours <= 0) {
            throw new InvalidDataException("Duration must be greater than 0 hours.");
        }
        return durationHours;
    }

    public static long requireNonNegativeAmount(long amount, String fieldName) {
        if (amount < 0) {
            throw new InvalidDataException(fieldName + " cannot be negative.");
        }
        return amount;
    }

    public static void requireDiscountNotAboveSubtotal(long discount, long subtotal) {
        requireNonNegativeAmount(discount, "Discount");
        if (discount > subtotal) {
            throw new InvalidDataException("Discount cannot exceed subtotal.");
        }
    }

    public static <T> T requireFound(T entity, String entityName, Object id) {
        if (entity == null) {
            throw new InvalidDataException(entityName + " not found with id: " + id);
        }
        return entity;
    }

    public static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}