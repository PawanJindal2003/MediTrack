# Setup Instructions — MediTrack

Get MediTrack compiling and running in about five minutes.  
Every step has a **“you should see”** block, and the final section lists the
screenshots to capture for the assignment rubric.

```mermaid
flowchart LR
    A["1 · Install JDK 17+"] --> B["2 · Verify java/javac"]
    B --> C["3 · Open in IntelliJ<br/>(or use terminal only)"]
    C --> D["4 · Compile with javac"]
    D --> E["5 · Run Main"]
    E --> F["6 · Run TestRunner"]
    F --> G["7 · Capture screenshots"]
```

---

## 1 · Install the JDK

MediTrack needs **Java 17 or newer** (it uses `var`-free records-free Core Java,
streams/lambdas and `java.time`; developed and verified on **JDK 25**).

### Ubuntu / Debian (the environment this repo was verified on)

```bash
sudo apt update
sudo apt install -y default-jdk
```

### macOS (Homebrew)

```bash
brew install openjdk@21
sudo ln -sfn /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk.jdk
```

### Windows

Install any JDK 17+ (for example Microsoft Build of OpenJDK, Temurin, or Amazon
Corretto) from its official site, tick “Add to PATH” during setup, then open a
**new** terminal so `PATH` is refreshed.

### IntelliJ IDEA

Use the **Community** edition (free). During first launch choose your JDK under
**File → Project Structure → SDKs** (or let IntelliJ download one via
**New Project → JDK → Download**).

> 📸 **Screenshot to capture:** the JDK download/installer screen, or the
> IntelliJ *Project Structure → SDKs* screen showing your JDK. Save it as
> [`images/01-jdk-install.png`](images/01-jdk-install.png).

---

## 2 · Verify the installation

```bash
java -version
javac -version
```

You should see something like:

```text
openjdk version "25.0.5.1" 2026-11-17
OpenJDK Runtime Environment (build 25.0.5.1+2-1-24.04.1-Ubuntu)
OpenJDK 64-Bit Server VM (build 25.0.5.1+2-1-24.04.1-Ubuntu, mixed mode, sharing)
javac 25.0.5.1
```

If either command says “not found”, the JDK is not on `PATH` yet — reopen the
terminal after installing, or fix `JAVA_HOME` (see [Troubleshooting](#-troubleshooting)).

> 📸 **Screenshot to capture:** terminal output of both commands.
> Save as [`images/02-java-version.png`](images/02-java-version.png).

---

## 3 · Open the project

### Option A — IntelliJ IDEA (recommended)

1. **File → Open** → select the `MediTrack` folder → **Trust Project**.
2. Mark `src/main/java` as a source root if IntelliJ asks
   (**File → Project Structure → Modules → Sources**).
3. There is **no Maven/Gradle build file** in this repo — that is intentional;
   everything compiles with plain `javac` (next step).

### Option B — Terminal only

You only need a terminal in the project root. No IDE required.

```bash
cd path/to/MediTrack
```

> 📸 **Screenshot to capture:** project opened in IntelliJ with the package tree
> visible (`com.airtribe.meditrack` → `entity`, `service`, …).
> Save as [`images/03-ide-project.png`](images/03-ide-project.png).

---

## 4 · Compile

From the project root (Linux/macOS):

```bash
javac -d out $(find src/main/java -name '*.java')
```

On Windows `cmd.exe` (no `find`/`$(...)`):

```powershell
Get-ChildItem -Recurse src/main/java -Filter *.java | ForEach-Object { $_.FullName } | Set-Content sources.txt
javac -d out @sources.txt
```

Windows PowerShell compiles the same way (`@sources.txt`).  
**Success = no output at all** and an `out/com/airtribe/meditrack/` folder appears.

> 📸 **Screenshot to capture:** the compile command with no errors (and,
> optionally, the `out/` folder contents).
> Save as [`images/04-compile-success.png`](images/04-compile-success.png).

---

## 5 · Run the application

```bash
java -cp out com.airtribe.meditrack.Main
```

You should see the main menu immediately. Try this 30-second tour:

1. `4` → Search → `3` List all doctors (see the 3 seeded doctors).
2. `4` → Search → `7` Search patients by name → `Patel` (seeded patient).
3. `1` → Manage patients → `7` Book appointment → patient `1`, doctor `2`,
   start `2027-01-10 10:00`, duration `1` (within **09:00–17:00** clinic hours).
4. `2` → Doctors → confirm/complete the visit, then `3` → Billing to generate a bill.
5. `0` several times to exit.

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
Enter choice:
```

Full sample outputs are in the [README](../README.md#-sample-run).

> 📸 **Screenshot to capture:** the main menu, and one booking flow
> (prompts + “Slot booked successfully…”).
> Save as [`images/05-app-main-menu.png`](images/05-app-main-menu.png) and
> [`images/06-app-booking.png`](images/06-app-booking.png).

---

## 6 · Run the manual tests

```bash
java -cp out com.airtribe.meditrack.test.TestRunner
```

Ends with:

```text
============================================
 Tests run: 80 | Passed: 80 | Failed: 0
 RESULT: ALL TESTS PASSED
============================================
```

Exit code is `0` on success and `1` if any check fails — handy in scripts.

> 📸 **Screenshot to capture:** the TestRunner summary block.
> Save as [`images/07-testrunner.png`](images/07-testrunner.png).

---

## 7 · Screenshot checklist (for the rubric)

Drop the captures into [`docs/images/`](images/) with these exact names so the
links in this guide resolve:

| # | File | What to show |
|---|---|---|
| 1 | `01-jdk-install.png` | JDK installer **or** IntelliJ SDK screen |
| 2 | `02-java-version.png` | `java -version` + `javac -version` output |
| 3 | `03-ide-project.png` | Project tree in IntelliJ (or your editor) |
| 4 | `04-compile-success.png` | Clean `javac` run |
| 5 | `05-app-main-menu.png` | MediTrack main menu |
| 6 | `06-app-booking.png` | A successful booking + viewing appointments |
| 7 | `07-testrunner.png` | TestRunner “ALL TESTS PASSED” summary |

---

## 🧯 Troubleshooting

```mermaid
flowchart TD
    A["Problem?"] --> B{"'java'/'javac'<br/>not recognised"}
    B -->|Yes| B1["Reopen terminal after install;<br/>check PATH / JAVA_HOME"]
    B -->|No| C{"Cannot find symbol /<br/>package ... does not exist"}
    C -->|Yes| C1["You compiled a single file.<br/>Compile ALL sources (step 4)"]
    C -->|No| D{"NoClassDefFoundError<br/>when running"}
    D -->|Yes| D1["Use -cp out and the fully-qualified<br/>class name: com.airtribe.meditrack.Main"]
    D -->|No| E{"Wrong / empty data"}
    E -->|"I restarted the app"| E1["Expected: storage is in-memory;<br/>seed data reloads each run"]
    E -->|"IDs look off"| E2["Use List menus to confirm current IDs"]
```

| Symptom | Fix |
|---|---|
| `java: command not found` | Install a JDK (step 1), then **open a new terminal**. |
| `error: cannot find symbol` during compile | Compile **all** sources at once (step 4), not just `Main.java`. |
| `Could not find or load main class` | Run from the project root with `java -cp out com.airtribe.meditrack.Main`. |
| Numeric input error (`NumberFormatException`) | Menus expect numbers where shown; retype the value. |
| “Doctor not available” on the first booking | Pick a different time — doctors start with no bookings, so reuse the example in step 5. |
| Data “disappeared” | Expected: stores are in-memory singletons; seed data is recreated every run. |
