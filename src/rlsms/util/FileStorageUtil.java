package rlsms.util;

import rlsms.model.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** CSV persistence (BufferedWriter/BufferedReader) and binary snapshots (Object streams), all with try-with-resources. */
public final class FileStorageUtil {
    public static final String BENEFICIARIES_CSV = "beneficiaries.csv";
    public static final String SCHEMES_CSV = "schemes.csv";
    public static final String RECORDS_CSV = "records.csv";
    public static final String SNAPSHOT_FILE = "snapshot.bin";

    private FileStorageUtil() { }

    // ---------- CSV: save ----------
    public static void saveBeneficiaries(List<Beneficiary> list, Path dir) throws IOException {
        Files.createDirectories(dir);
        try (BufferedWriter w = Files.newBufferedWriter(dir.resolve(BENEFICIARIES_CSV), StandardCharsets.UTF_8)) {
            w.write("id,name,village,age,annualIncome,category,phone");
            w.newLine();
            for (Beneficiary b : list) {
                w.write(String.join(",", b.getId(), b.getName(), b.getVillage(), String.valueOf(b.getAge()),
                        String.valueOf(b.getAnnualIncome()), b.getIncomeCategory().name(), b.getPhone()));
                w.newLine();
            }
        }
    }

    public static void saveSchemes(List<LivelihoodScheme> list, Path dir) throws IOException {
        Files.createDirectories(dir);
        try (BufferedWriter w = Files.newBufferedWriter(dir.resolve(SCHEMES_CSV), StandardCharsets.UTF_8)) {
            w.write("type,id,name,maxSlots,availableSlots,grantAmount");
            w.newLine();
            for (LivelihoodScheme s : list) {
                w.write(String.join(",", s.getSchemeType(), s.getId(), s.getSchemeName(),
                        String.valueOf(s.getMaxSlots()), String.valueOf(s.getAvailableSlots()),
                        String.valueOf(s.getGrantAmount())));
                w.newLine();
            }
        }
    }

    public static void saveRecords(List<SupportRecord> list, Path dir) throws IOException {
        Files.createDirectories(dir);
        try (BufferedWriter w = Files.newBufferedWriter(dir.resolve(RECORDS_CSV), StandardCharsets.UTF_8)) {
            w.write("recordId,beneficiaryId,schemeId,amount,status,date");
            w.newLine();
            for (SupportRecord r : list) {
                w.write(String.join(",", r.getId(), r.getBeneficiaryId(), r.getSchemeId(),
                        String.valueOf(r.getAmountDisbursed()), r.getStatus().name(), r.getDate().toString()));
                w.newLine();
            }
        }
    }

    // ---------- CSV: load ----------
    public static List<Beneficiary> loadBeneficiaries(Path dir) throws IOException {
        List<Beneficiary> out = new ArrayList<>();
        Path f = dir.resolve(BENEFICIARIES_CSV);
        if (!Files.exists(f)) return out;
        try (BufferedReader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            String line = r.readLine(); // header
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split(",");
                out.add(new Beneficiary(p[0], p[1], p[2], Integer.parseInt(p[3]), Long.parseLong(p[4]),
                        IncomeCategory.valueOf(p[5]), p[6]));
            }
        }
        return out;
    }

    public static List<LivelihoodScheme> loadSchemes(Path dir) throws IOException {
        List<LivelihoodScheme> out = new ArrayList<>();
        Path f = dir.resolve(SCHEMES_CSV);
        if (!Files.exists(f)) return out;
        try (BufferedReader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            String line = r.readLine();
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split(",");
                LivelihoodScheme s = createScheme(p[0], p[1], p[2], Integer.parseInt(p[3]), Double.parseDouble(p[5]));
                s.restoreAvailableSlots(Integer.parseInt(p[4]));
                out.add(s);
            }
        }
        return out;
    }

    public static List<SupportRecord> loadRecords(Path dir) throws IOException {
        List<SupportRecord> out = new ArrayList<>();
        Path f = dir.resolve(RECORDS_CSV);
        if (!Files.exists(f)) return out;
        try (BufferedReader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
            String line = r.readLine();
            while ((line = r.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] p = line.split(",");
                out.add(new SupportRecord(p[0], p[1], p[2], Double.parseDouble(p[3]),
                        SchemeStatus.valueOf(p[4]), LocalDate.parse(p[5])));
            }
        }
        return out;
    }

    /** Factory used when reading schemes from disk. */
    public static LivelihoodScheme createScheme(String type, String id, String name, int maxSlots, double grant) {
        switch (type) {
            case "SKILL":  return new SkillDevelopmentScheme(id, name, maxSlots, grant);
            case "SHG":    return new SHGLinkageScheme(id, name, maxSlots, grant);
            case "MICRO":  return new MicroCreditScheme(id, name, maxSlots, grant);
            case "EMPLOY": return new EmploymentScheme(id, name, maxSlots, grant);
            default: throw new IllegalArgumentException("Unknown scheme type: " + type);
        }
    }

    // ---------- Binary snapshot ----------
    public static void saveSnapshot(Snapshot snapshot, Path dir) throws IOException {
        Files.createDirectories(dir);
        try (ObjectOutputStream out = new ObjectOutputStream(
                new BufferedOutputStream(Files.newOutputStream(dir.resolve(SNAPSHOT_FILE))))) {
            out.writeObject(snapshot);
        }
    }

    public static Snapshot loadSnapshot(Path dir) throws IOException, ClassNotFoundException {
        try (ObjectInputStream in = new ObjectInputStream(
                new BufferedInputStream(Files.newInputStream(dir.resolve(SNAPSHOT_FILE))))) {
            return (Snapshot) in.readObject();
        }
    }
}
