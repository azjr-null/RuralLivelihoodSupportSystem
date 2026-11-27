# Rural Livelihood Support Management System

A modular Java desktop application for registering rural beneficiaries, checking their eligibility for livelihood schemes with lambda-based rules, and allocating limited scheme slots safely when several field officers work at the same time.

**Course:** Object Oriented Techniques using Java (CCSE0355) - B.Tech AIML, NIET Greater Noida
**Faculty:** Mr. Faizan Ahmad | **SDG:** 3 (Good Health & Well-being)

**Team:** Shrijan Yadav (Team Leader), Trishir Agarwal, Vishwesh Singh Visen, Suyash Singh, Syed Azzaman Abbas Rizvi

## Requirements
- JDK 17 or newer (`javac -version` should work)
- No external libraries - only the Java standard library (Swing, java.net, java.io, java.util.concurrent)

## Build and run

**Windows**
```
build.bat
run.bat              (launches the Swing GUI)
run.bat --demo       (runs the 8 test cases in the console)
run.bat --server     (starts only the report server on port 5050)
```

**Linux / macOS**
```
./build.sh
./run.sh             # GUI
./run.sh --demo      # console test cases
./run.sh --server    # report server
```

**Manual**
```
javac -d out $(find src -name "*.java")
java -ea -cp out rlsms.Main
```

Data is saved automatically to a `data/` folder (CSV files) next to where you run the program.

## Syllabus concepts and where they live

| Module | Concept | Where |
|---|---|---|
| 1 | Classes, encapsulation, interface, abstract class | `rlsms.model` (`Beneficiary`, `SupportRecord`, `LivelihoodScheme`, `Allocatable`) |
| 2 | Inheritance, polymorphism, overloading, arrays, jagged array, lambdas | 4 scheme subclasses, `AllocationService.find(...)`, `sortedByIncome()`, `villageEnrolmentCounts()`, `EligibilityRule` |
| 3 | Packages, custom checked exceptions, String / StringBuilder | `rlsms.exception`, `ValidationUtil`, `ReportFormatter` |
| 4 | Threads, `synchronized`, daemon thread, I/O streams, TCP sockets | `OfficerTask`, `ConcurrencyDemo`, `AllocationService.allocateScheme`, `FileStorageUtil`, `CentralReportServer`, `ReportClient` |
| 5 | Generics, Collections, enums, Swing GUI | `Repository<T extends Identifiable>`, `IncomeCategory`, `SchemeStatus`, `RuralLivelihoodAppGUI` |

## Project structure
```
src/rlsms/
  Main.java, TestRunner.java
  model/      Beneficiary, LivelihoodScheme (abstract), SkillDevelopmentScheme, SHGLinkageScheme,
              MicroCreditScheme, EmploymentScheme, SupportRecord, Allocatable, Identifiable,
              IncomeCategory (enum), SchemeStatus (enum)
  exception/  InvalidBeneficiaryDataException, DuplicateBeneficiaryException, SchemeNotEligibleException
  util/       ValidationUtil, FileStorageUtil, ReportFormatter, Snapshot
  service/    Repository<T>, EligibilityRule, AllocationService, OfficerTask, ConcurrencyDemo
  net/        CentralReportServer, ReportClient
  ui/         RuralLivelihoodAppGUI
```

## Class diagram
```mermaid
classDiagram
    class Identifiable { <<interface>> +getId() String }
    class Allocatable { <<interface>> +isEligible(Beneficiary) boolean +allocateSlot() void }
    class LivelihoodScheme { <<abstract>> -schemeId -schemeName -maxSlots -availableSlots -grantAmount +calculateSupportAmount(Beneficiary)* double +buildRule()* EligibilityRule }
    class SkillDevelopmentScheme
    class SHGLinkageScheme
    class MicroCreditScheme
    class EmploymentScheme
    class Beneficiary { -beneficiaryId -name -village -age -annualIncome -incomeCategory -phone }
    class SupportRecord { -recordId -beneficiaryId -schemeId -amountDisbursed -status -date }
    class Repository~T~ { +add() +get() +update() +remove() +filter() }
    class AllocationService { +registerBeneficiary() +allocateScheme() synchronized }
    Identifiable <|.. Beneficiary
    Identifiable <|.. SupportRecord
    Identifiable <|.. LivelihoodScheme
    Allocatable <|.. LivelihoodScheme
    LivelihoodScheme <|-- SkillDevelopmentScheme
    LivelihoodScheme <|-- SHGLinkageScheme
    LivelihoodScheme <|-- MicroCreditScheme
    LivelihoodScheme <|-- EmploymentScheme
    AllocationService o-- Repository
    SupportRecord ..> Beneficiary
    SupportRecord ..> LivelihoodScheme
```

## Eligibility rules (implemented as lambdas)
| Scheme | Rule |
|---|---|
| Skill Development | BPL or AAY, age 18-45 |
| SHG Linkage | income up to Rs 1,50,000, age 18-65 |
| Micro-Credit | income up to Rs 1,00,000, age 18-60 |
| Employment | BPL or AAY, age 18-60 |

Income category: AAY up to Rs 30,000, BPL up to Rs 1,00,000, otherwise APL.

## Test cases
`run.bat --demo` (or `./run.sh --demo`) executes:

| ID | Feature | Expected |
|---|---|---|
| TC-01 | Registration + String normalization | `" ramesh kumar "` becomes `Ramesh Kumar`, ID `BEN-DAD-001` |
| TC-02 | Invalid input | `InvalidBeneficiaryDataException` |
| TC-03 | Duplicate registration | `DuplicateBeneficiaryException`, original kept |
| TC-04 | Lambda eligibility + polymorphism | BPL approved, APL rejected |
| TC-05 | 10 threads, 3 slots | exactly 3 granted, 7 rejected, 0 slots left |
| TC-06 | CSV + binary persistence | all records restored identically |
| TC-07 | TCP report sync (port 5050) | `ACK: REPORT RECEIVED` |
| TC-08 | Village filter + report | Iterator filtering and formatted report |

## Using the GUI
1. **Beneficiary Registration** - fill the form and click *Register*. Bad or duplicate data shows an error dialog.
2. **Scheme Allocation & Concurrency Demo** - pick a beneficiary and scheme, click *Allocate*. Use the demo buttons to compare *UNSYNCHRONIZED* (race condition) with *SYNCHRONIZED* (correct).
3. **Reports & Sync** - filter by village, save/reload CSV, click *Start local server* and then *Send report (TCP)*.
