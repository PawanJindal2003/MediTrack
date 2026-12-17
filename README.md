# MediTrack

**Menu-driven Core Java console app** for clinic departments, doctors, patients, appointments, billing, search, and analytics. Ships with **pre-loaded demo data** (including sample visits and a paid bill) so you can explore every menu without manual setup.

| | |
|---|---|
| **Stack** | Java 17+ · plain `javac`/`java` (no Maven/Gradle) |
| **Storage** | In-memory `HashMap` repositories (singleton per JVM) |
| **Tests** | `TestRunner` — 80 manual checks, no JUnit |
| **Assignment** | See [`PROBLEM_STATEMENT.md`](PROBLEM_STATEMENT.md) |

---

## Quick start

```bash
javac -d out $(find src/main/java -name '*.java')
java -cp out com.airtribe.meditrack.Main
```

On startup you get a **welcome banner**, a **clinic snapshot** (all demo IDs), and **quick-tour hints**. At any time, main menu **`7`** reprints the snapshot.

```bash
# Optional: verify behaviour in a fresh JVM
java -cp out com.airtribe.meditrack.test.TestRunner
# → Tests run: 80 | Passed: 80 | Failed: 0
```

Detailed setup, screenshots, troubleshooting: [`docs/Setup_Instructions.md`](docs/Setup_Instructions.md)

---

## Table of contents

- [What you can do](#what-you-can-do)
- [First-run demo flow](#first-run-demo-flow)
- [Architecture](#architecture)
- [Domain model](#domain-model)
- [Appointment lifecycle & booking](#appointment-lifecycle--booking)
- [Billing](#billing)
- [OOP, validation & patterns](#oop-validation--patterns)
- [Menus reference](#menus-reference)
- [Demo seed data](#demo-seed-data)
- [Project layout](#project-layout)
- [Documentation](#documentation)
- [Limitations & scope](#limitations--scope)

---

## What you can do

| Feature | Details |
|---------|---------|
| **Departments** | CRUD; delete blocked while doctors are assigned |
| **Doctors** | CRUD; must link to a valid department; specialization, license, fee |
| **Patients** | CRUD; MRN, blood group, emergency contact, active flag |
| **Appointments** | Book, view by doctor/patient/id; **09:00–17:00** clinic hours; doctor overlap check; no reschedule (cancel & rebook) |
| **Lifecycle** | `Pending` → confirm → `Confirmed` → complete / no-show → `Completed` / `NoShow`; cancel with reason from Pending/Confirmed |
| **Billing** | One bill per **Completed** visit; tax 5%; optional discount; mark **Paid** |
| **Search** | By ID; patients by **name** or **age**; doctors by **name** or **specialization**; list doctors/departments |
| **Analytics** | Average consultation fee, appointments per doctor (streams), doctors by specialization |
| **Observer** | Console reminders when appointments are booked or confirmed |
| **Validation** | Central `Validator`; `DateUtil` for slot times; `InvalidDataException` / `AppointmentNotFoundException` |

**Not implemented (by design):** CSV/`--loadData` persistence, AI helper, second billing strategy in UI.

---

## First-run demo flow

Suggested path using **seeded IDs** from the startup snapshot:

1. **Main → 7** — note appointment ids and statuses.
2. **Search → 7** — name `Patel` · **Search → 10** — `Cardiologist`.
3. **Doctors → 9** — confirm a **Pending** visit (watch observer reminder).
4. **Doctors → 10** — complete a **Confirmed** visit.
5. **Billing → 1** — generate bill for that completed id (discount optional).
6. **Billing → 5** — list bills (includes a **pre-paid** sample bill).
7. **Analytics → 1–3** — fee stats and per-doctor counts.

```mermaid
flowchart LR
    P[Pending] -->|Doctor: Confirm| C[Confirmed]
    C -->|Doctor: Complete| D[Completed]
    C -->|Doctor: No-show| N[NoShow]
    P -->|Cancel| X[Cancelled]
    C -->|Cancel| X
    D -->|Billing: Generate| B[Bill Issued]
    B -->|Mark Paid| Paid[Paid]
```

---

## Architecture

```mermaid
flowchart TB
    U["Console user"] --> M["Main"]
    M --> PS["PatientService"]
    M --> DS["DoctorService"]
    M --> DPS["DepartmentService"]
    M --> BS["BillingService"]
    M --> AN["AnalyticsService"]
    PS --> AS["AppointmentService"]
    DS --> AS
    AS --> OBS["Observer: book / confirm"]
    PS --> PR[("PatientRepositoryImpl")]
    DS --> DR[("DoctorRepositoryImpl")]
    AS --> AR[("AppointmentRepositoryImpl")]
    BS --> BR[("BillRepositoryImpl")]
    AS --> BF["BillFactory + BillingStrategy"]
```

| Package | Role |
|---------|------|
| `Main` | Menus, I/O, seed data, welcome snapshot |
| `service/` | Business rules, search overloads, billing |
| `repository/` + `impls/` | Interfaces + in-memory singleton stores |
| `entity/` | `MedicalEntity` → `Person` → `Doctor` / `Patient`, `Appointment`, `Bill`, … |
| `interfaces/` | `Searchable`, `Payable` |
| `exception/` | `MediTrackException`, handlers for menus |
| `util/` | `Validator`, `DateUtil`, `ClinicHours`, `IdGenerator` |
| `factory/`, `billing/`, `observer/` | Factory, Strategy, Observer (bonus) |
| `config/` | `AppConfiguration` (eager singleton, tax/hours banner) |
| `test/` | `TestRunner` |

---

## Domain model

- **References by id:** `Appointment` holds `doctorId` / `patientId`; `Bill` holds `appointmentId` only.
- **Single appointment store:** lists per doctor/patient are queries, not duplicated collections on `Person`.
- **Delete guards:** cannot remove department with doctors; cannot remove doctor/patient with **active** (`Pending`/`Confirmed`) appointments.

```mermaid
classDiagram
    class MedicalEntity {
        <<abstract>>
    }
    class Person
    class Doctor
    class Patient
    class Appointment
    class Slot
    class Bill
    MedicalEntity <|-- Person
    Person <|-- Doctor
    Person <|-- Patient
    Appointment *-- Slot
    Doctor ..|> Payable : generateBill quote
    Bill ..|> Payable : generateBill totals
    MedicalEntity ..|> Searchable
```

---

## Appointment lifecycle & booking

**Book** (Patients → 7): `yyyy-MM-dd HH:mm`, duration in **hours**.

```mermaid
flowchart TD
    A[bookAppointment] --> B{Patient & doctor exist?}
    B -- no --> R1[String: not found]
    B -- yes --> C[DateUtil.parse + ClinicHours 09-17]
    C -- invalid --> R2[String: hours/time error]
    C -- ok --> D{Doctor free? active appts only}
    D -- no --> R3[Doctor not available]
    D -- yes --> S[Save Pending + observer]
```

**Rules**

- Adjacent slots allowed (end of one = start of next).
- Cancelled / completed / no-show slots can be rebooked.
- Patient double-booking and “past time” are **not** enforced.

---

## Billing

- Fee = doctor’s `consultationFee`; tax = `Constants.TAX_RATE` (5%) via `StandardBillingStrategy` + `BillFactory`.
- `Doctor.generateBill()` → draft `BillSummary` (`Payable`); issued `Bill.generateBill()` → final summary.
- Menu **3**: generate (completed only), view by appointment/bill id, mark paid, list all.

---

## OOP, validation & patterns

| Rubric / topic | In code |
|----------------|---------|
| Encapsulation + validation | Private fields; `Validator` on create/update |
| Inheritance | `MedicalEntity` → `Person` → `Doctor`, `Patient` |
| Polymorphism | `searchPatient(Long\|String\|int)`; `searchDoctor(…)`; `Payable.generateBill()` on `Doctor` / `Bill` |
| Interfaces | `Searchable.matchesSearch`, `Payable.calculateTax` defaults |
| Immutable DTO | `dtos.BillSummary` |
| Cloneable | `Patient.clone()`, `Appointment.clone()` (deep `Slot`) |
| Custom exceptions | `InvalidDataException`, `AppointmentNotFoundException`, `ExceptionHandlers` |
| Constructor chaining | `AppointmentService` 3-arg → `this(…, 4-arg)`; exceptions → `super(…)` |
| **Singleton** | Repository impls, `AppConfiguration`, `IdGenerator` |
| **Factory** | `BillFactory` (draft / issued) |
| **Strategy** | `BillingStrategy` / `StandardBillingStrategy` |
| **Observer** | `AppointmentEventPublisher`, `ConsoleReminderObserver` |
| **Streams** | `AnalyticsService`, search filters |

---

## Menus reference

### Main

| # | Action |
|---|--------|
| 1 | Manage patients |
| 2 | Manage doctors |
| 3 | Billing |
| 4 | Search |
| 5 | Manage departments |
| 6 | Analytics |
| **7** | **Clinic snapshot (demo IDs & hints)** |
| 0 | Exit |

### Patients

Create · Update · View · List · Remove · **6** View my appointments · **7** Book · **8** View appointment · **9** Cancel

### Doctors

Create · Update · View · List · Remove · **6** View appointments · **7** Departments · **8** View appointment · **9** Confirm · **10** Complete · **11** No-show · **12** Cancel

### Search

| # | Action |
|---|--------|
| 1–2 | Patient / doctor by ID |
| 3 | List all doctors |
| 4–5 | Department by ID / list |
| 6 | Appointment by ID |
| 7–8 | Patients by name / age |
| 9–10 | Doctors by name / specialization |

### Billing

Generate (completed) · View by appointment id · View by bill id · Mark paid · List all

### Analytics

Average fee & stats · Appointments per doctor · Doctors by specialization

---

## Demo seed data

Loaded when each store is empty (typical **first JVM** after compile).

### Departments

General Medicine · Cardiology · Pediatrics

### Doctors (typical ids 1–3)

| Name | Department | Specialization | Fee |
|------|------------|----------------|-----|
| Ananya R Sharma | General Medicine | Dermatologist | 800 |
| Rahul Mehta | Cardiology | Cardiologist | 1500 |
| Priya K Nair | Pediatrics | Neurologist | 1200 |

### Patients (typical ids 1–3)

| Name | MRN | Blood | Age |
|------|-----|-------|-----|
| Aarav Patel | MRN-10001 | O+ | 28 |
| Isha M Gupta | MRN-10002 | A+ | 35 |
| Vikram S Reddy | MRN-10003 | B+ | 52 |

### Sample appointments (created on first run)

| Typical scenario | Status | Try |
|------------------|--------|-----|
| Patel + Mehta (future slot) | Pending | Doctors → 9 Confirm |
| Gupta + Sharma | Confirmed | Doctors → 10 Complete |
| Reddy + Nair | Pending | Patients → 9 Cancel or keep |
| Earlier Patel + Mehta visit | Completed + **Paid** bill | Billing → 5 List |

Always confirm ids via **Main → 7** or list menus — ids assume an empty store.

---

## Project layout

```text
MediTrack/
├── README.md
├── PROBLEM_STATEMENT.md
├── docs/
│   ├── Setup_Instructions.md
│   ├── JVM_Report.md
│   ├── Design_Decisions.md
│   └── images/              # screenshot checklist
└── src/main/java/com/airtribe/meditrack/
    ├── Main.java
    ├── config/ constants/ entity/ enums/ dtos/
    ├── interfaces/ exception/ util/
    ├── repository/ + impls/
    ├── service/             # Patient, Doctor, Department, Appointment, Billing, Analytics
    ├── billing/ factory/ observer/
    └── test/TestRunner.java
```

---

## Documentation

| Doc | Contents |
|-----|----------|
| [Setup_Instructions.md](docs/Setup_Instructions.md) | JDK, IDE, compile/run, screenshots |
| [JVM_Report.md](docs/JVM_Report.md) | Class loader, heap/stack, JIT, WORA |
| [Design_Decisions.md](docs/Design_Decisions.md) | Rules, gaps vs problem statement, testing |

---

## Limitations & scope

- **In-memory:** restart = fresh seed; `--loadData` only prints a notice (no CSV).
- **Billing:** single strategy in use; no procedure line items.
- **Overlap:** doctor-only; no patient clash or past-slot check.
- **Concurrency:** `AtomicLong` ids; console is single-threaded.
- **Rubric naming:** no `DataStore<T>`/`CSVUtil`; package `interfaces/` (not `interface/`); `BillSummary` in `dtos/`.
- **Screenshots:** not committed — see [`docs/images/README.md`](docs/images/README.md).

---

## Sample console excerpt

```text
╔════════════════════════════════════════════════════════════╗
║  MediTrack Clinic — demo data loaded                       ║
╠════════════════════════════════════════════════════════════╣
║  Clinic hours: 09:00 – 17:00 daily (same for all doctors)  ║
╚════════════════════════════════════════════════════════════╝

--- Clinic snapshot (use these IDs in menus) ---
...
Appointment[id=2, ..., status=Confirmed, ...]
  → Doctors menu: 10 Complete, then Billing: 1 Generate bill

╔══════════════════════════════════╗
║  7. Clinic snapshot (demo IDs)   ║
╚══════════════════════════════════╝
```

---

*MediTrack — Core Java clinic & appointment manager with billing, search, and manual tests.*