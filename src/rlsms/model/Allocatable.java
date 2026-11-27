package rlsms.model;

/** Contract for objects that can decide eligibility and hand out slots. */
public interface Allocatable {
    boolean isEligible(Beneficiary b);
    void allocateSlot();
}
