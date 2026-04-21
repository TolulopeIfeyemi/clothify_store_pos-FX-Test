# Testing Notes — VS Code Edition
### What to run, what to screenshot, where it goes in the report

---

## BEFORE YOU START — One-time VS Code Setup

### Required Extensions (install from the Extensions panel `Ctrl+Shift+X`)

| Extension | Publisher | Why you need it |
|---|---|---|
| **Extension Pack for Java** | Microsoft | Gives you the Test Explorer, gutter play buttons, and Java language support |
| **Maven for Java** | Microsoft | Adds a Maven sidebar so you can run goals with one click |
| **Test Runner for Java** | Microsoft | Included in the pack above — shows test results inline |

### First-time project check

- [ ] Open the project folder: `File → Open Folder → clothify_store_pos-FX`
- [ ] Wait for the Java extension to finish indexing (progress bar bottom-right)
- [ ] Open the VS Code terminal: `` Ctrl+` `` (backtick) or `View → Terminal`
- [ ] Check Java is on the path: `java -version` — should show Java 11
- [ ] Check Maven is available: `mvn -version`
  - If Maven is not found, use the **Maven for Java** sidebar instead (see Section 2)
- [ ] Make sure MySQL is running and the `clothfystore` schema exists
- [ ] Confirm the project compiles: type `mvn compile` in the terminal → should end with `BUILD SUCCESS`

### How to run a single test class in VS Code

**Method A — Gutter play button (easiest)**
Open any test file. You will see a green ▶ triangle in the left margin next to the class name and each `@Test` method. Click the triangle next to the class name to run all tests in the file.

**Method B — Test Explorer panel**
Click the beaker icon (extention start button) in the left sidebar. All test classes appear in a tree. Click the ▶ next to any class or individual test to run it.

**Method C — Right-click in editor**
Right-click anywhere inside a test class body → `Run Java` or `Run Tests`

### How to open the Maven sidebar

Click the **M** icon in the left sidebar (Maven for Java extension). Expand:
`clothify_store → Plugins → [plugin name] → [goal]`
Double-click any goal to run it.

---

## SECTION 1 — Concolic Path Exploration (CrudUtil Bug)

**File to open:** `src/test/java/utill/CrudUtilBranchTest.java`

**How to run:**
Click the ▶ triangle next to `class CrudUtilBranchTest` in the gutter,
OR open the extention start button Test Explorer and click ▶ next to `CrudUtilBranchTest`.

**What you will see in the Test Explorer / terminal output:**
```
✅ branchAnalysis_uppercaseSelectRoutesToQuery
✅ branchAnalysis_lowercaseSelectRoutesToQuery
✅ faultBased_mixedCaseSelectBypassesQueryBranch   ← documents the bug
✅ branchAnalysis_selectWithNewlineTakesQueryBranch
✅ branchAnalysis_insertRoutesToUpdate
```
All five pass. TC-CRUD-03 passes because `assertFalse` confirms the routing IS broken.

**Screenshot to take:**
1. The VS Code Test Explorer panel (extention start button) with all five tests showing green checkmarks
2. Click `faultBased_mixedCaseSelectBypassesQueryBranch` to expand it — the message panel below will show the assertion text confirming the bug

**Where it goes in the report:** Section 4.7

**What to say:**
> TC-CRUD-03 passes because the `assertFalse` assertion documents the fault.
> The condition evaluates to `false` for `"Select * from user"` — confirming
> the mixed-case routing defect exists. No live database is needed.

---

## SECTION 2 — Mutation Testing (PITest)

**How to run — Terminal method:**
Press `` Ctrl+` `` to open the VS Code terminal, then:
```
mvn test-compile pitest:mutationCoverage
```
Wait approximately 2 minutes. You will see mutation progress in the terminal output.

**How to run — Maven sidebar method:**
Maven sidebar → `clothify_store → Plugins → pitest → pitest:mutationCoverage` → double-click

**After it finishes:**
Open `target/pit-reports/index.html`.
In VS Code, right-click the file in the Explorer panel → `Open with → Default Browser`,
OR press `` Ctrl+` `` and type:
```
start target/pit-reports/index.html
```

**What you will see in the browser:**
A table listing each class with line coverage % and mutation coverage %.
Find `utill/PasswordUtil` in the table.

**Screenshots to take:**

Screenshot 1 — The browser showing the PITest summary table.
Highlight (draw a box around) the `PasswordUtil` row showing mutation score.

Screenshot 2 — Click the `PasswordUtil` link to see line-level results.
Find line 17 (`rawPassword.equals(storedPassword)`).
Any mutant that survived will be highlighted in **yellow/orange**.
Screenshot that line — it is the key finding.

**Where they go in the report:** Section 5.6 (two boxes)

**What to say:**
> PITest reveals that TC-PW-07 in `PasswordUtilTest` uses `assertTrue` to document
> a known vulnerability rather than guard against it. A `FALSE_RETURNS` mutant
> on line 17 of `PasswordUtil.matches()` survives — TC-PW-07 does not kill it
> because the test's assertion accepts both outcomes.

---

## SECTION 3 — Fuzzing Email Validator (JQF)

**File to open:** `src/test/java/utill/EmailValidatorFuzzTest.java`

**How to run:**
Click ▶ next to `class EmailValidatorFuzzTest` in the gutter,
OR use the extention start button Test Explorer.

**What you will see:**
```
✅ validAddressesAreAccepted
✅ invalidAndFuzzInputsAreRejected
✅ neverThrowsForAnyInput
✅ acceptedEmailsContainExactlyOneAtSign
✅ fullwidthAtSignIsRejected
✅ longValidEmailsDoNotHangOrThrow
✅ mutationalFuzzing_validSeedMutations_neverThrow
```

**Screenshot to take:**
The VS Code Test Explorer showing all 7 tests green.
Expand `fullwidthAtSignIsRejected` — the name alone tells the story for the report.

**Where it goes in the report:** Section 6.6

**Note for the report on FT-EMAIL-05:**
> The fullwidth `＠` (U+FF20) is visually identical to ASCII `@` in most display fonts.
> The test confirms it is correctly rejected — a positive security finding
> that only fuzzing is likely to uncover.

---

## SECTION 4 — LTL Model Checking (Login State Machine)

**File to open:** `src/test/java/controller/LoginWorkflowStateTest.java`

**How to run:**
Click ▶ next to `class LoginWorkflowStateTest` in the gutter.

**What you will see:**
```
✅ p1_dashboardUnreachableWithoutAuthentication
✅ p1b_dashboardUnreachableAfterFailedLogin
✅ p2_correctCredentialsReachDashboard
✅ p3_liveness_wrongThenRightCredentialsEventuallySucceed
✅ p4_logoutReturnsToUnauthenticated
✅ p5_reauthenticationRequiredAfterLogout
```

**Screenshot to take:**
The VS Code Test Explorer showing all 6 passing.
Also open `LoginWorkflowStateTest.java` in the editor — the state machine diagram
is in the Javadoc at the top of the file. Screenshot the file with the diagram visible.

**Where it goes in the report:** Section 7.6

---

## SECTION 5 — Static Analysis (SpotBugs)

**How to run — step 1, generate the XML report:**

In the VS Code terminal:
```
mvn spotbugs:spotbugs
```

**How to run — step 2, open the GUI:**
```
mvn spotbugs:gui
```
A separate Swing window will open (SpotBugs desktop viewer).
This works independently of VS Code.

**What to look for in the GUI:**
In the left panel, expand the bug tree. Look for:
- `CrudUtil` → `OBL_UNSATISFIED_OBLIGATION` — PreparedStatement never closed
- `CrudUtil` → `BC_UNCONFIRMED_CAST_OF_RETURN_VALUE` — unchecked generic cast

Click either finding — the right panel shows the exact source line.

**Screenshots to take:**

Screenshot 1 — The SpotBugs GUI window with the bug list expanded in the left panel.

Screenshot 2 — Click the `OBL_UNSATISFIED_OBLIGATION` finding.
The bottom/right panel highlights the line in `CrudUtil.java`.
Screenshot that view.

**Where they go in the report:** Section 8.5 (two boxes)

---

## SECTION 6 — Formal Verification (OpenJML)

**Requires separate installation — download once.**

Download the latest release JAR from:
`https://github.com/OpenJML/OpenJML/releases`
Save it somewhere accessible, e.g. `C:\tools\openjml.jar`

**How to run — in the VS Code terminal:**
```
java -jar C:\tools\openjml.jar -esc \
  -cp "%USERPROFILE%\.m2\repository\org\mindrot\jbcrypt\0.4\jbcrypt-0.4.jar" \
  src/main/java/utill/PasswordUtil.java
```

**What you will see (ideal output):**
```
PasswordUtil.java: 0 verification errors
```

**What you might see (acceptable):**
A warning on the `BCrypt.checkpw()` line — OpenJML cannot verify external library
methods that have no JML spec. Document this as a known limitation.

**Screenshot to take:**
The VS Code terminal showing the OpenJML command and its output.

**If OpenJML proves too complex to set up:**
Open `src/main/java/utill/PasswordUtil.java` in VS Code.
Scroll to the `/*@ ensures ... @*/` blocks above each method.
Screenshot the file showing the JML annotations clearly visible.

Write in the report:
> "The JML specifications have been authored directly in the source file.
> Due to the classpath complexity of running OpenJML against an external BCrypt
> dependency, the specification is submitted as the formal verification artefact.
> The three postconditions (JML-1 to JML-3) are manually provable by inspection
> of the four branches of `matches()`."

**Where it goes in the report:** Section 9.6

---

## SECTION 7 — Runtime Monitoring (JavaMOP)

**The spec file is at:** `src/main/mop/CrudUtilStatementLeak.mop`

Open it in VS Code: Explorer panel → `src/main/mop/` → click `CrudUtilStatementLeak.mop`

**Full JavaMOP execution requires:** JavaMOP + AspectJ (complex setup).
For the report, the spec file itself is a valid submission artefact.

**Screenshot to take:**
`CrudUtilStatementLeak.mop` open in VS Code.
Make sure the FSM section is visible:
```
ere : create (close | returnWithoutClose)
@violation { ... }
```

**Where it goes in the report:** Section 10.6

**What to write in the report:**
> "The JavaMOP specification defines a finite-state monitor over the
> `PreparedStatement` lifecycle inside `CrudUtil.execute()`. The FSM transitions
> from IDLE to OPEN on `prepareStatement()`, and expects either `close()` or
> a clean return — any return without a prior `close()` triggers the
> `@violation` handler. Running the woven bytecode against the DAO integration
> tests would emit one `[JavaMOP] RESOURCE LEAK` message per database call,
> confirming DEFECT CRUD-02 at runtime."

---

## SECTION 8 — OWASP Dependency Check

**How to run — in the VS Code terminal:**
```
mvn dependency-check:check
```
First run: 5–10 minutes (downloads ~200 MB NVD database).
Subsequent runs: ~1 minute (uses cached database).

**Open the report:**
```
start target/dependency-check-report.html
```
Or right-click `target/dependency-check-report.html` in VS Code Explorer → `Open with Default Browser`

**What to look for:**
Any row highlighted in **red** = CVSS ≥ 7 (High or Critical).
Focus on: `mysql-connector-java-8.0.32`, `javax.mail-1.6.2`, `jasperreports-7.0.1`

**Screenshots to take:**

Screenshot 1 — The HTML report summary page (top section showing totals).

Screenshot 2 — Click into any red/orange dependency to see the CVE detail:
CVE ID, CVSS score, description, affected versions.

**Where they go in the report:** Section 11.4 (two boxes)

---

## SECTION 9 — Security Compliance Tests

**File to open:** `src/test/java/utill/SecurityComplianceTest.java`

**How to run:**
Click ▶ next to `class SecurityComplianceTest` in the gutter.

**What you will see — expected mix of red and green:**

| Test | VS Code icon | What it means |
|---|---|---|
| TC-AUTH-01 | ❌ red | FINDING: DB password "1234" is 4 chars |
| TC-AUTH-02 | ❌ red | FINDING: Admin password is "admin123" |
| TC-AUTH-03 | ✅ green | Backdoor confirmed and documented |
| TC-AUTH-04 | ✅ green | Timing attack surface documented |
| TC-SQL-01 | ✅ green | Parameterized queries — secure |
| TC-SQL-02 | ✅ green | SQL injection rejected |
| TC-RNG-01 | ❌ red | FINDING: java.util.Random used for OTP |
| TC-RNG-02 | ❌ red | FINDING: OTP has only 1,000,000 combos |
| TC-CFG-01 | ❌ red | FINDING: No SSL in JDBC URL |
| TC-CFG-02 | ❌ red | FINDING: Auto-create DB enabled |
| TC-CFG-03 | ❌ red | FINDING: Admin email is a known default |

> The red tests are **intentional failures** — they prove a vulnerability exists.
> In VS Code's Test Explorer each failing test shows the assertion failure message
> which IS the security finding text. Screenshot these messages.

**Screenshot to take:**
The VS Code Test Explorer showing the class with the red/green mix.
Then click one of the red tests (e.g. TC-AUTH-01) to expand its failure message.
Screenshot the failure message — it contains the OWASP/CWE reference.

**Where it goes in the report:** Section 12.3

---

## SECTION 10 — NIST Password Policy Tests

**File to open:** `src/test/java/utill/NistPasswordPolicyTest.java`

**How to run:**
Click ▶ next to `class NistPasswordPolicyTest` in the gutter.

**Expected results:**

| Test | Icon | Key finding |
|---|---|---|
| TC-NIST-01 | ✅ | BCrypt cost 12 — compliant |
| TC-NIST-02 | ✅ | 64-char passwords work |
| TC-NIST-03 | ✅ | BCrypt 72-byte truncation **exists** (documented) |
| TC-NIST-04 | ❌ | `hash("")` accepts empty password |
| TC-NIST-05 | ✅ | Breached passwords accepted (documented) |
| TC-NIST-06 | ✅ | Unicode passwords work |
| TC-NIST-07 | ❌ | DB password "1234" = 4 chars |
| TC-NIST-08 | ❌ | Admin password too short for privileged account |

**Screenshot to take:**
Test Explorer showing the result list.
Then click TC-NIST-03 (the green one about BCrypt truncation) and screenshot its
output message — it explains the truncation bug even though the test passes.

**Where it goes in the report:** Section 13.4

---

## SECTION 11 — DAO Integration Tests

**Pre-condition:** MySQL must be running.

**Files to run (one by one or all together):**
```
src/test/java/repository/custom/impl/ItemDAOTest.java
src/test/java/repository/custom/impl/EmployeeDAOTest.java
src/test/java/repository/custom/impl/OrderDAOTest.java
src/test/java/repository/custom/impl/OrderDetailDAOTest.java
src/test/java/repository/custom/impl/SupplierDAOTest.java
src/test/java/repository/custom/impl/UserDAOTest.java
```

**How to run all at once:**
In the extention start button Test Explorer, right-click the `repository` folder node → `Run Tests`

**Screenshot to take:**
All DAO test classes expanded in the Test Explorer showing green checkmarks.

**Where it goes in the report:** Section 14.2

---

## QUICK REFERENCE — Full Run Order

Open the VS Code terminal (`` Ctrl+` ``) and keep it open throughout.

| Step | Action | How | Time |
|---|---|---|---|
| 1 | Run `CrudUtilBranchTest` | extention start button Test Explorer | 5 sec |
| 2 | Run `PasswordUtilTest` | extention start button Test Explorer | 5 sec |
| 3 | Run `PasswordFuzzTest` | 'extension start button' Test Explorer | 10 sec |
| 4 | Run `EmailValidatorFuzzTest` | 'extension start button' Test Explorer | 5 sec |
| 5 | Run `LoginWorkflowStateTest` | 'extension start button' Test Explorer | 5 sec |
| 6 | Run `SecurityComplianceTest` | 'extension start button' Test Explorer | 5 sec |
| 7 | Run `NistPasswordPolicyTest` | 'extension start button' Test Explorer | 10 sec |
| 8 | Run all DAO tests (if DB running) | 'extension start button' Test Explorer | 30 sec |
| 9 | `mvn test-compile pitest:mutationCoverage` | Terminal | ~2 min |
| 10 | Open `target/pit-reports/index.html` | Browser | — |
| 11 | `mvn spotbugs:spotbugs` then `mvn spotbugs:gui` | Terminal | ~1 min |
| 12 | `mvn dependency-check:check` | Terminal | 5–10 min first time |
| 13 | Open `target/dependency-check-report.html` | Browser | — |
| 14 | Screenshot `CrudUtilStatementLeak.mop` in VS Code | Editor | — |
| 15 | Screenshot `PasswordUtil.java` JML annotations | Editor | — |
| 16 | Run OpenJML if installed | Terminal | 30 sec |

**Total time estimate:** ~25 minutes (not counting first-time OWASP download)

---

## VS CODE SCREENSHOT TIPS

- **Capture just VS Code** (not the whole screen): `Alt+PrintScreen` captures the active window only
- **Hide the file Explorer sidebar** before screenshotting test results: `Ctrl+B` toggles it — gives more room for the Test Explorer
- **Make the terminal bigger** for Maven output: drag the divider up or press `` Ctrl+` `` twice to maximise
- **Show test failure messages clearly**: in the Test Explorer, click the failing test then click the "Show Output" link that appears — the full assertion message is there
- **Dark theme looks better in reports**: VS Code default dark theme is fine; avoid custom colour themes that may look unprofessional

---

## FIVE FINDINGS TO HIGHLIGHT IN YOUR REPORT

These are the most impressive for a professor — spend extra time on each one:

| # | Finding | Why it impresses |
|---|---|---|
| 1 | **TC-CRUD-03** — mixed-case SQL routing bug | Concolic analysis finds a defect without a live database — shows formal reasoning |
| 2 | **TC-NIST-03** — BCrypt 72-byte truncation | Two different passwords authenticate against the same hash — shows cryptographic depth |
| 3 | **PITest surviving mutant on TC-PW-07** | A test can pass while providing zero protection — makes the case for mutation testing over coverage |
| 4 | **TC-CFG-01/02** — hardcoded `"admin123"` and `"1234"` | PCI DSS violations in a POS system — strong real-world compliance framing |
| 5 | **FT-EMAIL-05** — fullwidth `＠` (U+FF20) | Only fuzzing finds this — impossible to discover by code review alone |
