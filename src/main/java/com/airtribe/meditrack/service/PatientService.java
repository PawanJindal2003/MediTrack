package com.airtribe.meditrack.service;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.repository.PatientRepository;
import com.airtribe.meditrack.util.Validator;

import java.util.Comparator;
import java.util.List;

public class PatientService {

    private final PatientRepository patientRepository;
    private final AppointmentService appointmentService;

    public PatientService(PatientRepository patientRepository, AppointmentService appointmentService) {
        this.patientRepository = patientRepository;
        this.appointmentService = appointmentService;
    }

    public Patient getPatient(Long patientId) {
        return patientRepository.getPatient(patientId);
    }

    public List<Patient> getPatients() {
        return patientRepository.getPatients();
    }

    /** Overloaded search — by primary key (throws if missing). */
    public Patient searchPatient(Long patientId) {
        return Validator.requireFound(patientRepository.getPatient(patientId), "Patient", patientId);
    }

    /** Overloaded search — substring on name (streams + {@link com.airtribe.meditrack.interfaces.Searchable}). */
    public List<Patient> searchPatient(String namePart) {
        String keyword = Validator.requireNonBlank(namePart, "Name");
        return patientRepository.getPatients().stream()
                .filter(p -> p.matchesSearch(keyword))
                .sorted(Comparator.comparing(Patient::getLastName))
                .toList();
    }

    /** Overloaded search — exact age match. */
    public List<Patient> searchPatient(int age) {
        Validator.requireAge(age);
        return patientRepository.getPatients().stream()
                .filter(p -> p.getAge() != null && p.getAge() == age)
                .sorted(Comparator.comparing(Patient::getLastName))
                .toList();
    }

    public Long createPatient(
            String firstName,
            String middleName,
            String lastName,
            String contactNumber,
            Integer age,
            String address,
            String gender,
            String medicalRecordNumber,
            String bloodGroup,
            String emergencyContactNumber) {
        Patient patient = new Patient();
        applyPatientFields(
                patient,
                firstName,
                middleName,
                lastName,
                contactNumber,
                age,
                address,
                gender,
                medicalRecordNumber,
                bloodGroup,
                emergencyContactNumber,
                true);
        return patientRepository.upsertPatient(patient);
    }

    public void updatePatient(
            Long id,
            String firstName,
            String middleName,
            String lastName,
            String contactNumber,
            Integer age,
            String address,
            String gender,
            String medicalRecordNumber,
            String bloodGroup,
            String emergencyContactNumber,
            Boolean active) {
        Patient patient = Validator.requireFound(patientRepository.getPatient(id), "Patient", id);
        applyPatientFields(
                patient,
                firstName,
                middleName,
                lastName,
                contactNumber,
                age,
                address,
                gender,
                medicalRecordNumber,
                bloodGroup,
                emergencyContactNumber,
                active);
        patientRepository.upsertPatient(patient);
    }

    public void removePatient(Long patientId) {
        Validator.requireFound(patientRepository.getPatient(patientId), "Patient", patientId);
        if (appointmentService.hasActiveAppointmentsForPatient(patientId)) {
            throw new com.airtribe.meditrack.exception.InvalidDataException(
                    "Cannot remove patient: one or more appointments are still pending for him/her.");
        }
        patientRepository.removePatient(patientId);
    }

    public List<Appointment> getMyAppointments(Long patientId) {
        Validator.requireFound(patientRepository.getPatient(patientId), "Patient", patientId);
        return appointmentService.getPatientAppointments(patientId);
    }

    public String bookAppointment(Long patientId, Long doctorId, String startTimeText, double durationHours) {
        return appointmentService.bookAppointment(startTimeText, durationHours, doctorId, patientId);
    }

    public Appointment getMyAppointmentById(Long patientId, Long appointmentId) {
        Appointment appointment = appointmentService.getAppointmentById(appointmentId);
        if (!patientId.equals(appointment.getPatientId())) {
            throw new com.airtribe.meditrack.exception.InvalidDataException(
                    "Appointment not found for patient id: " + patientId + " and appointment id: " + appointmentId);
        }
        return appointment;
    }

    public String cancelMyAppointment(Long patientId, Long appointmentId, String cancellationReason) {
        getMyAppointmentById(patientId, appointmentId);
        return appointmentService.cancelAppointment(appointmentId, cancellationReason);
    }

    private static void applyPatientFields(
            Patient patient,
            String firstName,
            String middleName,
            String lastName,
            String contactNumber,
            Integer age,
            String address,
            String gender,
            String medicalRecordNumber,
            String bloodGroup,
            String emergencyContactNumber,
            Boolean active) {
        patient.setFirstName(Validator.requireNonBlank(firstName, "First name"));
        patient.setMiddleName(Validator.blankToNull(middleName));
        patient.setLastName(Validator.requireNonBlank(lastName, "Last name"));
        patient.setContactNumber(Validator.requireNonBlank(contactNumber, "Contact number"));
        patient.setAge(Validator.requireAge(age));
        patient.setAddress(Validator.blankToNull(address));
        patient.setGender(Validator.requireNonBlank(gender, "Gender"));
        patient.setMedicalRecordNumber(Validator.requireNonBlank(medicalRecordNumber, "Medical record number"));
        patient.setBloodGroup(Validator.requireNonBlank(bloodGroup, "Blood group"));
        patient.setEmergencyContactNumber(Validator.requireNonBlank(emergencyContactNumber, "Emergency contact"));
        patient.setStatus(active);
    }
}