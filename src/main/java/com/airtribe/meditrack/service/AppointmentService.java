package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Slot;
import com.airtribe.meditrack.enums.AppointmentStatus;
import com.airtribe.meditrack.observer.AppointmentEventPublisher;
import com.airtribe.meditrack.repository.AppointmentRepository;
import com.airtribe.meditrack.repository.DoctorRepository;
import com.airtribe.meditrack.repository.PatientRepository;
import com.airtribe.meditrack.exception.AppointmentNotFoundException;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.util.ClinicHours;
import com.airtribe.meditrack.util.DateUtil;
import com.airtribe.meditrack.util.IdGenerator;
import com.airtribe.meditrack.util.Validator;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class AppointmentService {

    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentEventPublisher eventPublisher;

    public AppointmentService(
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository) {
        this(doctorRepository, patientRepository, appointmentRepository, AppointmentEventPublisher.getInstance());
    }

    public AppointmentService(
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            AppointmentRepository appointmentRepository,
            AppointmentEventPublisher eventPublisher) {
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.eventPublisher = eventPublisher;
    }

    public String bookAppointment(String startTimeText, Double duration, Long doctorId, Long patientId) {
        if (patientRepository.getPatient(patientId) == null) {
            return "Patient not found";
        }
        if (doctorRepository.getDoctor(doctorId) == null) {
            return "Doctor not found";
        }
        LocalDateTime startTime;
        try {
            startTime = DateUtil.parseAppointmentSlot(startTimeText);
        } catch (InvalidDataException e) {
            return e.getMessage();
        }
        try {
            Validator.requirePositiveDuration(duration);
        } catch (InvalidDataException e) {
            return e.getMessage();
        }

        String hoursError = ClinicHours.validateSlot(startTime, duration);
        if (hoursError != null) {
            return hoursError;
        }

        if (!isDoctorAvailable(doctorId, startTime, duration, null)) {
            return "Doctor not available";
        }

        Slot slot = new Slot(startTime, duration);
        Appointment appointment = new Appointment(doctorId, patientId, AppointmentStatus.Pending, slot);
        appointment.setId(IdGenerator.nextAppointmentId());
        appointmentRepository.save(appointment);
        eventPublisher.notifyBooked(appointment);

        return "Slot booked successfully. Appointment id: " + appointment.getId();
    }

    public List<Appointment> getPatientAppointments(Long patientId) {
        Validator.requireFound(patientRepository.getPatient(patientId), "Patient", patientId);
        return new ArrayList<>(appointmentRepository.findByPatientId(patientId));
    }

    public List<Appointment> getDoctorAppointments(Long doctorId) {
        Validator.requireFound(doctorRepository.getDoctor(doctorId), "Doctor", doctorId);
        return new ArrayList<>(appointmentRepository.findByDoctorId(doctorId));
    }

    public Appointment getAppointmentById(Long appointmentId) {
        return requireAppointment(appointmentId);
    }

    public String confirmAppointment(Long appointmentId) {
        Appointment appointment = requireAppointment(appointmentId);
        if (appointment.getAppointmentStatus() != AppointmentStatus.Pending) {
            return "Only a Pending appointment can be confirmed. Current status: "
                    + appointment.getAppointmentStatus();
        }
        appointment.setAppointmentStatus(AppointmentStatus.Confirmed);
        appointmentRepository.save(appointment);
        eventPublisher.notifyConfirmed(appointment);
        return "Appointment confirmed successfully. Appointment id: " + appointment.getId();
    }

    public String cancelAppointment(Long appointmentId, String cancellationReason) {
        Appointment appointment = requireAppointment(appointmentId);
        if (!appointment.getAppointmentStatus().isActive()) {
            return "Only a Pending or Confirmed appointment can be cancelled. Current status: "
                    + appointment.getAppointmentStatus();
        }
        appointment.setAppointmentStatus(AppointmentStatus.Cancelled);
        appointment.setCancellationReason(blankToNull(cancellationReason));
        appointmentRepository.save(appointment);
        return "Appointment cancelled successfully. Appointment id: " + appointment.getId();
    }

    public String completeAppointment(Long appointmentId) {
        Appointment appointment = requireAppointment(appointmentId);
        if (appointment.getAppointmentStatus() != AppointmentStatus.Confirmed) {
            return "Only a Confirmed appointment can be completed. Current status: "
                    + appointment.getAppointmentStatus();
        }
        appointment.setAppointmentStatus(AppointmentStatus.Completed);
        appointmentRepository.save(appointment);
        return "Appointment completed successfully. Appointment id: " + appointment.getId();
    }

    public String markNoShow(Long appointmentId) {
        Appointment appointment = requireAppointment(appointmentId);
        if (appointment.getAppointmentStatus() != AppointmentStatus.Confirmed) {
            return "Only a Confirmed appointment can be marked as no-show. Current status: "
                    + appointment.getAppointmentStatus();
        }
        appointment.setAppointmentStatus(AppointmentStatus.NoShow);
        appointmentRepository.save(appointment);
        return "Appointment marked as no-show successfully. Appointment id: " + appointment.getId();
    }

    public boolean hasActiveAppointmentsForDoctor(Long doctorId) {
        return appointmentRepository.findByDoctorId(doctorId).stream()
                .anyMatch(a -> a.getAppointmentStatus().isActive());
    }

    public boolean hasActiveAppointmentsForPatient(Long patientId) {
        return appointmentRepository.findByPatientId(patientId).stream()
                .anyMatch(a -> a.getAppointmentStatus().isActive());
    }

    private Appointment requireAppointment(Long appointmentId) {
        Appointment appointment = appointmentRepository.getById(appointmentId);
        if (appointment == null) {
            throw new AppointmentNotFoundException(appointmentId);
        }
        return appointment;
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private boolean isDoctorAvailable(Long doctorId, LocalDateTime startTime, Double duration, Long excludeAppointmentId) {
        List<Appointment> doctorBookedAppointmentList = new ArrayList<>(appointmentRepository.findByDoctorId(doctorId));

        long seconds = Math.round(duration * 3600);
        LocalDateTime endTime = startTime.plus(Duration.ofSeconds(seconds));

        doctorBookedAppointmentList.sort(Comparator.comparing(a -> a.getSlot().getSlotStartTime()));

        for (Appointment appointment : doctorBookedAppointmentList) {
            if (Objects.equals(appointment.getId(), excludeAppointmentId)) {
                continue;
            }
            if (!appointment.getAppointmentStatus().isActive()) {
                continue;
            }
            if (isClashing(appointment.getSlot(), startTime, endTime)) {
                return false;
            }
        }

        return true;
    }

    private boolean isClashing(Slot slot, LocalDateTime requestedStartTime, LocalDateTime requestedEndTime) {
        LocalDateTime existingStart = slot.getSlotStartTime();
        LocalDateTime existingEnd =
                existingStart.plus(Duration.ofSeconds(Math.round(slot.getSlotDuration() * 3600)));

        return requestedStartTime.isBefore(existingEnd) && requestedEndTime.isAfter(existingStart);
    }
}