package rlsms.exception;

/** Thrown when an allocation fails: rule not satisfied, slots exhausted, already enrolled, unknown IDs. */
public class SchemeNotEligibleException extends Exception {
    private static final long serialVersionUID = 1L;
    public SchemeNotEligibleException(String message) { super(message); }
}
