package rlsms.util;

import rlsms.exception.InvalidBeneficiaryDataException;
import java.util.regex.Pattern;

/** String-based validation and normalisation helpers (trim, split, matches, substring, equalsIgnoreCase). */
public final class ValidationUtil {
    private static final Pattern PHONE = Pattern.compile("[6-9]\\d{9}");
    private static final Pattern TEXT = Pattern.compile("[A-Za-z][A-Za-z .'-]{1,59}");

    private ValidationUtil() { }

    /** Trims, collapses spaces, Title-Cases each word and validates characters. */
    public static String normalizeText(String raw, String fieldName) throws InvalidBeneficiaryDataException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidBeneficiaryDataException(fieldName + " must not be empty.");
        }
        String cleaned = raw.trim().replaceAll("\\s+", " ");
        if (!TEXT.matcher(cleaned).matches()) {
            throw new InvalidBeneficiaryDataException(fieldName + " contains invalid characters: \"" + cleaned + "\".");
        }
        String[] words = cleaned.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(w.substring(0, 1).toUpperCase()).append(w.substring(1).toLowerCase());
        }
        return sb.toString();
    }

    public static String normalizeName(String raw) throws InvalidBeneficiaryDataException {
        return normalizeText(raw, "Name");
    }

    public static String normalizeVillage(String raw) throws InvalidBeneficiaryDataException {
        return normalizeText(raw, "Village");
    }

    public static void validateAge(int age) throws InvalidBeneficiaryDataException {
        if (age < 18 || age > 100) {
            throw new InvalidBeneficiaryDataException("Age must be between 18 and 100 (got " + age + ").");
        }
    }

    public static void validateIncome(long income) throws InvalidBeneficiaryDataException {
        if (income < 0) {
            throw new InvalidBeneficiaryDataException("Annual income cannot be negative (got " + income + ").");
        }
    }

    /** Accepts a 10-digit Indian mobile number (starting 6-9); spaces and "+91" prefix are stripped. */
    public static String validatePhone(String raw) throws InvalidBeneficiaryDataException {
        String p = raw == null ? "" : raw.trim().replace(" ", "");
        if (p.startsWith("+91")) p = p.substring(3);
        if (!PHONE.matcher(p).matches()) {
            throw new InvalidBeneficiaryDataException("Phone must be a valid 10-digit mobile number (got \"" + raw + "\").");
        }
        return p;
    }

    /** First three letters of the village, upper-case (padded with X). */
    public static String villageCode(String village) {
        StringBuilder letters = new StringBuilder();
        for (char c : village.toCharArray()) {
            if (Character.isLetter(c)) letters.append(Character.toUpperCase(c));
        }
        while (letters.length() < 3) letters.append('X');
        return letters.substring(0, 3);
    }

    /** e.g. BEN-DAD-001 */
    public static String generateBeneficiaryId(String village, int sequence) {
        return String.format("BEN-%s-%03d", villageCode(village), sequence);
    }

    public static boolean sameVillage(String a, String b) {
        return a != null && a.equalsIgnoreCase(b);
    }
}
