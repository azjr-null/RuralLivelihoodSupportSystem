package rlsms.service;

import rlsms.exception.*;
import rlsms.model.*;
import rlsms.util.*;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Core business logic: registration, eligibility-checked allocation (thread-safe), persistence, statistics. */
public class AllocationService {
    private final Repository<Beneficiary> beneficiaries = new Repository<>();
    private final Repository<LivelihoodScheme> schemes = new Repository<>();
    private final Repository<SupportRecord> records = new Repository<>();
    private final Set<String> villages = new HashSet<>();
    private final List<String> auditLog = Collections.synchronizedList(new ArrayList<>());
    private final AtomicInteger recordCounter = new AtomicInteger();
    private volatile String lastSummary = "";

    // ------------------------------------------------------------ registration
    public synchronized Beneficiary registerBeneficiary(String name, String village, int age, long income, String phone)
            throws InvalidBeneficiaryDataException, DuplicateBeneficiaryException {
        String outcome = "REJECTED";
        try {
            String cleanName = ValidationUtil.normalizeName(name);
            String cleanVillage = ValidationUtil.normalizeVillage(village);
            ValidationUtil.validateAge(age);
            ValidationUtil.validateIncome(income);
            String cleanPhone = ValidationUtil.validatePhone(phone);

            if (!beneficiaries.filter(b -> b.getPhone().equals(cleanPhone)).isEmpty()) {
                throw new DuplicateBeneficiaryException("A beneficiary with phone " + cleanPhone + " is already registered.");
            }
            int seq = beneficiaries.filter(b -> ValidationUtil.sameVillage(b.getVillage(), cleanVillage)).size() + 1;
            String id = ValidationUtil.generateBeneficiaryId(cleanVillage, seq);
            while (beneficiaries.contains(id)) {
                id = ValidationUtil.generateBeneficiaryId(cleanVillage, ++seq);
            }
            Beneficiary b = new Beneficiary(id, cleanName, cleanVillage, age, income,
                    IncomeCategory.fromIncome(income), cleanPhone);
            beneficiaries.add(b);
            villages.add(cleanVillage);
            outcome = "OK " + id;
            return b;
        } finally {
            audit("REGISTER " + outcome);
        }
    }

    public void addScheme(LivelihoodScheme scheme) { schemes.add(scheme); }

    /** Adds the four default schemes if no scheme exists yet. */
    public void seedDefaultSchemes() {
        if (schemes.size() > 0) return;
        addScheme(new SkillDevelopmentScheme("SCH-SKL", "Skill Development Training", 20, 30_000));
        addScheme(new SHGLinkageScheme("SCH-SHG", "SHG Linkage Fund", 15, 50_000));
        addScheme(new MicroCreditScheme("SCH-MCR", "Micro-Credit Assistance", 10, 50_000));
        addScheme(new EmploymentScheme("SCH-EMP", "Wage Employment Programme", 25, 20_000));
    }

    // ------------------------------------------------------------ allocation
    /** Thread-safe allocation: eligibility check, slot check and decrement happen atomically. */
    public synchronized SupportRecord allocateScheme(String beneficiaryId, String schemeId) throws SchemeNotEligibleException {
        String outcome = "REJECTED";
        try {
            Beneficiary b = beneficiaries.get(beneficiaryId);
            if (b == null) throw new SchemeNotEligibleException("Unknown beneficiary: " + beneficiaryId);
            LivelihoodScheme s = schemes.get(schemeId);
            if (s == null) throw new SchemeNotEligibleException("Unknown scheme: " + schemeId);
            if (!records.filter(r -> r.getBeneficiaryId().equals(beneficiaryId) && r.getSchemeId().equals(schemeId)).isEmpty()) {
                throw new SchemeNotEligibleException(b.getName() + " is already enrolled in " + schemeId + ".");
            }
            if (!s.isEligible(b)) {
                throw new SchemeNotEligibleException(b.getName() + " (" + b.getIncomeCategory() + ", income Rs "
                        + b.getAnnualIncome() + ", age " + b.getAge() + ") does not meet the rule for " + s.getSchemeName() + ".");
            }
            if (!s.hasSlots()) {
                throw new SchemeNotEligibleException("No slots left in " + s.getSchemeName() + ".");
            }
            s.allocateSlot();
            assert s.getAvailableSlots() >= 0 : "slot invariant violated";
            SupportRecord rec = newRecord(b, s);
            outcome = "OK " + rec.getId();
            return rec;
        } finally {
            audit("ALLOCATE " + beneficiaryId + " -> " + schemeId + " " + outcome);
        }
    }

    /**
     * DELIBERATELY UNSAFE version (no synchronization, widened check-then-act window).
     * Only used by ConcurrencyDemo to show the race condition that the synchronized method prevents.
     */
    public SupportRecord allocateSchemeUnsafe(String beneficiaryId, String schemeId) throws SchemeNotEligibleException {
        Beneficiary b = beneficiaries.get(beneficiaryId);
        LivelihoodScheme s = schemes.get(schemeId);
        if (b == null || s == null) throw new SchemeNotEligibleException("Unknown beneficiary or scheme");
        if (!s.isEligible(b) || !s.hasSlots()) throw new SchemeNotEligibleException("Not eligible / no slots");
        try { Thread.sleep(3); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        s.allocateSlot();
        return newRecord(b, s);
    }

    private SupportRecord newRecord(Beneficiary b, LivelihoodScheme s) {
        String id;
        do { id = String.format("REC-%04d", recordCounter.incrementAndGet()); } while (records.contains(id));
        SupportRecord rec = new SupportRecord(id, b.getId(), s.getId(), s.calculateSupportAmount(b),
                SchemeStatus.ALLOCATED, LocalDate.now());
        records.add(rec);
        return rec;
    }

    // ------------------------------------------------------------ search (overloaded)
    public Beneficiary find(String beneficiaryId) { return beneficiaries.get(beneficiaryId); }

    /** Overload: search by village and optional category (null = any). */
    public List<Beneficiary> find(String village, IncomeCategory category) {
        return beneficiaries.filter(b -> (village == null || ValidationUtil.sameVillage(b.getVillage(), village))
                && (category == null || b.getIncomeCategory() == category));
    }

    /** Array + comparator lambda: beneficiaries sorted by income, lowest first (highest need first). */
    public Beneficiary[] sortedByIncome() {
        Beneficiary[] arr = beneficiaries.findAll().toArray(new Beneficiary[0]);
        Arrays.sort(arr, Comparator.comparingLong(Beneficiary::getAnnualIncome));
        return arr;
    }

    /** Jagged array: one row per village (sorted), each row holds per-scheme enrolment counts for schemes with >=1 enrolment. */
    public int[][] villageEnrolmentCounts() {
        List<String> vs = getVillages();
        int[][] matrix = new int[vs.size()][];
        for (int i = 0; i < vs.size(); i++) {
            Map<String, Integer> perScheme = new TreeMap<>();
            for (SupportRecord r : recordsForVillage(vs.get(i))) perScheme.merge(r.getSchemeId(), 1, Integer::sum);
            matrix[i] = perScheme.values().stream().mapToInt(Integer::intValue).toArray();
        }
        return matrix;
    }

    // ------------------------------------------------------------ accessors
    public List<Beneficiary> getBeneficiaries() { return beneficiaries.findAll(); }
    public List<LivelihoodScheme> getSchemes() { return schemes.findAll(); }
    public List<SupportRecord> getRecords() { return records.findAll(); }
    public LivelihoodScheme getScheme(String id) { return schemes.get(id); }

    public synchronized List<String> getVillages() {
        List<String> list = new ArrayList<>(villages);
        Collections.sort(list);
        return list;
    }

    /** Records whose beneficiary lives in the given village (null / "All" = every record). */
    public List<SupportRecord> recordsForVillage(String village) {
        if (village == null || village.equalsIgnoreCase("All")) return records.findAll();
        return records.filter(r -> {
            Beneficiary b = beneficiaries.get(r.getBeneficiaryId());
            return b != null && ValidationUtil.sameVillage(b.getVillage(), village);
        });
    }

    public List<String> getAuditLog() { synchronized (auditLog) { return new ArrayList<>(auditLog); } }
    private void audit(String msg) { auditLog.add(msg); }

    // ------------------------------------------------------------ daemon summary thread
    public void startSummaryDaemon(long periodMillis) {
        Thread t = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                lastSummary = ReportFormatter.summaryLine(this);
                try { Thread.sleep(periodMillis); } catch (InterruptedException e) { return; }
            }
        }, "summary-daemon");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }
    public String getLastSummary() { return lastSummary; }

    // ------------------------------------------------------------ persistence
    public synchronized void saveAll(Path dir) throws IOException {
        FileStorageUtil.saveBeneficiaries(beneficiaries.findAll(), dir);
        FileStorageUtil.saveSchemes(schemes.findAll(), dir);
        FileStorageUtil.saveRecords(records.findAll(), dir);
    }

    public synchronized void loadAll(Path dir) throws IOException {
        beneficiaries.clear(); schemes.clear(); records.clear(); villages.clear();
        beneficiaries.addAll(FileStorageUtil.loadBeneficiaries(dir));
        schemes.addAll(FileStorageUtil.loadSchemes(dir));
        records.addAll(FileStorageUtil.loadRecords(dir));
        for (Beneficiary b : beneficiaries.findAll()) villages.add(b.getVillage());
        recordCounter.set(records.size());
    }

    public synchronized void saveSnapshot(Path dir) throws IOException {
        FileStorageUtil.saveSnapshot(new Snapshot(beneficiaries.findAll(), schemes.findAll(), records.findAll()), dir);
    }

    public synchronized void loadSnapshot(Path dir) throws IOException, ClassNotFoundException {
        Snapshot s = FileStorageUtil.loadSnapshot(dir);
        beneficiaries.clear(); schemes.clear(); records.clear(); villages.clear();
        beneficiaries.addAll(s.beneficiaries);
        schemes.addAll(s.schemes);
        records.addAll(s.records);
        for (Beneficiary b : beneficiaries.findAll()) villages.add(b.getVillage());
        recordCounter.set(records.size());
    }
}
