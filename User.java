/** One account: username, role, salted password hash and lockout state. */
public class User {
    public static final String MANAGER = "MANAGER";
    public static final String STAFF = "STAFF";

    private final String username;
    private final String role;
    private final byte[] salt;
    private final byte[] hash;
    private int failedAttempts;
    private long lockedUntil;   // time in milliseconds, 0 = not locked

    public User(String username, String role, byte[] salt, byte[] hash, int failedAttempts, long lockedUntil) {
        this.username = username;
        this.role = role;
        this.salt = salt;
        this.hash = hash;
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
    }

    public String getUsername() { return username; }
    public String getRole() { return role; }
    public byte[] getSalt() { return salt; }
    public byte[] getHash() { return hash; }
    public int getFailedAttempts() { return failedAttempts; }
    public long getLockedUntil() { return lockedUntil; }
    public boolean isManager() { return role.equals(MANAGER); }

    public boolean isLocked() { return System.currentTimeMillis() < lockedUntil; }

    public long minutesLeft() {
        return (long) Math.ceil((lockedUntil - System.currentTimeMillis()) / 60000.0);
    }

    public void addFailedAttempt() { failedAttempts++; }
    public void resetFailedAttempts() { failedAttempts = 0; lockedUntil = 0; }

    public void lock(long minutes) {
        lockedUntil = System.currentTimeMillis() + minutes * 60000;
        failedAttempts = 0;
    }
}
