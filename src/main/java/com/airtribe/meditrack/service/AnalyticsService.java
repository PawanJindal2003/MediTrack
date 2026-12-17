package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.enums.AppointmentStatus;
import com.airtribe.meditrack.enums.Specialization;
import com.airtribe.meditrack.repository.AppointmentRepository;
import com.airtribe.meditrack.repository.DoctorRepository;
import com.airtribe.meditrack.repository.impls.AppointmentRepositoryImpl;

import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AnalyticsService {

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    public AnalyticsService(DoctorRepository doctorRepository, AppointmentRepository appointmentRepository) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public double getAverageConsultationFee() {
        return doctorRepository.getDoctors().stream()
                .map(Doctor::getConsultationFee)
                .filter(fee -> fee != null && fee > 0)
                .mapToLong(Long::longValue)
                .average()
                .orElse(0.0);
    }

    public List<String> getAppointmentsPerDoctorReport() {
        Map<Long, Long> countsByDoctor = allAppointments().stream()
                .filter(a -> a.getAppointmentStatus() != AppointmentStatus.Cancelled)
                .collect(Collectors.groupingBy(Appointment::getDoctorId, Collectors.counting()));

        return doctorRepository.getDoctors().stream()
                .sorted(Comparator.comparing(Doctor::getId))
                .map(doctor -> {
                    long count = countsByDoctor.getOrDefault(doctor.getId(), 0L);
                    return "Doctor[id=" + doctor.getId() + ", name="
                            + doctor.getLastName() + ", appointments=" + count + "]";
                })
                .toList();
    }

    public List<Doctor> findDoctorsBySpecialization(Specialization specialization) {
        return doctorRepository.getDoctors().stream()
                .filter(d -> d.getSpeciality() == specialization)
                .sorted(Comparator.comparing(Doctor::getLastName))
                .toList();
    }

    public String feeStatisticsSummary() {
        DoubleSummaryStatistics stats = doctorRepository.getDoctors().stream()
                .map(Doctor::getConsultationFee)
                .filter(fee -> fee != null)
                .mapToDouble(Long::doubleValue)
                .summaryStatistics();
        return String.format(
                "Consultation fees — count: %d, avg: %.2f, min: %.0f, max: %.0f",
                stats.getCount(), stats.getAverage(), stats.getMin(), stats.getMax());
    }

    private List<Appointment> allAppointments() {
        if (appointmentRepository instanceof AppointmentRepositoryImpl impl) {
            return impl.findAll();
        }
        return List.of();
    }
}