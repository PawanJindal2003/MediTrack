package com.airtribe.meditrack.util;

import java.util.concurrent.atomic.AtomicLong;

public final class IdGenerator {

    private static final AtomicLong APPOINTMENT_IDS = new AtomicLong(1);
    private static final AtomicLong BILL_IDS = new AtomicLong(1);

    private IdGenerator() {
    }

    public static long nextAppointmentId() {
        return APPOINTMENT_IDS.getAndIncrement();
    }

    public static long nextBillId() {
        return BILL_IDS.getAndIncrement();
    }
}