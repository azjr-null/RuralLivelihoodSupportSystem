package rlsms.model;

import java.io.Serializable;

/** A villager registered for livelihood support. All fields are private (encapsulation). */
public class Beneficiary implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;

    private final String beneficiaryId;
    private String name;
    private String village;
    private int age;
    private long annualIncome;
    private IncomeCategory incomeCategory;
    private String phone;

    public Beneficiary(String beneficiaryId, String name, String village, int age,
                       long annualIncome, IncomeCategory incomeCategory, String phone) {
        this.beneficiaryId = beneficiaryId;
        this.name = name;
        this.village = village;
        this.age = age;
        this.annualIncome = annualIncome;
        this.incomeCategory = incomeCategory;
        this.phone = phone;
    }

    @Override public String getId() { return beneficiaryId; }
    public String getBeneficiaryId() { return beneficiaryId; }
    public String getName() { return name; }
    public String getVillage() { return village; }
    public int getAge() { return age; }
    public long getAnnualIncome() { return annualIncome; }
    public IncomeCategory getIncomeCategory() { return incomeCategory; }
    public String getPhone() { return phone; }

    public void setName(String name) { this.name = name; }
    public void setVillage(String village) { this.village = village; }
    public void setAge(int age) { this.age = age; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setAnnualIncome(long annualIncome) {
        this.annualIncome = annualIncome;
        this.incomeCategory = IncomeCategory.fromIncome(annualIncome);
    }

    @Override public String toString() {
        return beneficiaryId + " | " + name + " | " + village + " | age " + age
                + " | Rs " + annualIncome + " | " + incomeCategory + " | " + phone;
    }
}
