package rlsms;

import rlsms.exception.*;
import rlsms.model.*;
import rlsms.net.*;
import rlsms.service.*;
import rlsms.util.*;
import java.net.BindException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Headless runner for the 8 test cases (TC-01 .. TC-08) from the final report. Run with: java -ea -cp out rlsms.Main --demo */
public final class TestRunner {
    private static int passed, failed;

    private TestRunner() { }

    private static void result(String id, String title, boolean ok, String detail) {
        if (ok) passed++; else failed++;
        System.out.printf("%s  %-4s %-42s %s%n", ok ? "[PASS]" : "[FAIL]", id, title, detail);
    }

    private interface Check { void run() throws Exception; }

    private static void guard(String id, String title, Check c) {
        try { c.run(); } catch (Throwable t) { result(id, title, false, "unexpected: " + t); }
    }

    public static int runAll() {
        System.out.println("=== Rural Livelihood Support Management System - integrated test run ===\n");
        guard("TC-01", "Registration & String normalization", TestRunner::tc01);
        guard("TC-02", "Custom exception (invalid input)", TestRunner::tc02);
        guard("TC-03", "Duplicate prevention", TestRunner::tc03);
        guard("TC-04", "Lambda eligibility & polymorphism", TestRunner::tc04);
        guard("TC-05", "Multithreaded slot allocation", TestRunner::tc05);
        guard("TC-06", "File I/O persistence", TestRunner::tc06);
        guard("TC-07", "TCP socket report sync", TestRunner::tc07);
        guard("TC-08", "Collections filtering & report", TestRunner::tc08);
        System.out.printf("%nSummary: %d passed, %d failed%n", passed, failed);
        return failed == 0 ? 0 : 1;
    }

    private static void tc01() throws Exception {
        AllocationService s = new AllocationService();
        Beneficiary b = s.registerBeneficiary(" ramesh kumar ", "dadri", 35, 48000, "9876543210");
        boolean ok = b.getName().equals("Ramesh Kumar") && b.getVillage().equals("Dadri")
                && b.getId().equals("BEN-DAD-001") && b.getIncomeCategory() == IncomeCategory.BPL
                && s.find("BEN-DAD-001") != null;
        result("TC-01", "Registration & String normalization", ok, b.getName() + ", " + b.getVillage() + ", " + b.getId());
    }

    private static void tc02() throws Exception {
        AllocationService s = new AllocationService();
        try {
            s.registerBeneficiary("Asha Devi", "Dadri", 14, -5000, "12345");
            result("TC-02", "Custom exception (invalid input)", false, "no exception thrown");
        } catch (InvalidBeneficiaryDataException e) {
            result("TC-02", "Custom exception (invalid input)", true, e.getMessage());
        }
    }

    private static void tc03() throws Exception {
        AllocationService s = new AllocationService();
        s.registerBeneficiary("Ramesh Kumar", "Dadri", 35, 48000, "9876543210");
        try {
            s.registerBeneficiary("Ramesh K", "Dadri", 36, 48000, "9876543210");
            result("TC-03", "Duplicate prevention", false, "no exception thrown");
        } catch (DuplicateBeneficiaryException e) {
            result("TC-03", "Duplicate prevention", s.getBeneficiaries().size() == 1, e.getMessage());
        }
    }

    private static void tc04() throws Exception {
        AllocationService s = new AllocationService();
        s.seedDefaultSchemes();
        Beneficiary bpl = s.registerBeneficiary("Sita Devi", "Dadri", 34, 48000, "9876500001");
        Beneficiary apl = s.registerBeneficiary("Mohan Lal", "Dadri", 40, 250000, "9876500002");
        SupportRecord rec = s.allocateScheme(bpl.getId(), "SCH-MCR");
        boolean rejected = false;
        try { s.allocateScheme(apl.getId(), "SCH-MCR"); } catch (SchemeNotEligibleException e) { rejected = true; }
        boolean ok = rejected && rec.getAmountDisbursed() == 50_000.0;
        result("TC-04", "Lambda eligibility & polymorphism", ok,
                "BPL approved (Rs " + rec.getAmountDisbursed() + "), APL rejected = " + rejected);
    }

    private static void tc05() {
        ConcurrencyDemo.Result unsafe = ConcurrencyDemo.run(10, 3, false);
        ConcurrencyDemo.Result safe = ConcurrencyDemo.run(10, 3, true);
        System.out.println("        info: " + unsafe);
        boolean ok = safe.success == 3 && safe.rejected == 7 && safe.finalSlots == 0;
        result("TC-05", "Multithreaded slot allocation", ok, safe.success + " granted, " + safe.rejected + " rejected, slots=" + safe.finalSlots);
    }

    private static void tc06() throws Exception {
        Path dir = Files.createTempDirectory("rlsms-test");
        AllocationService s = new AllocationService();
        s.seedDefaultSchemes();
        for (int i = 0; i < 15; i++) {
            s.registerBeneficiary("Villager " + (char) ('A' + i), i % 2 == 0 ? "Dadri" : "Jewar", 25 + i, 40_000 + i * 1000, String.valueOf(9_100_000_000L + i));
        }
        List<Beneficiary> bs = s.getBeneficiaries();
        for (int i = 0; i < 8; i++) s.allocateScheme(bs.get(i).getId(), "SCH-EMP");
        s.saveAll(dir);
        s.saveSnapshot(dir);

        AllocationService t = new AllocationService();
        t.loadAll(dir);
        boolean csvOk = t.getBeneficiaries().size() == 15 && t.getRecords().size() == 8
                && t.getBeneficiaries().toString().equals(s.getBeneficiaries().toString())
                && t.getRecords().toString().equals(s.getRecords().toString())
                && t.getScheme("SCH-EMP").getAvailableSlots() == s.getScheme("SCH-EMP").getAvailableSlots();

        AllocationService u = new AllocationService();
        u.loadSnapshot(dir);
        boolean binOk = u.getBeneficiaries().size() == 15 && u.getRecords().size() == 8
                && u.getScheme("SCH-EMP").isEligible(u.getBeneficiaries().get(0)); // lambda rebuilt after deserialization
        result("TC-06", "File I/O persistence", csvOk && binOk, "CSV restored=" + csvOk + ", binary snapshot restored=" + binOk);
    }

    private static void tc07() throws Exception {
        CentralReportServer server = new CentralReportServer(CentralReportServer.DEFAULT_PORT);
        try { server.start(); }
        catch (BindException e) { server = new CentralReportServer(0); server.start(); }
        try {
            AllocationService s = new AllocationService();
            s.seedDefaultSchemes();
            String report = ReportFormatter.formatReport(s, null);
            String ack = ReportClient.send("localhost", server.getPort(), report, 3000);
            List<String> got = server.getReceivedReports();
            boolean ok = ack.equals(CentralReportServer.ACK) && got.size() == 1 && got.get(0).trim().equals(report.trim());
            result("TC-07", "TCP socket report sync", ok, "port " + server.getPort() + ", reply \"" + ack + "\"");
        } finally {
            server.stop();
        }
    }

    private static void tc08() throws Exception {
        AllocationService s = new AllocationService();
        s.seedDefaultSchemes();
        s.registerBeneficiary("Ravi Singh", "Dadri", 30, 50000, "9000000001");
        s.registerBeneficiary("Meena Devi", "Jewar", 28, 45000, "9000000002");
        s.registerBeneficiary("Kamla Bai", "Dadri", 45, 20000, "9000000003");
        s.allocateScheme("BEN-DAD-001", "SCH-EMP");
        s.allocateScheme("BEN-JEW-001", "SCH-SHG");
        List<Beneficiary> dadri = s.find("dadri", null);
        List<Beneficiary> aay = s.find("Dadri", IncomeCategory.AAY);
        String report = ReportFormatter.formatReport(s, "Dadri");
        boolean ok = dadri.size() == 2 && aay.size() == 1 && report.contains("REC-0001") && !report.contains("REC-0002");
        result("TC-08", "Collections filtering & report", ok,
                "Dadri=" + dadri.size() + ", Dadri-AAY=" + aay.size() + ", filtered report OK=" + ok);
    }
}
