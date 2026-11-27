package rlsms.model;

import rlsms.service.EligibilityRule;

/** Skill training with stipend: BPL/AAY households, age 18-45. */
public class SkillDevelopmentScheme extends LivelihoodScheme {
    private static final long serialVersionUID = 1L;
    public SkillDevelopmentScheme(String id, String name, int maxSlots, double grant) { super(id, name, maxSlots, grant); }

    @Override protected EligibilityRule buildRule() {
        return EligibilityRule.categoryIn(IncomeCategory.BPL, IncomeCategory.AAY).and(EligibilityRule.ageBetween(18, 45));
    }
    @Override public String getSchemeType() { return "SKILL"; }
    @Override public double calculateSupportAmount(Beneficiary b) { return getGrantAmount() * factor(b, 1.15, 1.0, 0.0); }
}
