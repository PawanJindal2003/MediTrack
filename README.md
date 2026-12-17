# MediTrack — Clinic & Appointment Management System

A menu-driven **Core Java** console application for managing clinic departments, doctors,
patients, and appointments. Data is kept **in memory** for the current run — there is no
database and no file persistence yet (see [Limitations](#-known-limitations)).

> **How to explore this repo:** start with the diagrams below (they render on GitHub),
> then skim [`docs/Design_Decisions.md`](docs/Design_Decisions.md). Every claim in this
> README describes code that actually exists today.

---

## Table of contents

- [Feature map](#-feature-map)
- [Architecture at a glance](#-architecture-at-a-glance)
- [Entity relationships](#-entity-relationships)
- [Booking flow](#-booking-flow)
- [Prerequisites](#-prerequisites)
- [Compile & run](#-compile--run)
- [Run the manual tests](#-run-the-manual-tests)
- [Seed (demo) data](#-seed-demo-data)
- [Menu map](#-menu-map)
- [Sample run](#-sample-run)
- [Project structure](#-project-structure)
- [Docs](#-docs)
- [Known limitations](#-known-limitations)

---

## ✅ Feature map

| Area | Status |
|---|---|
| Departments CRUD | ✅ Create / view / update / list / remove (removal blocked while doctors are assigned) |
| Doctors CRUD | ✅ Requires a valid department; specialization, license, fee, status |
| Patients CRUD | ✅ MRN, blood group, emergency contact, active flag |
| Appointments | ✅ Book + view per doctor/patient; doctor-overlap check; status starts `Pending` |
| Search menu | ✅ By ID; list doctors/departments; **patients by name/age**; **doctors by name/specialization** |
| OOP rubric | ✅ `MedicalEntity`, `Searchable`/`Payable`, `Validator`, `DateUtil`, custom exceptions, `searchPatient` overloads, `Cloneable` |
| Seed/demo data | ✅ Pre-loaded on first start (3 departments, 3 doctors, 3 patients) |
| Billing | ✅ `BillFactory` + `BillingService`: bill on **Completed** appointments only, one bill per appointment, mark Paid |
| Clinic hours | ✅ Same for everyone: **09:00–17:00** (`ClinicHours`); no per-doctor lunch or leave |
| Appointment lifecycle | ✅ Confirm / cancel (with reason) / complete / no-show; get by appointment ID (rebook after cancel if slot needed) |
| Analytics (bonus) | ✅ Average fee, appointments per doctor, doctors by specialization (`AnalyticsService`, streams) |
| Observer (bonus) | ✅ Console reminders on book / confirm (`AppointmentEventPublisher` + `ConsoleReminderObserver`) |
| Cancel appointment | ✅ Patient & doctor menus; cancelled slots can be rebooked |
| Persistence (`--loadData` / CSV) | ⚠️ Flag is recognised but prints “persistence not wired yet” — data does not survive a restart |
| Manual tests | ✅ `TestRunner` (see below) |

---

## 🏗 Architecture at a glance

```mermaid
flowchart TB
    U["👤 User<br/>(console)"] --> M["Main<br/>menu + input"]
    M --> PS["PatientService"]
    M --> DS["DoctorService"]
    M --> DPS["DepartmentService"]
    M --> BS["BillingService"]
    M --> AN["AnalyticsService"]
    PS --> AS["AppointmentService"]
    DS --> AS
    DS --> DPS
    BS --> AR
    PS --> PR[("PatientRepositoryImpl<br/>singleton HashMap")]
    DS --> DR[("DoctorRepositoryImpl<br/>singleton HashMap")]
    DPS --> DPR[("DepartmentRepositoryImpl<br/>singleton HashMap")]
    AS --> AR[("AppointmentRepositoryImpl<br/>singleton HashMap")]
    BS --> BR[("BillRepositoryImpl")]
    PR --> P["Patient"]
    DR --> D["Doctor"]
    DPR --> DEP["Department"]
    AR --> A["Appointment + Slot"]
```

**Layers**

| Layer | Responsibility |
|---|---|
| `Main` | Console menus, prompts, printing, seed data |
| `service/` | Business rules (validation, availability, delete guards, billing, analytics) |
| `repository/` | Storage contracts; `repository/impls/` are in-memory singletons backed by `HashMap` |
| `entity/` | Domain model (`MedicalEntity` → `Person` → Doctor/Patient, `Appointment`, `Bill`, …) |
| `interfaces/` | `Searchable`, `Payable` |
| `exception/` | `InvalidDataException`, `AppointmentNotFoundException`, `ExceptionHandlers` |
| `util/` | `Validator`, `DateUtil`, `ClinicHours`, `IdGenerator` |
| `factory/`, `billing/`, `observer/` | Bill factory, tax strategy, appointment reminders (bonus patterns) |
| `enums/` | `Specialization`, `AppointmentStatus`, `BillStatus` |
| `test/TestRunner` | Manual, assertion-based checks (no JUnit) |

---

## 🔗 Entity relationships

```mermaid
classDiagram
    class MedicalEntity {
        <<abstract>>
        +Long id
    }
    class Person {
        +String firstName
        +String middleName
        +String lastName
        +String contactNumber
        +Integer age
        +Date dateOfBirth
        +String address
        +String gender
    }
    class Doctor {
        +Long departmentId
        +Specialization speciality
        +String licenseNumber
        +Integer yearsOfExperience
        +Long consultationFee
        +String status
    }
    class Patient {
        +String medicalRecordNumber
        +String bloodGroup
        +String emergencyContactNumber
        +Boolean status
    }
    class Department {
        +Long id
        +String name
        +String description
    }
    class Appointment {
        +Long id
        +Long doctorId
        +Long patientId
        +AppointmentStatus appointmentStatus
        +Slot slot
    }
    class Slot {
        +LocalDateTime slotStartTime
        +Double slotDuration
    }
    class Bill {
        +Long id
        +Long appointmentId
        +long subTotal
        +long taxAmount
        +long discountAmount
        +BillStatus status
    }
    MedicalEntity <|-- Person
    Person <|-- Doctor
    Person <|-- Patient
    Department "1" --> "*" Doctor : doctor.departmentId
    Appointment --> Slot : contains
    Appointment "doctorId" --> Doctor : logical FK
    Appointment "patientId" --> Patient : logical FK
    Bill "appointmentId" --> Appointment : logical FK (billing wired)
```

Key relationship rules:

- A doctor **must** reference an existing department (`departmentId` is validated on create/update).
- A department **cannot be removed** while a doctor is still assigned to it.
- An `Appointment` references doctor/patient by **id** and owns exactly one `Slot` (start time + duration in hours).
- A `Bill` (when billing is completed) will reference one appointment via `appointmentId` only — patient/doctor are derivable from that appointment.

---

## 📅 Booking flow

```mermaid
flowchart TD
    A["Patients menu → 7. Book appointment"] --> B["Enter patient ID, doctor ID,<br/>start time (yyyy-MM-dd HH:mm), duration (hours)"]
    B --> C{"Patient & doctor exist?"}
    C -- No --> C1["“Patient not found” / “Doctor not found”"]
    C -- Yes --> D["DateUtil + clinic hours 09:00–17:00"]
    D -- No --> D1["Invalid time / hours message"]
    D -- Yes --> E{"Doctor free in that window?<br/>(inactive statuses ignored)"}
    E -- No --> E1["“Doctor not available”"]
    E -- Yes --> F["Create Slot + Appointment (Pending)<br/>assign id via IdGenerator"]
    F --> G[("Save to AppointmentRepository")]
    G --> H["Slot booked successfully. Appointment id: N"]
```

Notes on the current rules:

- Overlap is checked **only for the doctor** (not “patient double-booked at the same time”).
- New appointments start as **`Pending`**; a doctor can confirm them, and Pending/Confirmed appointments can be cancelled (with reason). Slots must fall within clinic hours (09:00–17:00). Only Confirmed appointments can be completed or marked no-show. After completion, use **Billing** to generate and pay a bill. Cancelled/Completed/NoShow slots are free for rebooking.
- A slot starting exactly when the previous one ends is allowed.

---

## 🧰 Prerequisites

| Tool | Version | Check |
|---|---|---|
| JDK | 17 or newer (developed/verified on JDK 25) | `java -version` and `javac -version` |
| IDE (optional) | IntelliJ IDEA recommended (the repo includes `.idea/`) | — |
| Build tool | **None** — plain `javac`/`java`, no Maven/Gradle file in this repo | — |

Full setup, screenshots checklist, and troubleshooting: → [`docs/Setup_Instructions.md`](docs/Setup_Instructions.md)

---

## ▶ Compile & run

From the project root:

```bash
# 1) Compile everything (output goes to out/)
javac -d out $(find src/main/java -name '*.java')

# 2) Run the app
java -cp out com.airtribe.meditrack.Main
```

Or in IntelliJ: open the project → run `Main.main()`.

> Tip: you can also pass `--loadData`, but persistence is not wired yet — the app
> tells you so and then starts with the seed data described below.

---

## 🧪 Run the manual tests

```bash
javac -d out $(find src/main/java -name '*.java')
java -cp out com.airtribe.meditrack.test.TestRunner
```

Expected output (verified — 80 checks):

```text
============================================
 MediTrack — manual TestRunner
============================================

--- DepartmentService ---
PASS: createDepartment returns an id
PASS: getDepartment returns the created department
...
--- AppointmentService ---
PASS: bookAppointment succeeds for a free slot
PASS: overlapping slot for same doctor is rejected
...

============================================
 Tests run: 80 | Passed: 80 | Failed: 0
 RESULT: ALL TESTS PASSED
============================================
```

The runner exits with status `0` when everything passes and `1` otherwise.
Run it in a **fresh JVM** (repositories are singletons).

---

## 🌱 Seed (demo) data

On a fresh start, `Main` seeds the following (skipped per-type if data already exists). It also creates **sample appointments** (Pending, Confirmed, Completed with a paid bill) and prints a **welcome banner + clinic snapshot** with IDs and quick-tour hints.

**Departments / doctors / patients:**

**Departments** — General Medicine · Cardiology · Pediatrics

**Doctors**

| ID* | Name | Department | Specialization | Fee |
|---|---|---|---|---|
| 1 | Ananya R Sharma | General Medicine | Dermatologist | 800 |
| 2 | Rahul Mehta | Cardiology | Cardiologist | 1500 |
| 3 | Priya K Nair | Pediatrics | Neurologist | 1200 |

**Patients**

| ID* | Name | MRN | Blood | Age |
|---|---|---|---|---|
| 1 | Aarav Patel | MRN-10001 | O+ | 28 |
| 2 | Isha M Gupta | MRN-10002 | A+ | 35 |
| 3 | Vikram S Reddy | MRN-10003 | B+ | 52 |

\*IDs shown are the typical first-run ids; always confirm with **List** in the menus.

---

## 🗂 Menu map

```mermaid
flowchart LR
    subgraph MainMenu["Main menu"]
        M1["1 · Manage patients"]
        M2["2 · Manage doctors"]
        M3["3 · Billing"]
        M4["4 · Search"]
        M5["5 · Manage departments"]
        M6["6 · Analytics"]
    end
    M1 --> P["Patients: CRUD · appointments · book"]
    M2 --> D["Doctors: CRUD · appointments · lifecycle"]
    M3 --> B["Billing: generate · view · pay"]
    M4 --> S["Search: ID · lists · name/age · specialization"]
    M5 --> DEP["Departments: CRUD"]
    M6 --> A["Analytics: fees · appointments per doctor"]
```

| Menu | Options |
|---|---|
| **Main** | 1 Patients · 2 Doctors · 3 Billing · 4 Search · 5 Departments · 6 Analytics · **7 Clinic snapshot** · 0 Exit |
| **Patients** | Create · Update · View · List · Remove · View my appointments · Book appointment |
| **Doctors** | Create · Update · View · List · Remove · View appointments · 7. Manage departments |
| **Departments** | Create · Update · View · List · Remove |
| **Search** | 1–6: by ID / lists / appointment · **7–10:** patients by name/age, doctors by name/specialization |
| **Billing** | Generate bill (completed visit) · view · mark paid · list |
| **Analytics** | Average fee · appointments per doctor · doctors by specialization |

---

## 💻 Sample run

```text
╔══════════════════════════════════╗
║           MediTrack              ║
╠══════════════════════════════════╣
║  1. Manage patients              ║
║  2. Manage doctors               ║
║  3. Billing                      ║
║  4. Search                       ║
║  5. Manage departments           ║
║  6. Analytics                    ║
║  0. Exit                         ║
╚══════════════════════════════════╝
Enter choice: 4

--- Search ---
1. Find patient by ID
...
7. Search patients by name
8. Search patients by age
...
Enter choice: 1
Patient ID: 1
Patient[id=1, name=Aarav  Patel, age=28, contact=9123456780, MRN=MRN-10001, blood=O+, active=true]
```

Booking example (Patients → 7): patient `1`, doctor `2`, start `2027-01-10 10:00`, duration `1`
→ `Slot booked successfully. Appointment id: 1` (first booking in a fresh JVM).

---

## 📁 Project structure

```text
MediTrack/
├── README.md
├── PROBLEM_STATEMENT.md
├── docs/
│   ├── Setup_Instructions.md
│   ├── JVM_Report.md
│   ├── Design_Decisions.md
│   └── images/                  (drop screenshots here — see Setup guide)
└── src/main/java/com/airtribe/meditrack/
    ├── Main.java                console UI + seed data
    ├── config/                  AppConfiguration (eager singleton)
    ├── constants/               Constants (tax, clinic hours)
    ├── entity/                  MedicalEntity, Person, Doctor, Patient, …
    ├── interfaces/              Searchable, Payable
    ├── exception/               MediTrackException hierarchy, ExceptionHandlers
    ├── enums/                   Specialization, AppointmentStatus, BillStatus
    ├── dtos/                    BillSummary (immutable)
    ├── repository/ + impls/     in-memory HashMap singletons
    ├── billing/ + factory/ + observer/
    ├── service/                 Patient, Doctor, Department, Appointment, Billing, Analytics
    ├── util/                    Validator, DateUtil, ClinicHours, IdGenerator
    └── test/                    TestRunner (manual tests)
```

---

## 📚 Docs

- [Setup instructions](docs/Setup_Instructions.md) — JDK, IDE, compile/run, screenshots, troubleshooting
- [JVM report](docs/JVM_Report.md) — class loader, runtime areas, execution engine, JIT vs interpreter, WORA
- [Design decisions](docs/Design_Decisions.md) — architecture, relationships, rules, trade-offs, roadmap

---

## ⚠️ Known limitations

- **In-memory only:** restarting the app resets data to the seed set; `--loadData` does not load files (bonus A skipped).
- **Billing:** single `StandardBillingStrategy`; consultation fee + `Constants.TAX_RATE`; no line-item procedures.
- **Rubric naming gaps:** no `DataStore<T>` or `CSVUtil`; `BillSummary` lives in `dtos/`; package is `interfaces/` not `interface/`.
- **Doctor-only overlap:** no patient double-booking or “past slot” validation.
- **Concurrency:** `AtomicLong` ids only — no threads/`TimerTask` demo.
- **Screenshots:** see [`docs/images/README.md`](docs/images/README.md) — placeholders not committed yet.
- Single-threaded console assumption.
