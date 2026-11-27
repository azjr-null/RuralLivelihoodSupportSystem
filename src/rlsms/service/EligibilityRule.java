package rlsms.service;

import rlsms.model.Beneficiary;
import rlsms.model.IncomeCategory;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/** Functional interface: eligibility criteria are passed around as lambda expressions. */
@FunctionalInterface
public interface EligibilityRule {
    boolean test(Beneficiary b);

    default EligibilityRule and(EligibilityRule other) { return b -> test(b) && other.test(b); }
    default EligibilityRule or(EligibilityRule other)  { return b -> test(b) || other.test(b); }

    static EligibilityRule maxIncome(long limit) { return b -> b.getAnnualIncome() <= limit; }
    static EligibilityRule ageBetween(int min, int max) { return b -> b.getAge() >= min && b.getAge() <= max; }
    static EligibilityRule categoryIn(IncomeCategory first, IncomeCategory... rest) {
        Set<IncomeCategory> allowed = EnumSet.of(first);
        allowed.addAll(Arrays.asList(rest));
        return b -> allowed.contains(b.getIncomeCategory());
    }
}
