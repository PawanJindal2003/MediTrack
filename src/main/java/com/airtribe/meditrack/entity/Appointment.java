package com.airtribe.meditrack.entity;

import com.airtribe.meditrack.enums.AppointmentStatus;

public class Appointment implements Cloneable {

    private Long id;
    private Long doctorId;
    private Long patientId;
    private AppointmentStatus appointmentStatus;
    private Slot slot;
    private String cancellationReason;

    public Appointment(Long doctorId, Long patientId, AppointmentStatus appointmentStatus, Slot slot) {
        this.doctorId = doctorId;
        this.patientId = patientId;
        this.appointmentStatus = appointmentStatus;
        this.slot = slot;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public AppointmentStatus getAppointmentStatus() {
        return appointmentStatus;
    }

    public void setAppointmentStatus(AppointmentStatus appointmentStatus) {
        this.appointmentStatus = appointmentStatus;
    }

    public Slot getSlot() {
        return slot;
    }

    public Long getPatientId() {
        return patientId;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public void setCancellationReason(String cancellationReason) {
        this.cancellationReason = cancellationReason;
    }

    @Override
    public Appointment clone() {
        try {
            Appointment copy = (Appointment) super.clone();
            if (slot != null) {
                copy.slot = new Slot(slot.getSlotStartTime(), slot.getSlotDuration());
            }
            return copy;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError("Appointment is Cloneable", e);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Appointment that)) {
            return false;
        }
        return id != null && id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id == null ? 0 : id.hashCode();
    }
}