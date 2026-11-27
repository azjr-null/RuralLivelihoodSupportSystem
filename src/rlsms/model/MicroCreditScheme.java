package rlsms.model;

import rlsms.service.EligibilityRule;

/** Micro-credit: household income up to Rs 1,00,000, age 18-60. */
public class MicroCreditScheme extends LivelihoodScheme {
    private static final long serialVersionUID = 1L;
    public MicroCreditScheme(String id, String name, int maxSlots, double grant) { super(id, name, maxSlots, grant); }

    @Override protected EligibilityRule buildRule() {
        return EligibilityRule.maxIncome(100_000).and(EligibilityRule.ageBetween(18, 60));
    }
    @Override public String getSchemeType() { return "MICRO"; }
    @Override public double calculateSupportAmount(Beneficiary b) { return getGrantAmount() * factor(b, 1.25, 1.0, 0.0); }
}
