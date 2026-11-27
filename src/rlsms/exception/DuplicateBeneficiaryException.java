package rlsms.exception;

/** Thrown when a beneficiary with the same ID / phone number is already registered. */
public class DuplicateBeneficiaryException extends Exception {
    private static final long serialVersionUID = 1L;
    public DuplicateBeneficiaryException(String message) { super(message); }
}
