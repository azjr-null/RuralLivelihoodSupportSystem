package rlsms.model;

import rlsms.service.EligibilityRule;

/** Self-Help Group revolving fund: household income up to Rs 1,50,000, age 18-65. */
public class SHGLinkageScheme extends LivelihoodScheme {
    private static final long serialVersionUID = 1L;
    public SHGLinkageScheme(String id, String name, int maxSlots, double grant) { super(id, name, maxSlots, grant); }

    @Override protected EligibilityRule buildRule() {
        return EligibilityRule.maxIncome(150_000).and(EligibilityRule.ageBetween(18, 65));
    }
    @Override public String getSchemeType() { return "SHG"; }
    @Override public double calculateSupportAmount(Beneficiary b) { return getGrantAmount() * factor(b, 1.0, 1.0, 0.75); }
}
