package rlsms.model;

import rlsms.service.EligibilityRule;

/** Wage-employment programme: BPL/AAY households, age 18-60. */
public class EmploymentScheme extends LivelihoodScheme {
    private static final long serialVersionUID = 1L;
    public EmploymentScheme(String id, String name, int maxSlots, double grant) { super(id, name, maxSlots, grant); }

    @Override protected EligibilityRule buildRule() {
        return EligibilityRule.categoryIn(IncomeCategory.BPL, IncomeCategory.AAY).and(EligibilityRule.ageBetween(18, 60));
    }
    @Override public String getSchemeType() { return "EMPLOY"; }
    @Override public double calculateSupportAmount(Beneficiary b) { return getGrantAmount() * factor(b, 1.10, 1.0, 0.0); }
}
