package rlsms.model;

/** Household income category. AAY = Antyodaya Anna Yojana (poorest), BPL = Below Poverty Line, APL = Above Poverty Line. */
public enum IncomeCategory {
    AAY, BPL, APL;

    /** Derives the category from annual household income in rupees. */
    public static IncomeCategory fromIncome(long annualIncome) {
        if (annualIncome <= 30_000) return AAY;
        if (annualIncome <= 100_000) return BPL;
        return APL;
    }
}
