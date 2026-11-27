package rlsms.model;

import java.io.Serializable;
import java.time.LocalDate;

/** Tracks one allocation (beneficiary -> scheme) and its disbursement lifecycle. */
public class SupportRecord implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;

    private final String recordId;
    private final String beneficiaryId;
    private final String schemeId;
    private final double amountDisbursed;
    private SchemeStatus status;
    private final LocalDate date;

    public SupportRecord(String recordId, String beneficiaryId, String schemeId,
                         double amountDisbursed, SchemeStatus status, LocalDate date) {
        this.recordId = recordId;
        this.beneficiaryId = beneficiaryId;
        this.schemeId = schemeId;
        this.amountDisbursed = amountDisbursed;
        this.status = status;
        this.date = date;
    }

    @Override public String getId() { return recordId; }
    public String getRecordId() { return recordId; }
    public String getBeneficiaryId() { return beneficiaryId; }
    public String getSchemeId() { return schemeId; }
    public double getAmountDisbursed() { return amountDisbursed; }
    public SchemeStatus getStatus() { return status; }
    public void setStatus(SchemeStatus status) { this.status = status; }
    public LocalDate getDate() { return date; }

    @Override public String toString() {
        return recordId + " | " + beneficiaryId + " -> " + schemeId + " | Rs "
                + String.format("%.2f", amountDisbursed) + " | " + status + " | " + date;
    }
}
