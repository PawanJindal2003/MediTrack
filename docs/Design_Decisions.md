# Design Decisions — MediTrack

Why the code is shaped the way it is, what rules it enforces, and what is
deliberately left for later. Diagrams render on GitHub; each complex diagram is
paired with a plain-English summary so the doc still reads without rendering.

---

## 1 · System overview

```mermaid
flowchart TB
    U["👤 User (console)"] --> M["Main<br/>menus · input · seed data"]
    M --> PS["PatientService"]
    M --> DS["DoctorService"]
    M --> DPS["DepartmentService"]
    M --> BS["BillingService"]
    M --> AN["AnalyticsService"]
    PS --> AS["AppointmentService"]
    DS --> AS
    DS -.->|"requireDepartment()"| DPS
    PS --> PR[("PatientRepositoryImpl")]
    DS --> DR[("DoctorRepositoryImpl")]
    DPS --> DPR[("DepartmentRepositoryImpl")]
    AS --> AR[("AppointmentRepositoryImpl")]
    BS --> BR[("BillRepositoryImpl")]
    AS --> OBS["AppointmentEventPublisher<br/>+ ConsoleReminderObserver"]
    AS --> IG["IdGenerator<br/>(AtomicLong)"]
```

| Decision | Why |
|---|---|
| **Console UI in `Main`** | The assignment is a menu-driven Core Java app; no web/framework layer hides the Java being assessed. |
| **Service layer** | Business rules (availability, delete guards, billing) live in services, not in menus or entities — menus stay thin and testable via `TestRunner`. |
| **Repository interfaces + in-memory impls** | Services depend on interfaces (`PatientRepository`, …); today’s impls are `HashMap` singletons (not CSV/JDBC). |
| **Constructor injection** | Services take repositories in their constructors — explicit dependencies, easy to wire in `Main` and in `TestRunner`. |
| **No Maven/Gradle** | Plain `javac`/`java` keeps the focus on Java itself; the repo remains IntelliJ-openable as-is. |
| **Bonus scope** | Design patterns (Singleton, Factory, Strategy, Observer) + Java Streams (`AnalyticsService`). **Not** implementing CSV persistence or AI (per project choice). |

---

## 2 · Entity relationships (the core model)

```mermaid
erDiagram
    DEPARTMENT ||--o{ DOCTOR : "doctor.departmentId"
    MEDICAL_ENTITY ||--o{ PERSON : extends
    PERSON ||--o{ DOCTOR : extends
    PERSON ||--o{ PATIENT : extends
    DOCTOR ||--o{ APPOINTMENT : "appointment.doctorId"
    PATIENT ||--o{ APPOINTMENT : "appointment.patientId"
    APPOINTMENT ||--|| SLOT : contains
    APPOINTMENT ||--o| BILL : "one issued bill per completed visit"
```

### Why references are ids, not object graphs

- `Appointment` stores `doctorId`/`patientId` (logical foreign keys), **not**
  nested `Doctor`/`Patient` objects, and `Person` carries **no** appointment list.
- There is exactly **one owner** of appointment data: `AppointmentRepositoryImpl`.
  Doctor/patient appointment lists are *queries* (`findByDoctorId`, `findByPatientId`),
  never copies — so the two sides can never disagree.
- `Bill` references only `appointmentId`; fee/tax/discount are stored on the bill;
  patient/doctor names are derived when printing.

### Inheritance, abstraction & interfaces

```mermaid
classDiagram
    class Searchable {
        <<interface>>
        +getSearchableText()
        +matchesSearch(keyword)
    }
    class Payable {
        <<interface>>
        +generateBill(appointmentId, discount)
        +calculateTax(subtotal)
    }
    class MedicalEntity {
        <<abstract>>
        +Long id
        +getFirstName()*
        +getLastName()*
        +equals/hashCode by id
    }
    class Person {
        +demographics…
        +clone() deep DOB
    }
    class Doctor {
        +departmentId
        +consultationFee
        +generateBill() draft quote
    }
    class Patient {
        +MRN, bloodGroup
        +clone()
    }
    class Bill {
        +generateBill() issued totals
    }
    Searchable <|.. MedicalEntity
    MedicalEntity <|-- Person
    Person <|-- Doctor
    Person <|-- Patient
    Payable <|.. Doctor
    Payable <|.. Bill
```

Shared demographics live on `Person` under `MedicalEntity`. Role-specific fields
sit on subclasses. **`BillSummary`** is an immutable DTO in `dtos/` (final fields,
no setters).

---

## 3 · Booking an appointment — rules and flow

```mermaid
flowchart TD
    A["bookAppointment(startText, durationHrs, doctorId, patientId)"] --> B{"Patient exists?"}
    B -- No --> X1["return: Patient not found"]
    B -- Yes --> C{"Doctor exists?"}
    C -- No --> X2["return: Doctor not found"]
    C -- Yes --> D["DateUtil.parseAppointmentSlot()"]
    D -- InvalidDataException --> X3["return: Invalid start time…"]
    D -- OK --> HOURS{"ClinicHours.validateSlot<br/>09:00–17:00 same day"}
    HOURS -- fail --> X3b["return: clinic hours message"]
    HOURS -- OK --> E{"Doctor free?<br/>no overlap with active bookings"}
    E -- No --> X4["return: Doctor not available"]
    E -- Yes --> F["new Slot · Appointment(Pending)<br/>IdGenerator · observer notifyBooked"]
    F --> G[("appointmentRepository.save()")]
    G --> H["return: Slot booked successfully…"]
```

Availability detail (`isDoctorAvailable`):

- Requested window: `[start, start + duration)` (duration is in **hours**).
- Existing window per appointment: `[slotStart, slotStart + slotDuration)`.
- Overlap ⇔ the windows intersect; **adjacent** slots do **not** clash.
- **Non-active** statuses (`Cancelled`, `Completed`, `NoShow`) free the slot.

**Clinic hours:** identical for every doctor (`Constants.CLINIC_OPEN_HOUR` /
`CLINIC_CLOSE_HOUR` via `ClinicHours`). No per-doctor lunch or leave calendars.

**Deliberately not checked:** patient double-booking, bookings in the past,
active-status gating before book.

**No reschedule:** patients cancel and book again if they need a new slot.

---

## 4 · Department ↔ Doctor rules

```mermaid
flowchart TD
    A["Create / update doctor"] --> B{"requireDepartment(departmentId)"}
    B -- "null or unknown" --> X["InvalidDataException"]
    B -- Valid --> C[("save doctor with that departmentId")]
    D["Remove department"] --> E{"Any doctor<br/>with this departmentId?"}
    E -- Yes --> Y["InvalidDataException:<br/>doctors still assigned"]
    E -- No --> Z[("delete department")]
```

---

## 5 · Storage & identity

```mermaid
flowchart LR
    subgraph Singletons["Repository singletons (eager, static)"]
        PR["PatientRepositoryImpl<br/>HashMap + nextId"]
        DR["DoctorRepositoryImpl<br/>HashMap + nextId"]
        DPR["DepartmentRepositoryImpl<br/>HashMap + nextId"]
        AR["AppointmentRepositoryImpl<br/>HashMap by appointment id"]
        BR["BillRepositoryImpl<br/>HashMap by bill id"]
    end
    IG["IdGenerator<br/>AtomicLong appointment + bill ids"] --> AR
    IG --> BR
    CFG["AppConfiguration<br/>eager singleton"] --> M["Main banner"]
```

| Choice | Rationale |
|---|---|
| Eager singleton repos | One shared store per JVM section; demonstrates Singleton (assignment bonus B). |
| `HashMap<Long, T>` per repo | O(1) lookup; streams power list/filter/search. **`DataStore<T>`** from the problem text is **not** used — repos wrap `HashMap` directly. |
| Ids | Per-repo `nextId` (doctor/patient/department) + `IdGenerator` (appointments, bills). |
| In-memory only | Bonus A (CSV/`--loadData`) **not** implemented by choice; `--loadData` prints a notice and seed data still loads. |

> **Concurrency:** only `IdGenerator` uses `AtomicLong`. Console + `HashMap` repos
> assume a single user thread.

---

## 6 · Validation & error handling

```mermaid
flowchart TD
    IN["Menu input"] --> R["readRequired / parse numbers"]
    R -- Fail --> EH["ExceptionHandlers.reportToConsole"]
    R -- OK --> V["Validator<br/>requireNonBlank · requireAge · requireFound …"]
    V -- InvalidDataException --> EH
    V -- OK --> S["Services · AppointmentService · BillFactory"]
    S -- MediTrackException --> EH
    S -- booking business rule --> STR["return String message<br/>(not found / unavailable)"]
    STR --> OUT["println result"]
    EH --> OUT2["println Error: …"]
```

| Piece | Role |
|---|---|
| **`util/Validator`** | Central validation for CRUD, bills, durations, ids. |
| **`util/DateUtil`** | Parse/format `yyyy-MM-dd HH:mm`; wraps parse errors in **`InvalidDataException`** (exception chaining). |
| **`InvalidDataException`** | Unknown ids, bad input, delete guards, department/doctor/patient rules. |
| **`AppointmentNotFoundException`** | `getAppointmentById` when missing. |
| **`ExceptionHandlers`** | Single user-facing message path for menus (no `@ControllerAdvice` in a console app). |
| **Polymorphism** | Overloaded `searchPatient` / `searchDoctor`; `Payable.generateBill()` on `Doctor` (draft) and `Bill` (issued). |
| **Cloning** | `Patient.clone()`, `Appointment.clone()` with a **new** `Slot` instance (deep copy of nested slot). |

Optional fields (middle name, address, description) normalize to `null` via `Validator.blankToNull`.

---

## 7 · Billing & appointments lifecycle

| Step | Rule |
|---|---|
| Book | `Pending` |
| Confirm | Doctor menu; observer reminder |
| Complete | Required before billing |
| Bill | `BillingService` + `BillFactory`; one bill per **Completed** appointment; tax via `StandardBillingStrategy` |
| Pay | Mark `BillStatus.Paid` |
| Cancel | `Pending`/`Confirmed` only; reason stored |

---

## 8 · Search

| API | Use |
|---|---|
| `PatientService.searchPatient(Long)` | By id (throws if missing) |
| `PatientService.searchPatient(String)` | Name substring (`Searchable.matchesSearch`) |
| `PatientService.searchPatient(int)` | Exact age |
| `DoctorService.`searchDoctor(…)` | By id, name, or `Specialization` |
| **Main → Search** | Options 1–6 (by id / lists) plus **7–10** (name, age, doctor name, specialization) |

---

## 9 · Seed data

```mermaid
flowchart LR
    A["Main starts"] --> B["seedSampleDepartments<br/>(if empty)"]
    B --> C["seedSampleDoctors<br/>(by department name, if empty)"]
    C --> D["seedSamplePatients<br/>(if empty)"]
    D --> E["Menu opens"]
```

Doctors are matched to departments **by name** so ids can vary between runs.
Each seeder is a no-op when its store is already populated.

---

## 10 · Alignment with `PROBLEM_STATEMENT.md`

### Implemented (core + chosen bonuses)

| Rubric area | Status |
|---|---|
| Docs: Setup, JVM, Design, README | ✅ |
| Encapsulation + **`Validator`** | ✅ |
| Inheritance `Person` → Doctor/Patient + **`MedicalEntity`** | ✅ |
| Polymorphism: **`searchPatient`** overloads, **`generateBill()`** overrides | ✅ |
| **`Searchable` / `Payable`** (package `interfaces/`) | ✅ |
| **`Cloneable`** (Patient, Appointment + Slot) | ✅ |
| Immutable **`BillSummary`**, enums, static blocks | ✅ |
| Custom exceptions + handling | ✅ |
| CRUD, appointments, billing, search UI | ✅ |
| **Bonus B:** Singleton, Factory, Strategy, Observer | ✅ (one strategy impl) |
| **Bonus D:** Streams analytics + search filters | ✅ |
| **`TestRunner`** | ✅ 80 checks (fresh JVM) |

### Intentionally not implemented

| Item | Notes |
|---|---|
| **Bonus A:** CSV / serialization / `--loadData` load | Flag only prints a message |
| **Bonus C:** `AIHelper` | Out of scope |
| **`util/DataStore<T>`** | Repos use `HashMap` directly |
| **`util/CSVUtil`**, `Constants` file paths | N/A without persistence |
| Second **`BillingStrategy`** in UI | Only `StandardBillingStrategy` wired |
| Lazy singleton demo | Only eager (`AppConfiguration`, repos) |
| Concurrency demo (threads, `TimerTask`) | Only `AtomicLong` ids |
| JavaDoc HTML, UML, walkthrough video | Optional deliverables |
| Screenshots in `docs/images/` | Checklist documented; files not committed |

### Delete guards

- **Department:** blocked while doctors reference it.
- **Doctor / patient:** blocked while **active** appointments exist (`Pending`/`Confirmed`).

---

## 11 · Testing strategy

```mermaid
flowchart LR
    TR["TestRunner.main"] --> W["Wire real services + repos"]
    W --> T1["Departments · Patients · Doctors"]
    W --> T2["Appointments + clinic hours"]
    W --> T3["Billing · Analytics"]
    W --> T4["Search · clone · Payable"]
    W --> T5["Delete guards · IdGenerator"]
    T1 & T2 & T3 & T4 & T5 --> SUM["PASS/FAIL · exit code 0/1"]
```

Manual runner (no JUnit): wires the same stack as `Main` in a **fresh JVM**
(singleton stores must be empty). Covers lifecycle, billing, search overloads,
`Patient`/`Appointment` clone independence, and `MediTrackException` paths.

---

## 12 · Optional follow-ups (if rubric asks for more)

1. Thin **`DataStore<T>`** wrapper used by one repository (name parity only).
2. Second billing strategy (e.g. senior discount) + menu toggle.
3. **Lazy** singleton example alongside eager repos.
4. Screenshot files under `docs/images/`.
5. Sync **`BillSummary`** package name with spec (`entity/` vs `dtos/`).