package rlsms.util;

import rlsms.model.*;
import rlsms.service.AllocationService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

/** Builds human-readable reports with StringBuilder. */
public final class ReportFormatter {
    private ReportFormatter() { }

    public static String summaryLine(AllocationService s) {
        double total = 0;
        for (SupportRecord r : s.getRecords()) total += r.getAmountDisbursed();
        return String.format("Beneficiaries: %d | Schemes: %d | Allocations: %d | Total support: Rs %,.2f",
                s.getBeneficiaries().size(), s.getSchemes().size(), s.getRecords().size(), total);
    }

    /** Full report; villageFilter null or "All" = whole system. */
    public static String formatReport(AllocationService s, String villageFilter) {
        StringBuilder sb = new StringBuilder();
        String filter = (villageFilter == null || villageFilter.equalsIgnoreCase("All")) ? "All villages" : villageFilter;
        sb.append("==== RURAL LIVELIHOOD SUPPORT - ALLOCATION REPORT ====\n");
        sb.append("Generated : ").append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"))).append('\n');
        sb.append("Filter    : ").append(filter).append('\n');
        sb.append(summaryLine(s)).append("\n\n");

        sb.append("-- Scheme slots --\n");
        for (LivelihoodScheme sc : s.getSchemes()) sb.append("  ").append(sc.getSchemeSummary()).append('\n');

        sb.append("\n-- Allocations --\n");
        List<SupportRecord> recs = s.recordsForVillage(villageFilter);
        if (recs.isEmpty()) sb.append("  (none)\n");
        for (SupportRecord r : recs) {
            Beneficiary b = s.find(r.getBeneficiaryId());
            sb.append(String.format("  %s  %-12s %-18s -> %-8s Rs %,10.2f  %s  %s%n", r.getId(), r.getBeneficiaryId(),
                    b == null ? "?" : b.getName(), r.getSchemeId(), r.getAmountDisbursed(), r.getStatus(), r.getDate()));
        }

        sb.append("\n-- Village-wise enrolment counts (jagged array) --\n");
        List<String> villages = s.getVillages();
        int[][] m = s.villageEnrolmentCounts();
        for (int i = 0; i < m.length; i++) {
            sb.append("  ").append(villages.get(i)).append(": ").append(Arrays.toString(m[i])).append('\n');
        }
        return sb.toString();
    }
}
