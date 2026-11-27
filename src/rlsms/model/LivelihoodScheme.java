package rlsms.model;

import rlsms.service.EligibilityRule;
import java.io.Serializable;

/**
 * Abstract base of all livelihood schemes. Subclasses supply their own eligibility rule
 * (a lambda built from EligibilityRule) and their own benefit calculation (runtime polymorphism).
 */
public abstract class LivelihoodScheme implements Allocatable, Identifiable, Serializable {
    private static final long serialVersionUID = 1L;

    private final String schemeId;
    private final String schemeName;
    private final int maxSlots;
    private int availableSlots;
    private final double grantAmount;
    private transient EligibilityRule rule;   // lambdas are rebuilt after de-serialization

    protected LivelihoodScheme(String schemeId, String schemeName, int maxSlots, double grantAmount) {
        this.schemeId = schemeId;
        this.schemeName = schemeName;
        this.maxSlots = maxSlots;
        this.availableSlots = maxSlots;
        this.grantAmount = grantAmount;
    }

    /** Each concrete scheme defines its own eligibility lambda. */
    protected abstract EligibilityRule buildRule();
    /** Short type code used for CSV persistence (SKILL, SHG, MICRO, EMPLOY). */
    public abstract String getSchemeType();
    /** Benefit this scheme grants to a particular beneficiary (polymorphic). */
    public abstract double calculateSupportAmount(Beneficiary b);

    public String getSchemeSummary() {
        return schemeId + " - " + schemeName + " [" + getSchemeType() + "] grant Rs "
                + String.format("%.0f", grantAmount) + ", slots " + availableSlots + "/" + maxSlots;
    }

    public EligibilityRule getRule() {
        if (rule == null) rule = buildRule();
        return rule;
    }
    public void setRule(EligibilityRule rule) { this.rule = rule; }

    @Override public boolean isEligible(Beneficiary b) { return getRule().test(b); }

    /** Caller must have verified availability; AllocationService guarantees mutual exclusion. */
    @Override public void allocateSlot() { availableSlots--; }

    public boolean hasSlots() { return availableSlots > 0; }

    /** Used when restoring state from disk. */
    public void restoreAvailableSlots(int available) { this.availableSlots = available; }

    @Override public String getId() { return schemeId; }
    public String getSchemeId() { return schemeId; }
    public String getSchemeName() { return schemeName; }
    public int getMaxSlots() { return maxSlots; }
    public int getAvailableSlots() { return availableSlots; }
    public double getGrantAmount() { return grantAmount; }

    /** Helper for subclasses: multiplier by income category. */
    protected double factor(Beneficiary b, double aay, double bpl, double apl) {
        switch (b.getIncomeCategory()) {
            case AAY: return aay;
            case BPL: return bpl;
            default:  return apl;
        }
    }

    @Override public String toString() { return getSchemeSummary(); }
}
