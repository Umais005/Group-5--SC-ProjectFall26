import java.util.regex.Pattern;

/** Outcome object returned by controllers to views. */
final class Result {
    final boolean ok;
    final String code, message;
    final Object data;

    private Result(boolean ok, String code, String message, Object data) {
        this.ok = ok;
        this.code = code;
        this.message = message;
        this.data = data;
    }

    static Result ok(String message) { return new Result(true, "OK", message, null); }
    static Result ok(String message, Object data) { return new Result(true, "OK", message, data); }
    static Result fail(String message) { return new Result(false, "ERROR", message, null); }
    static Result fail(String code, String message) { return new Result(false, code, message, null); }
}

/**
 * Shared validation rules taken from the SRS data dictionary (Appendix A).
 * "TYPING" patterns decide which text a field may ever contain (used by the input filters,
 * so invalid characters cannot be typed). "FINAL" patterns decide whether the finished value is complete.
 */
final class Rules {
    private Rules() { }

    // ---- email / phone / person name ----
    static final Pattern EMAIL_TYPING = Pattern.compile("[A-Za-z0-9._%+-]*(@[A-Za-z0-9.-]*)?");
    static final Pattern EMAIL_FINAL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");
    static final Pattern PHONE_TYPING = Pattern.compile("(\\+(9(2\\d{0,10})?)?)?");
    static final Pattern PHONE_FINAL = Pattern.compile("\\+92\\d{10}");
    static final Pattern LOGIN_TYPING = Pattern.compile("(?:" + EMAIL_TYPING.pattern() + ")|(?:" + PHONE_TYPING.pattern() + ")");
    static final Pattern PERSON_TYPING = Pattern.compile("([A-Za-z][A-Za-z .'-]*)?");
    static final Pattern PERSON_FINAL = Pattern.compile("[A-Za-z][A-Za-z .'-]{1,49}");
    static final Pattern PASSWORD_TYPING = Pattern.compile("\\S*");

    // ---- names, titles and free text ----
    static final Pattern TITLE_TYPING = Pattern.compile("(?:[A-Za-z0-9\\-]+(?: [A-Za-z0-9\\-]+)* ?)?");
    static final Pattern TITLE_FINAL = Pattern.compile("[A-Za-z0-9\\-]+(?: [A-Za-z0-9\\-]+)*");
    static final Pattern ITEM_TYPING = Pattern.compile("(?:[A-Za-z0-9]+(?: [A-Za-z0-9]+)* ?)?");
    static final Pattern ITEM_FINAL = Pattern.compile("[A-Za-z0-9]+(?: [A-Za-z0-9]+)*");
    static final Pattern LINE_TYPING = Pattern.compile("[\\p{L}\\p{N} .,;:'()\\-!?/&%]*");
    static final Pattern TEXT_TYPING = Pattern.compile("[\\p{L}\\p{N} .,;:'()\\-!?/&%\\n]*");

    // ---- payment ----
    static final Pattern DIGITS_16 = Pattern.compile("\\d{0,16}");
    static final Pattern DIGITS_3 = Pattern.compile("\\d{0,3}");

    /** Trim and collapse repeated blanks. */
    static String clean(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ");
    }

    /** Trim, keep line breaks but collapse repeated blanks and blank lines. */
    static String cleanText(String s) {
        if (s == null) return "";
        return s.replace("\r", "").trim().replaceAll("[ \\t]+", " ").replaceAll("\\n{3,}", "\n\n");
    }

    static boolean luhn(String number) {
        if (number == null || !number.matches("\\d{12,19}")) return false;
        int sum = 0;
        boolean dbl = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int d = number.charAt(i) - '0';
            if (dbl) {
                d *= 2;
                if (d > 9) d -= 9;
            }
            sum += d;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }

    /** Returns null when the password meets the policy, otherwise what is still missing. */
    static String passwordProblem(String p) {
        if (p == null || p.isEmpty()) return "enter a password";
        if (p.length() < 8) return "password needs at least 8 characters";
        if (!p.matches(".*[A-Z].*")) return "password needs an uppercase letter";
        if (!p.matches(".*[a-z].*")) return "password needs a lowercase letter";
        if (!p.matches(".*\\d.*")) return "password needs a digit";
        return null;
    }

    /** Combination test: at least one of email/phone, each valid when present (Appendix A). */
    static String contactProblem(String email, String phone) {
        String e = clean(email), p = clean(phone);
        if (e.isEmpty() && p.isEmpty()) return "Enter an email or a phone number (at least one is required).";
        if (!e.isEmpty() && (e.length() > 50 || !EMAIL_FINAL.matcher(e).matches()))
            return "Email must look like name@domain.com (max 50 characters).";
        if (!p.isEmpty() && !PHONE_FINAL.matcher(p).matches())
            return "Phone must be +92 followed by 10 digits (e.g. +923001234567).";
        return null;
    }

    static boolean between(String s, int min, int max) {
        return s != null && s.length() >= min && s.length() <= max;
    }
}
