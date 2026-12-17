# JVM Report — MediTrack

How the Java Virtual Machine loads and runs MediTrack, tied to concrete classes
in this repo (`Main`, services, in-memory repositories, `IdGenerator`).

```mermaid
flowchart LR
    SRC[".java sources"] --> JAVAC["javac"]
    JAVAC --> BC[".class bytecode<br/>e.g. Main.class, DoctorService.class"]
    BC --> CL["Class Loader<br/>finds & loads classes"]
    CL --> RDA["Runtime Data Areas<br/>Heap · Stack · Method Area"]
    CL --> EE["Execution Engine<br/>Interpreter → JIT → native code"]
    EE --> OS["Operating System<br/>Windows / macOS / Linux"]
```

---

## 1 · From source to bytecode

`javac` turns each `.java` file into a platform-neutral `.class` file:

```bash
javac -d out $(find src/main/java -name '*.java')
java -cp out com.airtribe.meditrack.Main
```

- `javac` is the compiler: source → bytecode (it also reports type errors).
- The JVM never runs `.java` files directly — it runs the `.class` files.
- That split is exactly why “compile once, run anywhere” works (see §6).

> 📸 Optional screenshot: the `out/com/airtribe/meditrack/` tree after compiling
> (`Main.class`, `entity/Patient.class`, …). Save as
> [`images/jvm-bytecode.png`](images/jvm-bytecode.png) if you want one.

---

## 2 · Class Loader — finding and loading classes

When you run `java -cp out com.airtribe.meditrack.Main`, the JVM must **load**
`Main` and, lazily, everything it touches. Loading has three phases:

```mermaid
sequenceDiagram
    participant JVM
    participant CL as Class Loader
    participant CP as Classpath (out/)
    JVM->>CL: load com.airtribe.meditrack.Main
    CL->>CP: find Main.class
    CP-->>CL: bytes
    CL->>CL: verify → prepare → resolve (lazy)
    JVM->>CL: run Main.main(...)
    CL->>CL: load referenced classes on first use<br/>(services, entities, enums, repositories)
```

| Phase | What happens | MediTrack example |
|---|---|---|
| **Loading** | Finds `.class` bytes via the classpath and creates a `Class` object | `Main`, `PatientService`, `Doctor`, … |
| **Linking — Verify** | Bytecode sanity/safety checks | Runs before any `Main` code executes |
| **Linking — Prepare** | Allocates static fields with default values | `INSTANCE` fields in repository impls, `APPOINTMENT_IDS` in `IdGenerator` |
| **Linking — Resolve** | Symbolic references become real references (often lazily) | First call to `DoctorService.createDoctor(...)` |
| **Initializing** | Runs `<clinit>`: static initializers, in order | Eager singletons are constructed (`new DoctorRepositoryImpl()`, …) |

### The three built-in class loaders

```text
Bootstrap Class Loader (native code, no .class files)
    └── Platform Class Loader  (JDK platform classes, e.g. java.util, java.time)
          └── Application Class Loader  (your -cp out classes)
```

- **Bootstrap** loads the JDK core classes that have no classloader of their own.
- **Platform** loads standard-library modules (`java.lang`, `java.util`, `java.time`, …).
- **Application** loads MediTrack’s classes from `out/` (what `-cp out` sets).

**Parent-delegation:** a loader always asks its parent first. This prevents a
user class named like a JDK class from hijacking the runtime, and guarantees
there is only ever **one** `java.lang.String`.

**Why it matters here:** the repository singletons in `repository/impls/` are
loaded once per JVM by the application class loader — that single shared
instance is what “singleton” means in practice for this app.

---

## 3 · Runtime Data Areas — where everything lives

```mermaid
flowchart TB
    subgraph HEAP["Heap (shared, GC-managed)"]
        OBJ["Objects & arrays:<br/>Patient, Doctor, Appointment,<br/>Slot, HashMap entries"]
        CLS["Class objects + static fields<br/>(via Method Area metadata)"]
    end
    subgraph STACK["JVM Stack (one per thread)"]
        F1["main() frame<br/>local variables, operand stack"]
        F2["bookAppointment() frame"]
        F3["isDoctorAvailable() frame"]
    end
    subgraph META["Metaspace (Method Area)"]
        M1["Per-class metadata:<br/>Main, DoctorService, Appointment…<br/>constant pools, method bytecode"]
    end
    PC["PC Register<br/>(per thread: next instruction)"]
    NS["Native Method Stack<br/>(native/JNI calls, if any)"]
    HEAP --- CLS
    META -.->|"describes classes whose<br/>instances live on heap"| HEAP
```

### Heap

All MediTrack objects live here: every `Patient`, `Doctor`, `Department`,
`Appointment`, `Slot`, the `HashMap`/`ArrayList` instances inside repositories,
strings, etc. The garbage collector reclaims objects that are no longer
reachable (see the deletion caveat in [Design decisions](Design_Decisions.md)).

### JVM Stack + PC Register

Each thread gets its own stack of **frames**, one per method call:

```text
main thread stack (top → bottom)
┌─────────────────────────────┐
│ isClashing(...)             │  ← currently executing; PC points here
├─────────────────────────────┤
│ isDoctorAvailable(...)      │
├─────────────────────────────┤
│ bookAppointment(...)        │
├─────────────────────────────┤
│ bookAppointmentForPatient() │   (Main)
├─────────────────────────────┤
│ main(...)                   │
└─────────────────────────────┘
```

- Local variables (`patientId`, `startTime`, `doctorAppointments`, …) live in frames.
- The **PC register** (one per thread) holds the address of the next instruction
  for that thread; it is why each call can resume exactly where it left off
  after a nested call returns.
- Deep recursion would overflow this stack (`StackOverflowError`) — MediTrack’s
  call chains are shallow (menu → service → repository), so this is not a concern.

### Method Area (Metaspace)

Per-class information: bytecode, constant pool (`"Slot booked successfully…"`),
field/method metadata, and the class’s static fields. On modern JDKs this lives
in **Metaspace** (native memory), not on the heap — but conceptually it is the
“Method Area” from the specification.

### Static vs instance, in JVM terms

| | Lives in | MediTrack example |
|---|---|---|
| **Static fields** | Method Area / Metaspace (one copy per class) | `DoctorRepositoryImpl.INSTANCE`, `IdGenerator.APPOINTMENT_IDS` |
| **Instance fields** | Heap (one copy per object) | `Doctor.departmentId`, `Appointment.patientId` |
| **Local variables** | JVM Stack frame | `startTime` inside `bookAppointment(...)` |
| **Static methods / constants** | Method Area metadata + inlined where safe | `IdGenerator.nextAppointmentId()`, `DateUtil.APPOINTMENT_SLOT_FORMAT` |

---

## 4 · Execution Engine — interpreter, then JIT

```mermaid
flowchart LR
    BC["Bytecode<br/>(.class files)"] --> INT["Interpreter<br/>executes immediately,<br/>profiles hot loops"]
    INT --> CNT{"Hot code?<br/>(counters trip)"}
    CNT -- No --> INT
    CNT -- Yes --> JIT["JIT Compiler<br/>(C1/C2 tiered compilation)"]
    JIT --> NAT["Optimised native machine code<br/>executed directly by the CPU"]
    NAT --> GC["GC: unreachable heap<br/>objects are reclaimed"]
    INT --> GC
```

1. **Interpreter first.** Bytecode runs immediately — fast start-up, no waiting
   for compilation. It also *profiles*: which branches/loops are taken often.
2. **JIT compilation when hot.** Frequently executed methods are handed to the
   Just-In-Time compiler, which emits optimised **native machine code** for
   this exact CPU (inlining, escape analysis, loop unrolling…).
3. **Tiered compilation** (modern default): profile → C1 (quick, moderately
   optimised) → C2 (fully optimised) as code stays hot.
4. **Deoptimisation** is possible if assumptions break (e.g. a new subclass
   appears); the JVM can fall back to the interpreter for that method.

MediTrack is a short-lived console app, so most code runs interpreted/C1 —
the JIT explanation still matters for long-running servers built this way,
and it is what the rubric asks you to describe.

---

## 5 · JIT Compiler vs Interpreter — side by side

| Aspect | Interpreter | JIT Compiler |
|---|---|---|
| Output | Executes bytecode directly | Compiles bytecode → native machine code |
| Start-up | Fast (no compile delay) | Compile cost paid up front |
| Peak speed | Slower per instruction | Much faster once compiled |
| Portability | Fully portable | Native code is **per-CPU/OS** (that's fine — compilation happens on the target machine) |
| Profiling | Collects hot-spot data | Consumes those profiles to optimise |
| MediTrack feel | Menus respond instantly | Long loops (e.g. overlap checks over many bookings) would speed up |

```text
Bytecode ── interpreter ──► correct results, slower
    │
    └── hot? ──yes──► JIT ──► native code ──► same results, faster
```

---

## 6 · “Write Once, Run Anywhere” (WORA)

```mermaid
flowchart TB
    SRC["MediTrack .java"] --> BC["javac → .class bytecode<br/>(identical everywhere)"]
    BC --> W["Windows JVM"]
    BC --> L["Linux JVM"]
    BC --> M["macOS JVM"]
    W --> R1["Same menu, same behaviour"]
    L --> R1
    M --> R1
```

- The **bytecode is identical** on every platform; only the JVM binary differs
  per OS/CPU. You ship `.class` files (or a jar of them), not recompiled binaries.
- Caveats: line endings, file paths and default encodings can differ — MediTrack
  avoids file I/O for now, so its console behaviour is effectively identical everywhere.
- Verify it yourself: compile once, copy `out/` to another machine with a JDK,
  run `java -cp out com.airtribe.meditrack.Main` — no recompilation needed.

---

## 7 · Putting it together — one booking, end to end

```mermaid
sequenceDiagram
    participant CPU
    participant Stack as JVM Stack
    participant Heap
    participant Meta as Metaspace
    CPU->>Stack: push main() frame
    CPU->>Heap: new PatientService, repositories (singletons)
    CPU->>Stack: push bookAppointment() frame (PC saved per call)
    CPU->>Heap: new Slot, new Appointment
    CPU->>Meta: IdGenerator (static AtomicLong ids)
    CPU->>Heap: AppointmentRepositoryImpl map.put(id, appointment)
    CPU->>Stack: frames pop on return; locals become unreachable
    Note over Heap: GC later reclaims unreachable objects<br/>(never the singleton stores while the app runs)
```

---

## 8 · Quick glossary

| Term | One-line meaning |
|---|---|
| **Bytecode** | Platform-neutral instructions inside `.class` files |
| **Class Loader** | Finds, loads, links and initializes classes (parent delegation) |
| **Heap** | Shared GC-managed area for all objects/arrays |
| **Stack / PC register** | Per-thread call frames + next-instruction pointer |
| **Method Area / Metaspace** | Per-class metadata and static fields |
| **Interpreter** | Runs bytecode immediately; good start-up |
| **JIT** | Compiles hot bytecode to fast native code at runtime |
| **GC** | Reclaims unreachable heap objects automatically |
| **WORA** | Same bytecode runs on any JVM — “write once, run anywhere” |
