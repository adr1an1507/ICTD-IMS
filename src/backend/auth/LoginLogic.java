/*
 * ============================================================================
 *  ICTD IMS - LOGIN LOGIC
 * ============================================================================
 *  What this program does:
 *    Decides if a login is correct.
 * ============================================================================
 */
package backend.auth;

import java.io.IOException;
import java.util.Arrays;

public class LoginLogic {

    // ------------------------------------------------------------------
    // Default Administrator account (do not change)
    // ------------------------------------------------------------------
    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "#ictdunoradmin2026";

    // ==================================================================
    // Result of a login check
    // ==================================================================

    public enum Status {
        EMPTY_FIELDS, ADMIN, ACCOUNT, INVALID
    }

    public static class LoginResult {

        private final Status status;
        
        private final AccountStorage.Account account;

        private LoginResult(Status status, AccountStorage.Account account) {
            this.status = status;
            this.account = account;
        }

        public Status getStatus() {
            return status;
        }

        public AccountStorage.Account getAccount() {
            return account;
        }
    }

    // Check login input

    public LoginResult login(String username, char[] password) throws IOException {
        // Remove extra spaces in the username
        String cleanUsername = username == null ? "" : username.trim();

        // 1. Both values are required
        if (cleanUsername.isEmpty() || password == null || password.length == 0) {
            return new LoginResult(Status.EMPTY_FIELDS, null);
        }

        //2. Default Administrator account
        if (isAdmin(cleanUsername, password)) {
            return new LoginResult(Status.ADMIN, null);
        }

        // 3. Accounts created by the Administrator (Secretary, Technician, READS Scholar)
        AccountStorage accountStorage = new AccountStorage();
        AccountStorage.Account account = accountStorage.verifyLogin(cleanUsername, password);
        if (account != null) {
            return new LoginResult(Status.ACCOUNT, account);
        }

        // 4. Nothing matched
        return new LoginResult(Status.INVALID, null);
    }

    // Returns true if the username and password match the default admin account.
    private boolean isAdmin(String username, char[] password) {
        return username.equals(ADMIN_USERNAME)
                && Arrays.equals(password, ADMIN_PASSWORD.toCharArray());
    }
}