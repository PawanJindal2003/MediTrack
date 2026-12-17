package com.airtribe.meditrack.test;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Department;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.enums.AppointmentStatus;
import com.airtribe.meditrack.enums.BillStatus;
import com.airtribe.meditrack.enums.Specialization;
import com.airtribe.meditrack.repository.impls.AppointmentRepositoryImpl;
import com.airtribe.meditrack.repository.impls.BillRepositoryImpl;
import com.airtribe.meditrack.repository.impls.DepartmentRepositoryImpl;
import com.airtribe.meditrack.repository.impls.DoctorRepositoryImpl;
import com.airtribe.meditrack.repository.impls.PatientRepositoryImpl;
import com.airtribe.meditrack.service.AnalyticsService;
import com.airtribe.meditrack.service.AppointmentService;
import com.airtribe.meditrack.service.BillingService;
import com.airtribe.meditrack.service.DepartmentService;
import com.airtribe.meditrack.service.DoctorService;
import com.airtribe.meditrack.service.PatientService;
import com.airtribe.meditrack.util.IdGenerator;

import java.util.List;
import java.util.function.Supplier;

/**
 * Manual test runner for MediTrack (no JUnit, as required by the problem statement).
 *
 * <p>Run it in a fresh JVM:
 * <pre>
 * javac -d out $(find src/main/java -name '*.java')
 * java -cp out com.airtribe.meditrack.test.TestRunner
 * </pre>
 *
 * <p>The repositories are eager singletons, so this runner expects a fresh JVM
 * (empty stores). It prints one {@code PASS}/{@code FAIL} line per check and a
 * summary at the end; the process exits with status 1 if any check fails.
 *
 */
public final class TestRunner {

    private static int passed;
    private static int failed;

    /** Ids created by the patient/doctor sections, reused by the appointment section. */
    private static Long fixturePatientId;
    private static Long fixtureDoctorId;

    private TestRunner() {
    }

    public static void main(String[] args) {
        System.out.println("============================================");
        System.out.println(" MediTrack — manual TestRunner");
        System.out.println("============================================");

        // Fresh wiring, mirroring Main.main(...) without seed data or menus.
        PatientRepositoryImpl patientRepository = PatientRepositoryImpl.getInstance();
        DoctorRepositoryImpl doctorRepository = DoctorRepositoryImpl.getInstance();
        DepartmentRepositoryImpl departmentRepository = DepartmentRepositoryImpl.getInstance();
        AppointmentRepositoryImpl appointmentRepository = AppointmentRepositoryImpl.getInstance();

        DepartmentService departmentService = new DepartmentService(departmentRepository, doctorRepository);
        AppointmentService appointmentService =
                new AppointmentService(doctorRepository, patientRepository, appointmentRepository);
        PatientService patientService = new PatientService(patientRepository, appointmentService);
        DoctorService doctorService = new DoctorService(doctorRepository, appointmentService, departmentService);

        runDepartmentTests(departmentService);
        runPatientTests(patientService);
        runDoctorTests(departmentService, doctorService);
        BillRepositoryImpl billRepository = BillRepositoryImpl.getInstance();
        BillingService billingService = new BillingService(billRepository, appointmentService, doctorRepository);
        AnalyticsService analyticsService = new AnalyticsService(doctorRepository, appointmentRepository);

        runAppointmentTests(appointmentService, appointmentRepository, patientService, doctorService);
        runBillingTests(billingService, appointmentService, doctorService, fixtureDoctorId, fixturePatientId);
        runAnalyticsTests(analyticsService);
        runDeletionGuardTests(departmentService, doctorService, patientService);
        runSearchAndOopTests(patientService, doctorService, appointmentService);
        runIdGeneratorTests();

        System.out.println();
        System.out.println("============================================");
        System.out.printf(" Tests run: %d | Passed: %d | Failed: %d%n", passed + failed, passed, failed);
        System.out.println(failed == 0 ? " RESULT: ALL TESTS PASSED" : " RESULT: FAILURES PRESENT");
        System.out.println("============================================");
        System.exit(failed == 0 ? 0 : 1);
    }

    // ------------------------------------------------------------------
    // Department tests
    // ------------------------------------------------------------------

    private static void runDepartmentTests(DepartmentService departmentService) {
        section("DepartmentService");

        Long cardiologyId = departmentService.createDepartment("Cardiology", "Heart care");
        check("createDepartment returns an id", cardiologyId != null);

        Department found = departmentService.getDepartment(cardiologyId);
        check("getDepartment returns the created department",
                found != null && "Cardiology".equals(found.getName()));

        check("getDepartment(unknown) returns null", departmentService.getDepartment(999_999L) == null);

        check("getDepartments lists the department",
                departmentService.getDepartments().stream().anyMatch(d -> cardiologyId.equals(d.getId())));

        checkThrows("createDepartment(blank name) is rejected",
                () -> departmentService.createDepartment("  ", "no name"));

        departmentService.updateDepartment(cardiologyId, "Cardiology Care", "Updated description");
        Department updated = departmentService.getDepartment(cardiologyId);
        check("updateDepartment changes name/description",
                updated != null && "Cardiology Care".equals(updated.getName()));

        checkThrows("updateDepartment(unknown id) is rejected",
                () -> departmentService.updateDepartment(999_999L, "X", "Y"));

        checkThrows("requireDepartment(null) is rejected",
                () -> departmentService.requireDepartment(null));
        checkThrows("requireDepartment(unknown) is rejected",
                () -> departmentService.requireDepartment(999_999L));
    }

    // ------------------------------------------------------------------
    // Patient tests
    // ------------------------------------------------------------------

    private static void runPatientTests(PatientService patientService) {
        section("PatientService");

        Long patientId = patientService.createPatient(
                "Aarav", null, "Patel", "9123456780", 28,
                "Ahmedabad", "Male", "MRN-10001", "O+", "9123456799");
        check("createPatient returns an id", patientId != null);

        Patient found = patientService.getPatient(patientId);
        check("getPatient returns the created patient",
                found != null && "Patel".equals(found.getLastName())
                        && "MRN-10001".equals(found.getMedicalRecordNumber()));
        check("new patient is active by default", found != null && Boolean.TRUE.equals(found.getStatus()));
        check("blank middle name is stored as null", found != null && found.getMiddleName() == null);

        fixturePatientId = patientId;

        check("getPatient(unknown) returns null", patientService.getPatient(999_999L) == null);
        check("getPatients lists the patient",
                patientService.getPatients().stream().anyMatch(p -> patientId.equals(p.getId())));

        patientService.updatePatient(
                patientId, "Aarav", "K", "Patel", "9000000000", 29,
                "Ahmedabad", "Male", "MRN-10001", "A+", "9000000001", false);
        Patient updated = patientService.getPatient(patientId);
        check("updatePatient applies new values",
                updated != null && "K".equals(updated.getMiddleName())
                        && "A+".equals(updated.getBloodGroup())
                        && Boolean.FALSE.equals(updated.getStatus()));

        checkThrows("updatePatient(unknown id) is rejected",
                () -> patientService.updatePatient(
                        999_999L, "X", null, "Y", "1", 1, null, "Male", "M", "O+", "1", true));

        checkThrows("getMyAppointments(unknown patient) is rejected",
                () -> patientService.getMyAppointments(999_999L));
    }

    // ------------------------------------------------------------------
    // Doctor tests
    // ------------------------------------------------------------------

    private static void runDoctorTests(DepartmentService departmentService, DoctorService doctorService) {
        section("DoctorService");

        List<Department> departments = departmentService.getDepartments();
        Long departmentId = departments.isEmpty() ? null : departments.get(0).getId();
        check("a department exists for doctor tests", departmentId != null);
        if (departmentId == null) {
            return;
        }

        Long doctorId = doctorService.createDoctor(
                departmentId, "Rahul", null, "Mehta", "9876543211", 45,
                "Mumbai", "Male", Specialization.Cardiologist, "MH-CARD-2042", 18, 1500L);
        check("createDoctor returns an id", doctorId != null);

        Doctor found = doctorService.getDoctor(doctorId);
        check("getDoctor returns the created doctor",
                found != null && "Mehta".equals(found.getLastName())
                        && Specialization.Cardiologist == found.getSpeciality());
        check("doctor is linked to the given department",
                found != null && departmentId.equals(found.getDepartmentId()));
        check("new doctor has default ACTIVE status",
                found != null && "ACTIVE".equals(found.getStatus()));

        checkThrows("createDoctor with unknown department is rejected",
                () -> doctorService.createDoctor(
                        999_999L, "Bad", null, "Dept", "1", 30, null, "Male",
                        Specialization.Orthopedist, "LIC-X", 1, 100L));

        fixtureDoctorId = doctorId;

        check("getDoctor(unknown) returns null", doctorService.getDoctor(999_999L) == null);

        doctorService.updateDoctor(
                doctorId, "Rahul", null, "Mehta", "9876543211", 46,
                "Mumbai", "Male", departmentId, Specialization.Cardiologist,
                "MH-CARD-2042", 19, 1800L, "ACTIVE");
        Doctor updated = doctorService.getDoctor(doctorId);
        check("updateDoctor applies new values",
                updated != null && updated.getYearsOfExperience() == 19
                        && updated.getConsultationFee() == 1800L);

        checkThrows("updateDoctor(unknown id) is rejected",
                () -> doctorService.updateDoctor(
                        999_999L, "X", null, "Y", "1", 1, null, "Male",
                        departmentId, Specialization.Orthopedist, "LIC", 1, 1L, "ACTIVE"));
    }

    // ------------------------------------------------------------------
    // Appointment tests
    // ------------------------------------------------------------------

    private static void runAppointmentTests(
            AppointmentService appointmentService, AppointmentRepositoryImpl appointmentRepository,
            PatientService patientService, DoctorService doctorService) {
        section("AppointmentService");

        check("doctor available for appointment tests", fixtureDoctorId != null);
        check("patient available for appointment tests", fixturePatientId != null);
        if (fixtureDoctorId == null || fixturePatientId == null) {
            return;
        }

        Long doctorId = fixtureDoctorId;
        Long patientId = fixturePatientId;

        String booked = appointmentService.bookAppointment("2027-01-10 10:00", 1.0, doctorId, patientId);
        check("bookAppointment succeeds for a free slot",
                booked != null && booked.startsWith("Slot booked successfully"));

        List<Appointment> doctorAppointments = appointmentService.getDoctorAppointments(doctorId);
        check("booked appointment is listed for the doctor",
                doctorAppointments.stream().anyMatch(a -> doctorId.equals(a.getDoctorId())));
        Appointment saved = doctorAppointments.isEmpty() ? null : doctorAppointments.get(0);
        check("new appointment starts as Pending",
                saved != null && saved.getAppointmentStatus() == AppointmentStatus.Pending);
        check("appointment is stored in the appointment repository",
                saved != null && appointmentRepository.getById(saved.getId()) == saved);
        check("appointment is listed for the patient",
                saved != null
                        && appointmentService.getPatientAppointments(patientId).stream()
                                .anyMatch(a -> saved.getId().equals(a.getId())));

        checkEquals("overlapping slot for same doctor is rejected",
                "Doctor not available",
                () -> appointmentService.bookAppointment("2027-01-10 10:30", 1.0, doctorId, patientId));
        checkEquals("slot starting inside an existing booking is rejected",
                "Doctor not available",
                () -> appointmentService.bookAppointment("2027-01-10 10:59", 0.5, doctorId, patientId));

        checkEquals("unknown patient is rejected",
                "Patient not found",
                () -> appointmentService.bookAppointment("2027-01-11 10:00", 1.0, doctorId, 999_999L));
        checkEquals("unknown doctor is rejected",
                "Doctor not found",
                () -> appointmentService.bookAppointment("2027-01-11 10:00", 1.0, 999_999L, patientId));
        checkEquals("malformed start time is rejected",
                "Invalid start time. Use format: yyyy-MM-dd HH:mm",
                () -> appointmentService.bookAppointment("10/01/2027 10am", 1.0, doctorId, patientId));
        check("booking before clinic open is rejected",
                appointmentService.bookAppointment("2027-01-10 08:00", 1.0, doctorId, patientId)
                        .contains("clinic hours"));
        check("booking past clinic close is rejected",
                appointmentService.bookAppointment("2027-01-10 16:30", 1.0, doctorId, patientId)
                        .contains("clinic hours"));

        String adjacent = appointmentService.bookAppointment("2027-01-10 11:00", 1.0, doctorId, patientId);
        check("slot starting exactly when the previous one ends is allowed",
                adjacent != null && adjacent.startsWith("Slot booked successfully"));

        checkThrows("getDoctorAppointments(unknown doctor) is rejected",
                () -> appointmentService.getDoctorAppointments(999_999L));
        checkThrows("getPatientAppointments(unknown patient) is rejected",
                () -> appointmentService.getPatientAppointments(999_999L));

        if (saved == null) {
            check("lifecycle tests have a booked appointment", false);
            return;
        }
        Long appointmentId = saved.getId();

        check("getAppointmentById returns the booked appointment",
                appointmentService.getAppointmentById(appointmentId) == saved);
        checkThrows("getAppointmentById(unknown id) is rejected",
                () -> appointmentService.getAppointmentById(999_999L));

        String confirmed = doctorService.confirmMyAppointment(doctorId, appointmentId);
        check("confirmAppointment succeeds", confirmed.startsWith("Appointment confirmed successfully"));
        check("appointment is Confirmed", saved.getAppointmentStatus() == AppointmentStatus.Confirmed);

        check("completeAppointment succeeds from Confirmed",
                appointmentService.completeAppointment(appointmentId)
                        .startsWith("Appointment completed successfully"));
        check("appointment is Completed", saved.getAppointmentStatus() == AppointmentStatus.Completed);

        // ---- Mark no-show ----
        Long noShowId = parseAppointmentId(appointmentService.bookAppointment(
                "2027-01-14 10:00", 1.0, doctorId, patientId));
        check("markNoShow on a Pending appointment is rejected",
                appointmentService.markNoShow(noShowId)
                        .startsWith("Only a Confirmed appointment can be marked as no-show"));
        appointmentService.confirmAppointment(noShowId);
        check("markNoShow succeeds from Confirmed",
                doctorService.markMyAppointmentNoShow(doctorId, noShowId)
                        .startsWith("Appointment marked as no-show successfully"));
        check("appointment is now NoShow",
                appointmentService.getAppointmentById(noShowId).getAppointmentStatus() == AppointmentStatus.NoShow);

        // ---- Cancel with reason frees the slot for rebooking ----
        Long cancelId = parseAppointmentId(appointmentService.bookAppointment(
                "2027-01-15 10:00", 1.0, doctorId, patientId));
        check("cancelAppointment succeeds from Pending",
                patientService.cancelMyAppointment(patientId, cancelId, "Patient travelling")
                        .startsWith("Appointment cancelled successfully"));
        Appointment cancelled = appointmentService.getAppointmentById(cancelId);
        check("cancellation reason is stored",
                cancelled.getAppointmentStatus() == AppointmentStatus.Cancelled
                        && "Patient travelling".equals(cancelled.getCancellationReason()));
        check("cancelled slot can be rebooked",
                appointmentService.bookAppointment("2027-01-15 10:00", 1.0, doctorId, patientId)
                        .startsWith("Slot booked successfully"));
    }

    private static void runBillingTests(
            BillingService billingService,
            AppointmentService appointmentService,
            DoctorService doctorService,
            Long doctorId,
            Long patientId) {
        section("BillingService");
        if (doctorId == null || patientId == null) {
            check("billing tests have fixtures", false);
            return;
        }

        Long pendingId = parseAppointmentId(
                appointmentService.bookAppointment("2027-01-16 10:00", 1.0, doctorId, patientId));
        check("bill generation rejected for non-Completed appointment",
                billingService.generateBillForAppointment(pendingId, 0L)
                        .startsWith("Bill can only be generated for Completed"));

        Appointment completed = appointmentService.getDoctorAppointments(doctorId).stream()
                .filter(a -> a.getAppointmentStatus() == AppointmentStatus.Completed)
                .findFirst()
                .orElse(null);
        check("a Completed appointment exists for billing", completed != null);
        if (completed == null) {
            return;
        }

        String generated = billingService.generateBillForAppointment(completed.getId(), 100L);
        check("generateBill succeeds", generated.startsWith("Bill generated"));
        check("duplicate bill is rejected",
                billingService.generateBillForAppointment(completed.getId(), 0L)
                        .startsWith("A bill already exists"));

        var summary = billingService.getBillSummary(
                billingService.getBillByAppointmentId(completed.getId()).getId());
        check("bill total reflects fee tax and discount", summary.getTotalAmount() > 0);
        check("markBillPaid succeeds",
                billingService.markBillPaid(summary.getBillId()).startsWith("Bill marked as Paid"));
        check("bill status is Paid",
                billingService.getBillById(summary.getBillId()).getStatus() == BillStatus.Paid);
    }

    private static void runAnalyticsTests(AnalyticsService analyticsService) {
        section("AnalyticsService");
        check("average consultation fee is positive", analyticsService.getAverageConsultationFee() > 0);
        check("appointments-per-doctor report is non-empty",
                !analyticsService.getAppointmentsPerDoctorReport().isEmpty());
        check("findDoctorsBySpecialization returns cardiologist",
                analyticsService.findDoctorsBySpecialization(Specialization.Cardiologist).stream()
                        .anyMatch(d -> d.getSpeciality() == Specialization.Cardiologist));
    }

    private static Long parseAppointmentId(String bookedMessage) {
        return bookedMessage == null ? null
                : Long.parseLong(bookedMessage.substring(bookedMessage.lastIndexOf(' ') + 1));
    }

    // ------------------------------------------------------------------
    // Deletion guards / removals
    // ------------------------------------------------------------------

    private static void runDeletionGuardTests(
            DepartmentService departmentService, DoctorService doctorService, PatientService patientService) {
        section("Deletion guards & removals");

        Long spareDepartmentId = departmentService.createDepartment("Temporary Dept", "to be removed");
        Long doctorId = doctorService.createDoctor(
                spareDepartmentId, "Temp", null, "Doctor", "9000000010", 40,
                null, "Female", Specialization.Orthopedist, "LIC-TEMP", 5, 500L);

        checkThrows("removeDepartment is blocked while a doctor is assigned",
                () -> departmentService.removeDepartment(spareDepartmentId));

        doctorService.removeDoctor(doctorId);
        check("removeDoctor deletes the doctor", doctorService.getDoctor(doctorId) == null);

        departmentService.removeDepartment(spareDepartmentId);
        check("removeDepartment succeeds once no doctor is assigned",
                departmentService.getDepartment(spareDepartmentId) == null);

        Long patientId = patientService.createPatient(
                "Temp", null, "Patient", "9000000011", 30,
                null, "Female", "MRN-TEMP", "O+", "9000000012");
        patientService.removePatient(patientId);
        check("removePatient deletes the patient", patientService.getPatient(patientId) == null);
    }

    private static void runIdGeneratorTests() {
        section("IdGenerator");
        long first = IdGenerator.nextAppointmentId();
        long second = IdGenerator.nextAppointmentId();
        check("nextAppointmentId returns increasing ids", second > first);
        long bill1 = IdGenerator.nextBillId();
        long bill2 = IdGenerator.nextBillId();
        check("nextBillId returns increasing ids", bill2 > bill1);
    }

    // ------------------------------------------------------------------
    // Tiny assertion helpers (manual runner, no JUnit)
    // ------------------------------------------------------------------

    private static void section(String title) {
        System.out.println();
        System.out.println("--- " + title + " ---");
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS: " + name);
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }

    private static void checkEquals(String name, String expected, Supplier<String> actualSupplier) {
        String actual;
        try {
            actual = actualSupplier.get();
        } catch (RuntimeException e) {
            failed++;
            System.out.println("FAIL: " + name + " (unexpected exception: " + e.getMessage() + ")");
            return;
        }
        if (expected.equals(actual)) {
            passed++;
            System.out.println("PASS: " + name);
        } else {
            failed++;
            System.out.println("FAIL: " + name + " — expected [" + expected + "] but got [" + actual + "]");
        }
    }

    private static void runSearchAndOopTests(
            PatientService patientService,
            DoctorService doctorService,
            AppointmentService appointmentService) {
        section("Search & advanced OOP");

        if (fixturePatientId != null) {
            Patient byId = patientService.searchPatient(fixturePatientId);
            check("searchPatient(Long) returns fixture", byId.getId().equals(fixturePatientId));
            check("searchPatient(String) finds by last name",
                    patientService.searchPatient("Patel").stream()
                            .anyMatch(p -> fixturePatientId.equals(p.getId())));
            check("searchPatient(int) finds by age",
                    patientService.searchPatient(byId.getAge()).stream()
                            .anyMatch(p -> fixturePatientId.equals(p.getId())));
            Patient original = patientService.getPatient(fixturePatientId);
            Patient copy = original.clone();
            copy.setFirstName("Cloned");
            check("Patient clone is independent",
                    !"Cloned".equals(original.getFirstName()) && "Cloned".equals(copy.getFirstName()));
        }

        if (fixtureDoctorId != null) {
            check("searchDoctor(String) finds cardiologist",
                    doctorService.searchDoctor("Mehta").stream()
                            .anyMatch(d -> fixtureDoctorId.equals(d.getId())));
            check("searchDoctor(Specialization) finds fixture",
                    doctorService.searchDoctor(Specialization.Cardiologist).stream()
                            .anyMatch(d -> fixtureDoctorId.equals(d.getId())));
            Doctor doctor = doctorService.getDoctor(fixtureDoctorId);
            check("Doctor.generateBill (Payable) returns draft summary",
                    doctor.generateBill(1L, 0L).getSubTotal() > 0);
        }

        if (fixtureDoctorId == null) {
            return;
        }
        Appointment any = appointmentService.getDoctorAppointments(fixtureDoctorId).stream().findFirst().orElse(null);
        if (any != null) {
            Appointment apptCopy = any.clone();
            apptCopy.getSlot();
            apptCopy.getSlot();
            check("Appointment clone has distinct Slot instance",
                    any.getSlot() != apptCopy.getSlot()
                            && any.getSlot().getSlotStartTime().equals(apptCopy.getSlot().getSlotStartTime()));
        }
    }

    private static void checkThrows(String name, Runnable action) {
        try {
            action.run();
            failed++;
            System.out.println("FAIL: " + name + " (expected domain exception, nothing was thrown)");
        } catch (com.airtribe.meditrack.exception.MediTrackException e) {
            passed++;
            System.out.println("PASS: " + name);
        } catch (IllegalArgumentException e) {
            passed++;
            System.out.println("PASS: " + name);
        } catch (RuntimeException e) {
            failed++;
            System.out.println("FAIL: " + name + " (wrong exception: " + e.getClass().getSimpleName()
                    + ": " + e.getMessage() + ")");
        }
    }
}
