import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Password hashing and password rules. Passwords are never stored in plain text. */
public class Security {
    private static final int ITERATIONS = 120000;   // slows down password guessing
    private static final int KEY_BITS = 256;
    private static final byte[] DUMMY_SALT = new byte[16];

    // A random salt makes two identical passwords produce different hashes.
    public static byte[] newSalt() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return salt;
    }

    public static byte[] hash(char[] password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    // Constant-time comparison, so timing does not leak how many bytes matched.
    public static boolean matches(char[] password, byte[] salt, byte[] expected) throws GeneralSecurityException {
        return MessageDigest.isEqual(hash(password, salt), expected);
    }

    // Used for unknown usernames so the response time looks the same as for real ones.
    public static void dummyHash(char[] password) throws GeneralSecurityException {
        hash(password, DUMMY_SALT);
    }

    // Returns null if the password is acceptable, otherwise a message explaining the problem.
    public static String passwordProblem(char[] pw, String username) {
        String s = new String(pw);
        if (s.length() < 8 || s.length() > 64) return "Password must be 8 to 64 characters.";
        boolean upper = false, lower = false, digit = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isUpperCase(c)) upper = true;
            else if (Character.isLowerCase(c)) lower = true;
            else if (Character.isDigit(c)) digit = true;
        }
        if (!upper || !lower || !digit) return "Password needs an uppercase letter, a lowercase letter and a digit.";
        if (s.toLowerCase().contains(username.toLowerCase())) return "Password must not contain the username.";
        return null;
    }

    public static String encode(byte[] data) { return Base64.getEncoder().encodeToString(data); }
    public static byte[] decode(String text) { return Base64.getDecoder().decode(text); }
}
