package com.airtribe.meditrack.entity;

import java.time.LocalDateTime;

public class Slot {
    private final LocalDateTime slotStartTime;
    private final Double slotDuration;

    public Slot(LocalDateTime slotStartTime, Double slotDuration) {
        this.slotStartTime = slotStartTime;
        this.slotDuration = slotDuration;
    }

    public LocalDateTime getSlotStartTime() {
        return slotStartTime;
    }

    public Double getSlotDuration() {
        return slotDuration;
    }
}