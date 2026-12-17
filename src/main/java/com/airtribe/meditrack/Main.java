package com.airtribe.meditrack;

import com.airtribe.meditrack.entity.Appointment;
import com.airtribe.meditrack.entity.Department;
import com.airtribe.meditrack.config.AppConfiguration;
import com.airtribe.meditrack.dtos.BillSummary;
import com.airtribe.meditrack.entity.Bill;
import com.airtribe.meditrack.entity.Doctor;
import com.airtribe.meditrack.entity.Patient;
import com.airtribe.meditrack.enums.Specialization;
import com.airtribe.meditrack.observer.AppointmentEventPublisher;
import com.airtribe.meditrack.observer.ConsoleReminderObserver;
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
import com.airtribe.meditrack.exception.ExceptionHandlers;
import com.airtribe.meditrack.service.PatientService;

import java.util.List;
import java.util.Scanner;

public class Main {

    private final Scanner scanner;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final DepartmentService departmentService;
    private final AppointmentService appointmentService;
    private final BillingService billingService;
    private final AnalyticsService analyticsService;

    public Main(
            PatientService patientService,
            DoctorService doctorService,
            DepartmentService departmentService,
            AppointmentService appointmentService,
            BillingService billingService,
            AnalyticsService analyticsService) {
        this.scanner = new Scanner(System.in);
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.departmentService = departmentService;
        this.appointmentService = appointmentService;
        this.billingService = billingService;
        this.analyticsService = analyticsService;
    }

    public static void main(String[] args) {
        if (shouldLoadData(args)) {
            System.out.println("Data load requested (--loadData); persistence not wired yet.");
        }

        PatientRepositoryImpl patientRepository = PatientRepositoryImpl.getInstance();
        DoctorRepositoryImpl doctorRepository = DoctorRepositoryImpl.getInstance();
        DepartmentRepositoryImpl departmentRepository = DepartmentRepositoryImpl.getInstance();
        AppointmentRepositoryImpl appointmentRepository = AppointmentRepositoryImpl.getInstance();
        BillRepositoryImpl billRepository = BillRepositoryImpl.getInstance();
        AppointmentEventPublisher.getInstance().register(new ConsoleReminderObserver());

        DepartmentService departmentService = new DepartmentService(departmentRepository, doctorRepository);
        AppointmentService appointmentService =
                new AppointmentService(doctorRepository, patientRepository, appointmentRepository);
        PatientService patientService = new PatientService(patientRepository, appointmentService);
        DoctorService doctorService = new DoctorService(doctorRepository, appointmentService, departmentService);
        BillingService billingService = new BillingService(billRepository, appointmentService, doctorRepository);
        AnalyticsService analyticsService = new AnalyticsService(doctorRepository, appointmentRepository);

        seedSampleData(
                departmentService,
                doctorService,
                patientService,
                appointmentService,
                billingService,
                appointmentRepository);

        Main app = new Main(
                patientService,
                doctorService,
                departmentService,
                appointmentService,
                billingService,
                analyticsService);
        printWelcomeBanner();
        app.printClinicSnapshot();
        app.printQuickTourHints();
        app.runMenu();
    }

    private static void seedSampleData(
            DepartmentService departmentService,
            DoctorService doctorService,
            PatientService patientService,
            AppointmentService appointmentService,
            BillingService billingService,
            AppointmentRepositoryImpl appointmentRepository) {
        seedSampleDepartments(departmentService);
        seedSampleDoctors(doctorService, departmentService);
        seedSamplePatients(patientService);
        seedSampleAppointments(appointmentService, billingService, appointmentRepository, patientService, doctorService);
    }

    private static void seedSampleDepartments(DepartmentService departmentService) {
        if (!departmentService.getDepartments().isEmpty()) {
            return;
        }
        departmentService.createDepartment("General Medicine", "Primary care and general consultations");
        departmentService.createDepartment("Cardiology", "Heart and cardiovascular care");
        departmentService.createDepartment("Pediatrics", "Child and adolescent health");
    }

    private static void seedSampleDoctors(DoctorService doctorService, DepartmentService departmentService) {
        if (!doctorService.getDoctors().isEmpty()) {
            return;
        }
        List<Department> departments = departmentService.getDepartments();
        if (departments.isEmpty()) {
            return;
        }
        Long generalMedicineId = departmentIdByName(departments, "General Medicine");
        Long cardiologyId = departmentIdByName(departments, "Cardiology");
        Long pediatricsId = departmentIdByName(departments, "Pediatrics");

        doctorService.createDoctor(
                generalMedicineId,
                "Ananya",
                "R",
                "Sharma",
                "9876543210",
                38,
                "12 Clinic Road, Bengaluru",
                "Female",
                Specialization.Dermatologist,
                "KA-DERM-1001",
                10,
                800L);
        doctorService.createDoctor(
                cardiologyId,
                "Rahul",
                null,
                "Mehta",
                "9876543211",
                45,
                "45 Heart Care Lane, Mumbai",
                "Male",
                Specialization.Cardiologist,
                "MH-CARD-2042",
                18,
                1500L);
        doctorService.createDoctor(
                pediatricsId,
                "Priya",
                "K",
                "Nair",
                "9876543212",
                34,
                "8 Children's Wing, Chennai",
                "Female",
                Specialization.Neurologist,
                "TN-NEURO-3310",
                8,
                1200L);
    }

    private static void seedSamplePatients(PatientService patientService) {
        if (!patientService.getPatients().isEmpty()) {
            return;
        }
        patientService.createPatient(
                "Aarav",
                null,
                "Patel",
                "9123456780",
                28,
                "22 Lake View Apartments, Ahmedabad",
                "Male",
                "MRN-10001",
                "O+",
                "9123456799");
        patientService.createPatient(
                "Isha",
                "M",
                "Gupta",
                "9123456781",
                35,
                "9 Green Park, Delhi",
                "Female",
                "MRN-10002",
                "A+",
                "9123456788");
        patientService.createPatient(
                "Vikram",
                "S",
                "Reddy",
                "9123456782",
                52,
                "3 Hill Street, Hyderabad",
                "Male",
                "MRN-10003",
                "B+",
                "9123456787");
    }

    /**
     * Demo appointments in several states so billing, doctor workflow, and search work without manual setup.
     */
    private static void seedSampleAppointments(
            AppointmentService appointmentService,
            BillingService billingService,
            AppointmentRepositoryImpl appointmentRepository,
            PatientService patientService,
            DoctorService doctorService) {
        if (!appointmentRepository.findAll().isEmpty()) {
            return;
        }

        Long patientPatel = idByPatientLastName(patientService, "Patel");
        Long patientGupta = idByPatientLastName(patientService, "Gupta");
        Long patientReddy = idByPatientLastName(patientService, "Reddy");
        Long doctorMehta = idByDoctorLastName(doctorService, "Mehta");
        Long doctorSharma = idByDoctorLastName(doctorService, "Sharma");
        Long doctorNair = idByDoctorLastName(doctorService, "Nair");

        if (patientPatel == null || patientGupta == null || patientReddy == null
                || doctorMehta == null || doctorSharma == null || doctorNair == null) {
            return;
        }

        // Pending — try Doctors → 9 Confirm (patient Aarav, cardiologist Rahul)
        appointmentService.bookAppointment("2027-02-12 10:00", 1.0, doctorMehta, patientPatel);

        // Confirmed — try Doctors → 10 Complete
        Long confirmedId = parseAppointmentIdFromMessage(
                appointmentService.bookAppointment("2027-02-12 14:00", 1.0, doctorSharma, patientGupta));
        if (confirmedId != null) {
            appointmentService.confirmAppointment(confirmedId);
        }

        // Another Pending — book/cancel demos (patient Vikram, Dr Priya)
        appointmentService.bookAppointment("2027-02-13 11:00", 1.0, doctorNair, patientReddy);

        // Completed + billed + paid — Billing menu view / list
        Long completedId = parseAppointmentIdFromMessage(
                appointmentService.bookAppointment("2027-02-06 15:00", 1.0, doctorMehta, patientPatel));
        if (completedId != null) {
            appointmentService.confirmAppointment(completedId);
            appointmentService.completeAppointment(completedId);
            String billMsg = billingService.generateBillForAppointment(completedId, 100L);
            if (billMsg.startsWith("Bill generated")) {
                Bill paid = billingService.getBillByAppointmentId(completedId);
                billingService.markBillPaid(paid.getId());
            }
        }
    }

    private static Long idByPatientLastName(PatientService patientService, String lastName) {
        return patientService.getPatients().stream()
                .filter(p -> lastName.equals(p.getLastName()))
                .map(Patient::getId)
                .findFirst()
                .orElse(null);
    }

    private static Long idByDoctorLastName(DoctorService doctorService, String lastName) {
        return doctorService.getDoctors().stream()
                .filter(d -> lastName.equals(d.getLastName()))
                .map(Doctor::getId)
                .findFirst()
                .orElse(null);
    }

    private static Long parseAppointmentIdFromMessage(String message) {
        if (message == null || !message.startsWith("Slot booked successfully")) {
            return null;
        }
        int idx = message.lastIndexOf(' ');
        if (idx < 0 || idx >= message.length() - 1) {
            return null;
        }
        try {
            return Long.parseLong(message.substring(idx + 1).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static void printWelcomeBanner() {
        AppConfiguration config = AppConfiguration.getInstance();
        System.out.println();
        System.out.println("╔════════════════════════════════════════════════════════════╗");
        System.out.println("║  " + padRight(config.getClinicName() + " — demo data loaded", 58) + "║");
        System.out.println("╠════════════════════════════════════════════════════════════╣");
        System.out.println("║  Clinic hours: " + padRight(config.getWorkingHoursLabel(), 44) + "║");
        System.out.println("║  Observers: reminders print when appointments are booked   ║");
        System.out.println("║            or confirmed (Factory · Strategy · Streams).    ║");
        System.out.println("╚════════════════════════════════════════════════════════════╝");
    }

    private static String padRight(String text, int width) {
        if (text == null) {
            text = "";
        }
        if (text.length() >= width) {
            return text.substring(0, width);
        }
        return text + " ".repeat(width - text.length());
    }

    private void printQuickTourHints() {
        System.out.println();
        System.out.println("Quick tour (no typing required for IDs — use snapshot below):");
        System.out.println("  · Search → 7 / 8 : find patients by name \"Patel\" or age");
        System.out.println("  · Search → 9 / 10 : find doctors by name or Cardiologist");
        System.out.println("  · Doctors → 9–10 : confirm then complete a Confirmed visit");
        System.out.println("  · Billing → 5 : see the pre-paid sample bill");
        System.out.println("  · Analytics → 1–3 : streams dashboard");
        System.out.println("  · Main → 7 anytime : refresh this snapshot");
        System.out.println();
    }

    private void printClinicSnapshot() {
        System.out.println("--- Clinic snapshot (use these IDs in menus) ---");
        System.out.println("Departments (" + departmentService.getDepartments().size() + "):");
        for (Department d : departmentService.getDepartments()) {
            printDepartment(d);
        }
        System.out.println();
        System.out.println("Doctors (" + doctorService.getDoctors().size() + "):");
        for (Doctor d : doctorService.getDoctors()) {
            printDoctor(d);
        }
        System.out.println();
        System.out.println("Patients (" + patientService.getPatients().size() + "):");
        for (Patient p : patientService.getPatients()) {
            printPatient(p);
        }
        System.out.println();
        System.out.println("Appointments:");
        printAllAppointments();
        System.out.println();
        List<BillSummary> bills = billingService.listAllBillSummaries();
        System.out.println("Bills (" + bills.size() + "):");
        if (bills.isEmpty()) {
            System.out.println("  (none — generate from a Completed appointment in menu 3)");
        } else {
            for (BillSummary summary : bills) {
                printBillSummary(summary);
            }
        }
        System.out.println("--- end snapshot ---");
        System.out.println();
    }

    private void printAllAppointments() {
        var seen = new java.util.HashSet<Long>();
        for (Doctor doctor : doctorService.getDoctors()) {
            for (Appointment appointment : appointmentService.getDoctorAppointments(doctor.getId())) {
                if (seen.add(appointment.getId())) {
                    printAppointmentWithHint(appointment);
                }
            }
        }
        if (seen.isEmpty()) {
            System.out.println("  (none)");
        }
    }

    private void printAppointmentWithHint(Appointment appointment) {
        printAppointment(appointment);
        String hint = switch (appointment.getAppointmentStatus()) {
            case Pending -> "  → Doctors menu: 9 Confirm";
            case Confirmed -> "  → Doctors menu: 10 Complete, then Billing: 1 Generate bill";
            case Completed -> "  → Billing: 2 View by appointment id";
            case Cancelled -> "  → Slot free to rebook";
            case NoShow -> "  → Terminal status";
        };
        System.out.println(hint);
    }

    private static Long departmentIdByName(List<Department> departments, String name) {
        return departments.stream()
                .filter(department -> name.equals(department.getName()))
                .map(Department::getId)
                .findFirst()
                .orElse(departments.get(0).getId());
    }

    private static boolean shouldLoadData(String[] args) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if ("--loadData".equals(arg)) {
                return true;
            }
        }
        return false;
    }

    private void runMenu() {
        boolean running = true;
        while (running) {
            printMainMenu();
            String choice = readLine("Enter choice: ");
            switch (choice) {
                case "1" -> handlePatientMenu();
                case "2" -> handleDoctorMenu();
                case "3" -> handleBillingMenu();
                case "4" -> handleSearchMenu();
                case "5" -> handleDepartmentMenu();
                case "6" -> handleAnalyticsMenu();
                case "7" -> printClinicSnapshot();
                case "0" -> {
                    System.out.println("Exiting MediTrack. Goodbye.");
                    running = false;
                }
                default -> System.out.println("Invalid choice. Try again.");
            }
        }
        scanner.close();
    }

    private void handlePatientMenu() {
        boolean back = false;
        while (!back) {
            printPatientMenu();
            String choice = readLine("Enter choice: ");
            try {
                switch (choice) {
                    case "1" -> createPatient();
                    case "2" -> updatePatient();
                    case "3" -> viewPatient();
                    case "4" -> listPatients();
                    case "5" -> removePatient();
                    case "6" -> listPatientAppointments();
                    case "7" -> bookAppointmentForPatient();
                    case "8" -> viewAppointmentForPatient();
                    case "9" -> cancelAppointmentForPatient();
                    case "0" -> back = true;
                    default -> System.out.println("Invalid choice.");
                }
            } catch (RuntimeException e) {
                ExceptionHandlers.reportToConsole(e);
            }
        }
    }

    private void handleDoctorMenu() {
        boolean back = false;
        while (!back) {
            printDoctorMenu();
            String choice = readLine("Enter choice: ");
            try {
                switch (choice) {
                    case "1" -> createDoctor();
                    case "2" -> updateDoctor();
                    case "3" -> viewDoctor();
                    case "4" -> listDoctors();
                    case "5" -> removeDoctor();
                    case "6" -> listDoctorAppointments();
                    case "7" -> handleDepartmentMenu();
                    case "8" -> viewAppointmentForDoctor();
                    case "9" -> confirmAppointmentForDoctor();
                    case "10" -> completeAppointmentForDoctor();
                    case "11" -> markAppointmentNoShowForDoctor();
                    case "12" -> cancelAppointmentForDoctor();
                    case "0" -> back = true;
                    default -> System.out.println("Invalid choice.");
                }
            } catch (RuntimeException e) {
                ExceptionHandlers.reportToConsole(e);
            }
        }
    }

    private void handleDepartmentMenu() {
        boolean back = false;
        while (!back) {
            printDepartmentMenu();
            String choice = readLine("Enter choice: ");
            try {
                switch (choice) {
                    case "1" -> createDepartment();
                    case "2" -> updateDepartment();
                    case "3" -> viewDepartment();
                    case "4" -> listDepartments();
                    case "5" -> removeDepartment();
                    case "0" -> back = true;
                    default -> System.out.println("Invalid choice.");
                }
            } catch (RuntimeException e) {
                ExceptionHandlers.reportToConsole(e);
            }
        }
    }

    private void handleSearchMenu() {
        System.out.println();
        System.out.println("--- Search ---");
        System.out.println("1. Find patient by ID");
        System.out.println("2. Find doctor by ID");
        System.out.println("3. List all doctors");
        System.out.println("4. Find department by ID");
        System.out.println("5. List all departments");
        System.out.println("6. Find appointment by ID");
        System.out.println("7. Search patients by name");
        System.out.println("8. Search patients by age");
        System.out.println("9. Search doctors by name");
        System.out.println("10. Search doctors by specialization");
        System.out.println("0. Back");
        String choice = readLine("Enter choice: ");
        try {
            switch (choice) {
                case "1" -> viewPatient();
                case "2" -> viewDoctor();
                case "3" -> listDoctors();
                case "4" -> viewDepartment();
                case "5" -> listDepartments();
                case "6" -> viewAppointmentById();
                case "7" -> searchPatientsByName();
                case "8" -> searchPatientsByAge();
                case "9" -> searchDoctorsByName();
                case "10" -> searchDoctorsBySpecialization();
                default -> { }
            }
        } catch (RuntimeException e) {
            ExceptionHandlers.reportToConsole(e);
        }
    }

    private void searchPatientsByName() {
        String name = readRequired("Name (partial match): ");
        List<Patient> matches = patientService.searchPatient(name);
        if (matches.isEmpty()) {
            System.out.println("No patients matched.");
            return;
        }
        matches.forEach(Main::printPatient);
    }

    private void searchPatientsByAge() {
        int age = Integer.parseInt(readRequired("Age: "));
        List<Patient> matches = patientService.searchPatient(age);
        if (matches.isEmpty()) {
            System.out.println("No patients matched.");
            return;
        }
        matches.forEach(Main::printPatient);
    }

    private void searchDoctorsByName() {
        String name = readRequired("Name (partial match): ");
        List<Doctor> matches = doctorService.searchDoctor(name);
        if (matches.isEmpty()) {
            System.out.println("No doctors matched.");
            return;
        }
        matches.forEach(Main::printDoctor);
    }

    private void searchDoctorsBySpecialization() {
        Specialization spec = readSpecialization();
        List<Doctor> matches = doctorService.searchDoctor(spec);
        if (matches.isEmpty()) {
            System.out.println("No doctors matched.");
            return;
        }
        matches.forEach(Main::printDoctor);
    }

    private void createPatient() {
        System.out.println();
        System.out.println("--- Create patient ---");
        Long newId = patientService.createPatient(
                readRequired("First name: "),
                readLine("Middle name (optional): "),
                readRequired("Last name: "),
                readRequired("Contact number: "),
                Integer.parseInt(readRequired("Age: ")),
                readLine("Address (optional): "),
                readRequired("Gender: "),
                readRequired("Medical record number: "),
                readRequired("Blood group: "),
                readRequired("Emergency contact: "));
        System.out.println("Patient created with id: " + newId + " (active by default).");
    }

    private void updatePatient() {
        System.out.println();
        System.out.println("--- Update patient ---");
        Long id = Long.parseLong(readRequired("Patient ID: "));
        patientService.updatePatient(
                id,
                readRequired("First name: "),
                readLine("Middle name (optional): "),
                readRequired("Last name: "),
                readRequired("Contact number: "),
                Integer.parseInt(readRequired("Age: ")),
                readLine("Address (optional): "),
                readRequired("Gender: "),
                readRequired("Medical record number: "),
                readRequired("Blood group: "),
                readRequired("Emergency contact: "),
                readBoolean("Active (true/false): "));
        System.out.println("Patient updated (id: " + id + ").");
    }

    private void viewPatient() {
        Long id = Long.parseLong(readRequired("Patient ID: "));
        printPatient(patientService.searchPatient(id));
    }

    private void listPatients() {
        List<Patient> patients = patientService.getPatients();
        if (patients.isEmpty()) {
            System.out.println("No patients registered.");
            return;
        }
        for (Patient patient : patients) {
            printPatient(patient);
            System.out.println("---");
        }
    }

    private void removePatient() {
        Long id = Long.parseLong(readRequired("Patient ID to remove: "));
        patientService.removePatient(id);
        System.out.println("Remove requested for patient id " + id + ".");
    }

    private void listPatientAppointments() {
        Long patientId = Long.parseLong(readRequired("Patient ID: "));
        List<Appointment> appointments = patientService.getMyAppointments(patientId);
        if (appointments == null || appointments.isEmpty()) {
            System.out.println("No appointments for this patient.");
            return;
        }
        for (Appointment appointment : appointments) {
            printAppointment(appointment);
        }
    }

    private void bookAppointmentForPatient() {
        Long patientId = Long.parseLong(readRequired("Patient ID: "));
        Long doctorId = Long.parseLong(readRequired("Doctor ID: "));
        String startTime = readRequired("Start time (yyyy-MM-dd HH:mm): ");
        double duration = Double.parseDouble(readRequired("Duration in hours (e.g. 0.5): "));
        String result = patientService.bookAppointment(patientId, doctorId, startTime, duration);
        System.out.println(result);
    }

    private void viewAppointmentForPatient() {
        Long patientId = Long.parseLong(readRequired("Patient ID: "));
        Long appointmentId = Long.parseLong(readRequired("Appointment ID: "));
        printAppointment(patientService.getMyAppointmentById(patientId, appointmentId));
    }

    private void cancelAppointmentForPatient() {
        Long patientId = Long.parseLong(readRequired("Patient ID: "));
        Long appointmentId = Long.parseLong(readRequired("Appointment ID: "));
        String reason = readLine("Cancellation reason (optional): ");
        System.out.println(patientService.cancelMyAppointment(patientId, appointmentId, reason));
    }

    private void viewAppointmentById() {
        Long appointmentId = Long.parseLong(readRequired("Appointment ID: "));
        printAppointment(appointmentService.getAppointmentById(appointmentId));
    }

    private void createDoctor() {
        System.out.println();
        System.out.println("--- Create doctor ---");
        Long departmentId = readDepartmentId();
        Long newId = doctorService.createDoctor(
                departmentId,
                readRequired("First name: "),
                readLine("Middle name (optional): "),
                readRequired("Last name: "),
                readRequired("Contact number: "),
                Integer.parseInt(readRequired("Age: ")),
                readLine("Address (optional): "),
                readRequired("Gender: "),
                readSpecialization(),
                readRequired("License number: "),
                Integer.parseInt(readRequired("Years of experience: ")),
                Long.parseLong(readRequired("Consultation fee: ")));
        System.out.println("Doctor created with id: " + newId + " (active, department id: " + departmentId + ").");
    }

    private void updateDoctor() {
        System.out.println();
        System.out.println("--- Update doctor ---");
        Long id = Long.parseLong(readRequired("Doctor ID: "));
        doctorService.updateDoctor(
                id,
                readRequired("First name: "),
                readLine("Middle name (optional): "),
                readRequired("Last name: "),
                readRequired("Contact number: "),
                Integer.parseInt(readRequired("Age: ")),
                readLine("Address (optional): "),
                readRequired("Gender: "),
                Long.parseLong(readRequired("Department ID: ")),
                readSpecialization(),
                readRequired("License number: "),
                Integer.parseInt(readRequired("Years of experience: ")),
                Long.parseLong(readRequired("Consultation fee: ")),
                readRequired("Status (e.g. ACTIVE): "));
        System.out.println("Doctor updated (id: " + id + ").");
    }

    private void viewDoctor() {
        Long id = Long.parseLong(readRequired("Doctor ID: "));
        Doctor doctor = doctorService.getDoctor(id);
        if (doctor == null) {
            System.out.println("Doctor not found.");
            return;
        }
        printDoctor(doctor);
    }

    private void listDoctors() {
        List<Doctor> doctors = doctorService.getDoctors();
        if (doctors.isEmpty()) {
            System.out.println("No doctors registered.");
            return;
        }
        for (Doctor doctor : doctors) {
            printDoctor(doctor);
            System.out.println("---");
        }
    }

    private void removeDoctor() {
        Long id = Long.parseLong(readRequired("Doctor ID to remove: "));
        doctorService.removeDoctor(id);
        System.out.println("Doctor removed (id: " + id + ").");
    }

    private void listDoctorAppointments() {
        Long doctorId = Long.parseLong(readRequired("Doctor ID: "));
        List<Appointment> appointments = doctorService.getMyAppointments(doctorId);
        if (appointments == null || appointments.isEmpty()) {
            System.out.println("No appointments for this doctor.");
            return;
        }
        for (Appointment appointment : appointments) {
            printAppointment(appointment);
        }
    }

    private void viewAppointmentForDoctor() {
        Long doctorId = Long.parseLong(readRequired("Doctor ID: "));
        Long appointmentId = Long.parseLong(readRequired("Appointment ID: "));
        printAppointment(doctorService.getMyAppointmentById(doctorId, appointmentId));
    }

    private void confirmAppointmentForDoctor() {
        Long doctorId = Long.parseLong(readRequired("Doctor ID: "));
        Long appointmentId = Long.parseLong(readRequired("Appointment ID: "));
        System.out.println(doctorService.confirmMyAppointment(doctorId, appointmentId));
    }

    private void completeAppointmentForDoctor() {
        Long doctorId = Long.parseLong(readRequired("Doctor ID: "));
        Long appointmentId = Long.parseLong(readRequired("Appointment ID: "));
        System.out.println(doctorService.completeMyAppointment(doctorId, appointmentId));
    }

    private void markAppointmentNoShowForDoctor() {
        Long doctorId = Long.parseLong(readRequired("Doctor ID: "));
        Long appointmentId = Long.parseLong(readRequired("Appointment ID: "));
        System.out.println(doctorService.markMyAppointmentNoShow(doctorId, appointmentId));
    }

    private void cancelAppointmentForDoctor() {
        Long doctorId = Long.parseLong(readRequired("Doctor ID: "));
        Long appointmentId = Long.parseLong(readRequired("Appointment ID: "));
        String reason = readLine("Cancellation reason (optional): ");
        System.out.println(doctorService.cancelMyAppointment(doctorId, appointmentId, reason));
    }

    private void createDepartment() {
        System.out.println();
        System.out.println("--- Create department ---");
        Long id = departmentService.createDepartment(
                readRequired("Name: "), readLine("Description (optional): "));
        System.out.println("Department created with id: " + id);
    }

    private void updateDepartment() {
        System.out.println();
        System.out.println("--- Update department ---");
        Long id = Long.parseLong(readRequired("Department ID: "));
        departmentService.updateDepartment(
                id, readRequired("Name: "), readLine("Description (optional): "));
        System.out.println("Department updated (id: " + id + ").");
    }

    private void viewDepartment() {
        Long id = Long.parseLong(readRequired("Department ID: "));
        Department department = departmentService.getDepartment(id);
        if (department == null) {
            System.out.println("Department not found.");
            return;
        }
        printDepartment(department);
    }

    private void listDepartments() {
        List<Department> departments = departmentService.getDepartments();
        if (departments.isEmpty()) {
            System.out.println("No departments registered.");
            return;
        }
        for (Department department : departments) {
            printDepartment(department);
            System.out.println("---");
        }
    }

    private void removeDepartment() {
        Long id = Long.parseLong(readRequired("Department ID to remove: "));
        departmentService.removeDepartment(id);
        System.out.println("Department removed (id: " + id + ").");
    }

    private void handleBillingMenu() {
        boolean back = false;
        while (!back) {
            printBillingMenu();
            String choice = readLine("Enter choice: ");
            try {
                switch (choice) {
                    case "1" -> generateBill();
                    case "2" -> viewBillByAppointment();
                    case "3" -> viewBillById();
                    case "4" -> markBillPaid();
                    case "5" -> listBills();
                    case "0" -> back = true;
                    default -> System.out.println("Invalid choice.");
                }
            } catch (RuntimeException e) {
                ExceptionHandlers.reportToConsole(e);
            }
        }
    }

    private void generateBill() {
        Long appointmentId = Long.parseLong(readRequired("Completed appointment ID: "));
        String discountInput = readLine("Discount amount (0 if none): ");
        long discountAmount = discountInput.isEmpty() ? 0L : Long.parseLong(discountInput);
        System.out.println(billingService.generateBillForAppointment(appointmentId, discountAmount));
    }

    private void viewBillByAppointment() {
        Long appointmentId = Long.parseLong(readRequired("Appointment ID: "));
        printBill(billingService.getBillByAppointmentId(appointmentId));
    }

    private void viewBillById() {
        Long billId = Long.parseLong(readRequired("Bill ID: "));
        printBill(billingService.getBillById(billId));
    }

    private void markBillPaid() {
        Long billId = Long.parseLong(readRequired("Bill ID: "));
        System.out.println(billingService.markBillPaid(billId));
    }

    private void listBills() {
        List<BillSummary> bills = billingService.listAllBillSummaries();
        if (bills.isEmpty()) {
            System.out.println("No bills yet.");
            return;
        }
        for (BillSummary summary : bills) {
            printBillSummary(summary);
            System.out.println("---");
        }
    }

    private void handleAnalyticsMenu() {
        boolean back = false;
        while (!back) {
            printAnalyticsMenu();
            String choice = readLine("Enter choice: ");
            try {
                switch (choice) {
                    case "1" -> {
                        System.out.printf("Average consultation fee: %.2f%n", analyticsService.getAverageConsultationFee());
                        System.out.println(analyticsService.feeStatisticsSummary());
                    }
                    case "2" -> {
                        System.out.println("Appointments per doctor (excludes Cancelled):");
                        for (String line : analyticsService.getAppointmentsPerDoctorReport()) {
                            System.out.println(line);
                        }
                    }
                    case "3" -> listDoctorsBySpecialization();
                    case "0" -> back = true;
                    default -> System.out.println("Invalid choice.");
                }
            } catch (RuntimeException e) {
                ExceptionHandlers.reportToConsole(e);
            }
        }
    }

    private void listDoctorsBySpecialization() {
        Specialization spec = readSpecialization();
        List<Doctor> doctors = analyticsService.findDoctorsBySpecialization(spec);
        if (doctors.isEmpty()) {
            System.out.println("No doctors with specialization " + spec + ".");
            return;
        }
        for (Doctor doctor : doctors) {
            printDoctor(doctor);
            System.out.println("---");
        }
    }

    private Long readDepartmentId() {
        List<Department> departments = departmentService.getDepartments();
        if (departments.isEmpty()) {
            throw new IllegalArgumentException(
                    "No departments available. Create a department first (main menu → Manage departments).");
        }
        System.out.println("Departments:");
        for (int i = 0; i < departments.size(); i++) {
            Department department = departments.get(i);
            System.out.printf(
                    "%d. [id=%s] %s%n", i + 1, department.getId(), nullSafe(department.getName()));
        }
        int index = Integer.parseInt(readRequired("Select department (number): ")) - 1;
        if (index < 0 || index >= departments.size()) {
            throw new IllegalArgumentException("Invalid department selection.");
        }
        return departments.get(index).getId();
    }

    private Specialization readSpecialization() {
        Specialization[] values = Specialization.values();
        System.out.println("Specializations:");
        for (int i = 0; i < values.length; i++) {
            System.out.println((i + 1) + ". " + values[i].name());
        }
        int index = Integer.parseInt(readRequired("Select specialization (number): ")) - 1;
        if (index < 0 || index >= values.length) {
            throw new IllegalArgumentException("Invalid specialization index.");
        }
        return values[index];
    }

    private static void printPatient(Patient patient) {
        System.out.printf(
                "Patient[id=%s, name=%s %s %s, age=%s, contact=%s, MRN=%s, blood=%s, active=%s]%n",
                patient.getId(),
                nullSafe(patient.getFirstName()),
                nullSafe(patient.getMiddleName()),
                nullSafe(patient.getLastName()),
                patient.getAge(),
                patient.getContactNumber(),
                patient.getMedicalRecordNumber(),
                patient.getBloodGroup(),
                patient.getStatus());
    }

    private static void printDoctor(Doctor doctor) {
        System.out.printf(
                "Doctor[id=%s, departmentId=%s, name=%s %s %s, speciality=%s, fee=%s, license=%s, status=%s]%n",
                doctor.getId(),
                doctor.getDepartmentId(),
                nullSafe(doctor.getFirstName()),
                nullSafe(doctor.getMiddleName()),
                nullSafe(doctor.getLastName()),
                doctor.getSpeciality(),
                doctor.getConsultationFee(),
                doctor.getLicenseNumber(),
                doctor.getStatus());
    }

    private static void printDepartment(Department department) {
        System.out.printf(
                "Department[id=%s, name=%s, description=%s]%n",
                department.getId(),
                nullSafe(department.getName()),
                nullSafe(department.getDescription()));
    }

    private static void printAppointment(Appointment appointment) {
        System.out.printf(
                "Appointment[id=%s, doctorId=%s, patientId=%s, status=%s, start=%s, durationHours=%s, cancellationReason=%s]%n",
                appointment.getId(),
                appointment.getDoctorId(),
                appointment.getPatientId(),
                appointment.getAppointmentStatus(),
                appointment.getSlot().getSlotStartTime(),
                appointment.getSlot().getSlotDuration(),
                nullSafe(appointment.getCancellationReason()));
    }

    private static void printBill(Bill bill) {
        System.out.printf(
                "Bill[id=%s, appointmentId=%s, subTotal=%s, tax=%s, discount=%s, total=%s, status=%s]%n",
                bill.getId(),
                bill.getAppointmentId(),
                bill.getSubTotal(),
                bill.getTaxAmount(),
                bill.getDiscountAmount(),
                bill.getTotalAmount(),
                bill.getStatus());
    }

    private static void printBillSummary(BillSummary summary) {
        System.out.printf(
                "Bill[id=%s, appointmentId=%s, subTotal=%s, tax=%s, discount=%s, total=%s, status=%s]%n",
                summary.getBillId(),
                summary.getAppointmentId(),
                summary.getSubTotal(),
                summary.getTaxAmount(),
                summary.getDiscountAmount(),
                summary.getTotalAmount(),
                summary.getStatus());
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    private String readRequired(String prompt) {
        String value = readLine(prompt);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Value is required.");
        }
        return value;
    }

    private boolean readBoolean(String prompt) {
        String value = readRequired(prompt);
        if ("true".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value) || "1".equals(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value) || "no".equalsIgnoreCase(value) || "0".equals(value)) {
            return false;
        }
        throw new IllegalArgumentException("Expected true/false.");
    }

    private static String nullSafe(String value) {
        return value == null ? "" : value;
    }

    private static void printMainMenu() {
        System.out.println();
        System.out.println("╔══════════════════════════════════╗");
        System.out.println("║           MediTrack              ║");
        System.out.println("╠══════════════════════════════════╣");
        System.out.println("║  1. Manage patients              ║");
        System.out.println("║  2. Manage doctors               ║");
        System.out.println("║  3. Billing                      ║");
        System.out.println("║  4. Search                       ║");
        System.out.println("║  5. Manage departments           ║");
        System.out.println("║  6. Analytics                    ║");
        System.out.println("║  7. Clinic snapshot (demo IDs)   ║");
        System.out.println("║  0. Exit                         ║");
        System.out.println("╚══════════════════════════════════╝");
    }

    private static void printPatientMenu() {
        System.out.println();
        System.out.println("--- Patients ---");
        System.out.println("1. Create patient");
        System.out.println("2. Update patient");
        System.out.println("3. View patient by ID");
        System.out.println("4. List all patients");
        System.out.println("5. Remove patient");
        System.out.println("6. View my appointments");
        System.out.println("7. Book appointment");
        System.out.println("8. View appointment by ID");
        System.out.println("9. Cancel appointment");
        System.out.println("0. Back");
    }

    private static void printDoctorMenu() {
        System.out.println();
        System.out.println("--- Doctors ---");
        System.out.println("1. Create doctor");
        System.out.println("2. Update doctor");
        System.out.println("3. View doctor by ID");
        System.out.println("4. List all doctors");
        System.out.println("5. Remove doctor");
        System.out.println("6. View doctor appointments");
        System.out.println("7. Manage departments");
        System.out.println("8. View appointment by ID");
        System.out.println("9. Confirm appointment");
        System.out.println("10. Complete appointment");
        System.out.println("11. Mark appointment no-show");
        System.out.println("12. Cancel appointment");
        System.out.println("0. Back");
    }

    private static void printDepartmentMenu() {
        System.out.println();
        System.out.println("--- Departments ---");
        System.out.println("1. Create department");
        System.out.println("2. Update department");
        System.out.println("3. View department by ID");
        System.out.println("4. List all departments");
        System.out.println("5. Remove department");
        System.out.println("0. Back");
    }

    private static void printBillingMenu() {
        System.out.println();
        System.out.println("--- Billing ---");
        System.out.println("1. Generate bill (Completed appointment only)");
        System.out.println("2. View bill by appointment ID");
        System.out.println("3. View bill by bill ID");
        System.out.println("4. Mark bill as Paid");
        System.out.println("5. List all bills");
        System.out.println("0. Back");
    }

    private static void printAnalyticsMenu() {
        System.out.println();
        System.out.println("--- Analytics ---");
        System.out.println("1. Average consultation fee & fee stats");
        System.out.println("2. Appointments per doctor");
        System.out.println("3. List doctors by specialization");
        System.out.println("0. Back");
    }
}