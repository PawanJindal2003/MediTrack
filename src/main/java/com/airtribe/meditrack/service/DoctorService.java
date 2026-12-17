package com.airtribe.meditrack.service;

import com.airtribe.meditrack.constants.Constants;
import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.enums.Specialization;
import com.airtribe.meditrack.exception.InvalidDataException;
import com.airtribe.meditrack.repository.DoctorRepository;
import com.airtribe.meditrack.util.Validator;

import java.util.Comparator;
import java.util.List;

public class DoctorService {

    private final AppointmentService appointmentService;
    private final DoctorRepository doctorRepository;
    private final DepartmentService departmentService;

    public DoctorService(
            DoctorRepository doctorRepository,
            AppointmentService appointmentService,
            DepartmentService departmentService) {
        this.doctorRepository = doctorRepository;
        this.appointmentService = appointmentService;
        this.departmentService = departmentService;
    }

    public Doctor getDoctor(Long doctorId) {
        return doctorRepository.getDoctor(doctorId);
    }

    public List<Doctor> getDoctors() {
        return doctorRepository.getDoctors();
    }

    public Doctor searchDoctor(Long doctorId) {
        return Validator.requireFound(doctorRepository.getDoctor(doctorId), "Doctor", doctorId);
    }

    public List<Doctor> searchDoctor(String namePart) {
        String keyword = Validator.requireNonBlank(namePart, "Name");
        return doctorRepository.getDoctors().stream()
                .filter(d -> d.matchesSearch(keyword))
                .sorted(Comparator.comparing(Doctor::getLastName))
                .toList();
    }

    public List<Doctor> searchDoctor(Specialization specialization) {
        if (specialization == null) {
            throw new InvalidDataException("Specialization is required.");
        }
        return doctorRepository.getDoctors().stream()
                .filter(d -> d.getSpeciality() == specialization)
                .sorted(Comparator.comparing(Doctor::getLastName))
                .toList();
    }

    public Long createDoctor(
            Long departmentId,
            String firstName,
            String middleName,
            String lastName,
            String contactNumber,
            Integer age,
            String address,
            String gender,
            Specialization speciality,
            String licenseNumber,
            Integer yearsOfExperience,
            Long consultationFee) {
        departmentService.requireDepartment(departmentId);
        Doctor doctor = new Doctor();
        applyDoctorFields(
                doctor,
                firstName,
                middleName,
                lastName,
                contactNumber,
                age,
                address,
                gender,
                speciality,
                licenseNumber,
                yearsOfExperience,
                consultationFee,
                Constants.DEFAULT_DOCTOR_STATUS);
        doctor.setDepartmentId(departmentId);
        return doctorRepository.upsertDoctor(doctor);
    }

    public void updateDoctor(
            Long id,
            String firstName,
            String middleName,
            String lastName,
            String contactNumber,
            Integer age,
            String address,
            String gender,
            Long departmentId,
            Specialization speciality,
            String licenseNumber,
            Integer yearsOfExperience,
            Long consultationFee,
            String status) {
        Doctor doctor = Validator.requireFound(doctorRepository.getDoctor(id), "Doctor", id);
        departmentService.requireDepartment(departmentId);
        applyDoctorFields(
                doctor,
                firstName,
                middleName,
                lastName,
                contactNumber,
                age,
                address,
                gender,
                speciality,
                licenseNumber,
                yearsOfExperience,
                consultationFee,
                status);
        doctor.setDepartmentId(departmentId);
        doctorRepository.upsertDoctor(doctor);
    }

    public void removeDoctor(Long doctorId) {
        Validator.requireFound(doctorRepository.getDoctor(doctorId), "Doctor", doctorId);
        if (appointmentService.hasActiveAppointmentsForDoctor(doctorId)) {
            throw new InvalidDataException(
                    "Cannot remove doctor: one or more appointments are still assigned to him/her.");
        }
        doctorRepository.removeDoctor(doctorId);
    }

    public List<Appointment> getMyAppointments(Long doctorId) {
        Validator.requireFound(doctorRepository.getDoctor(doctorId), "Doctor", doctorId);
        return appointmentService.getDoctorAppointments(doctorId);
    }

    public Appointment getMyAppointmentById(Long doctorId, Long appointmentId) {
        Appointment appointment = appointmentService.getAppointmentById(appointmentId);
        if (!doctorId.equals(appointment.getDoctorId())) {
            throw new InvalidDataException(
                    "Appointment not found for doctor id: " + doctorId + " and appointment id: " + appointmentId);
        }
        return appointment;
    }

    public String confirmMyAppointment(Long doctorId, Long appointmentId) {
        getMyAppointmentById(doctorId, appointmentId);
        return appointmentService.confirmAppointment(appointmentId);
    }

    public String completeMyAppointment(Long doctorId, Long appointmentId) {
        getMyAppointmentById(doctorId, appointmentId);
        return appointmentService.completeAppointment(appointmentId);
    }

    public String markMyAppointmentNoShow(Long doctorId, Long appointmentId) {
        getMyAppointmentById(doctorId, appointmentId);
        return appointmentService.markNoShow(appointmentId);
    }

    public String cancelMyAppointment(Long doctorId, Long appointmentId, String cancellationReason) {
        getMyAppointmentById(doctorId, appointmentId);
        return appointmentService.cancelAppointment(appointmentId, cancellationReason);
    }

    private static void applyDoctorFields(
            Doctor doctor,
            String firstName,
            String middleName,
            String lastName,
            String contactNumber,
            Integer age,
            String address,
            String gender,
            Specialization speciality,
            String licenseNumber,
            Integer yearsOfExperience,
            Long consultationFee,
            String status) {
        doctor.setFirstName(Validator.requireNonBlank(firstName, "First name"));
        doctor.setMiddleName(Validator.blankToNull(middleName));
        doctor.setLastName(Validator.requireNonBlank(lastName, "Last name"));
        doctor.setContactNumber(Validator.requireNonBlank(contactNumber, "Contact number"));
        doctor.setAge(Validator.requireAge(age));
        doctor.setAddress(Validator.blankToNull(address));
        doctor.setGender(Validator.requireNonBlank(gender, "Gender"));
        if (speciality == null) {
            throw new InvalidDataException("Specialization is required.");
        }
        doctor.setSpeciality(speciality);
        doctor.setLicenseNumber(Validator.requireNonBlank(licenseNumber, "License number"));
        if (yearsOfExperience == null || yearsOfExperience < 0) {
            throw new InvalidDataException("Years of experience cannot be negative.");
        }
        doctor.setYearsOfExperience(yearsOfExperience);
        if (consultationFee == null || consultationFee < 0) {
            throw new InvalidDataException("Consultation fee cannot be negative.");
        }
        doctor.setConsultationFee(consultationFee);
        doctor.setStatus(status == null || status.isBlank() ? Constants.DEFAULT_DOCTOR_STATUS : status.trim());
    }
}