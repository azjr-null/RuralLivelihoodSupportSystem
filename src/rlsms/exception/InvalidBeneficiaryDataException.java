package rlsms.exception;

/** Thrown when beneficiary input fails validation (age, income, phone, name, village). */
public class InvalidBeneficiaryDataException extends Exception {
    private static final long serialVersionUID = 1L;
    public InvalidBeneficiaryDataException(String message) { super(message); }
}
