package Validation;

/**
 * Simple input validation helpers.
 * Syllabus: string handling, exception-free boolean checks.
 */
public class Validator {

    public static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * Email check. Requires the form  local@domain.tld  with:
     *  - no spaces,
     *  - exactly one '@' (not at the start),
     *  - a non-empty local part and domain,
     *  - a '.' inside the domain that is not first or last,
     *  - no consecutive dots.
     * Accepts e.g. priya@test.com ; rejects priya, priya@test, a@@b.com, "a b@c.com".
     */
    public static boolean isValidEmail(String email) {
        if (isEmpty(email)) return false;
        email = email.trim();
        if (email.contains(" ") || email.contains("..")) return false;

        int at = email.indexOf('@');
        if (at <= 0) return false;                      // must have '@', not at the start
        if (email.indexOf('@', at + 1) != -1) return false;   // only ONE '@'

        String local  = email.substring(0, at);
        String domain = email.substring(at + 1);
        if (local.isEmpty() || domain.isEmpty()) return false;

        int dot = domain.lastIndexOf('.');
        return dot > 0 && dot < domain.length() - 1;    // '.' inside domain, not first/last
    }

    /**
     * Mobile must start with the India country code "91" followed by exactly
     * 10 digits (12 digits total, e.g. 919876543210). Numbers that don't
     * start with "91" are rejected as invalid.
     */
    public static boolean isValidMobile(String mobile) {
        if (isEmpty(mobile)) return false;
        mobile = mobile.trim();
        if (!mobile.startsWith("91")) return false;
        if (mobile.length() != 12) return false;
        char firstDigit = mobile.charAt(2);

        if(firstDigit != '6' &&
                firstDigit != '7' &&
                firstDigit != '8' &&
                firstDigit != '9'){
            return false;
        }

        for (char c : mobile.toCharArray()) {
            if (!Character.isDigit(c)) return false;
        }
        return true;
    }

    /** Password must be at least 6 characters. */
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    /**
     * Address must contain only letters, spaces, and basic punctuation
     * ( . , ' - / # ) — no digits allowed.
     */
    public static boolean isValidAddress(String address) {
        if (isEmpty(address)) return false;
        address = address.trim();
        boolean hasLetter = false;
        for (char c : address.toCharArray()) {
            if (Character.isDigit(c)) return false;
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (c != ' ' && c != '.' && c != ',' && c != '\'' && c != '-' && c != '/' && c != '#') {
                return false;
            }
        }
        return hasLetter;
    }

    /** City must contain only letters (no digits) — same rule as a name. */
    /** City must contain only characters/letters (no digits). */
    public static boolean isValidCity(String city) {
        if (isEmpty(city)) return false;
        city = city.trim();

        // Check if every character is a letter or space
        for (char c : city.toCharArray()) {
            if (!Character.isLetter(c) && c != ' ') {
                return false;
            }
        }
        return true;
    }

    /** State must contain only characters/letters (no digits). */
    public static boolean isValidState(String state) {
        if (isEmpty(state)) return false;
        state = state.trim();

        // Check if every character is a letter or space
        for (char c : state.toCharArray()) {
            if (!Character.isLetter(c) && c != ' ') {
                return false;
            }
        }
        return true;
    }



    /** Pincode must be exactly 6 digits (standard Indian PIN code format). */
    public static boolean isValidPincode(String pincode) {
        if (isEmpty(pincode)) return false;
        pincode = pincode.trim();
        if (pincode.length() != 6) return false;
        for (char c : pincode.toCharArray()) {
            if (!Character.isDigit(c)) return false;
        }
        return true;
    }


    public static boolean isValidName(String name) {
        if (isEmpty(name)) return false;
        name = name.trim();
        boolean hasLetter = false;
        for (char c : name.toCharArray()) {
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (c != ' ' && c != '.' && c != '\'' && c != '-') {
                return false;               // any digit or other symbol => invalid
            }
        }
        return hasLetter;
    }

    public static boolean isValidLatitude(double latitude) {
        return latitude >= -90 && latitude <= 90;
    }

    public static boolean isValidLongitude(double longitude) {
        return longitude >= -180 && longitude <= 180;
    }


    public static boolean isValidDateTime(String dateTime) {

        try {
            java.time.LocalDateTime.parse(dateTime.replace(" ", "T"));
            return true;
        } catch (Exception e) {
            return false;
        }

    }



}

