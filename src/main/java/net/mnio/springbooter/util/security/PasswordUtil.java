package net.mnio.springbooter.util.security;

import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.authc.credential.DefaultPasswordService;

public class PasswordUtil {

    // Argon2id by default, still verifies existing $shiro1$ hashes
    private static final DefaultPasswordService PASSWORD_SERVICE = new DefaultPasswordService();

    public static boolean checkPassword(final String plainTextPassword, final String hashedPassword) {
        if (StringUtils.isBlank(hashedPassword)) {
            return false;
        }
        if (plainTextPassword == null) {
            return false;
        }
        return PASSWORD_SERVICE.passwordsMatch(plainTextPassword, hashedPassword);
    }

    public static String hashPasswordWithSalt(final String plainTextPassword) {
        if (StringUtils.isEmpty(plainTextPassword)) {
            return null;
        }
        return PASSWORD_SERVICE.encryptPassword(plainTextPassword);
    }
}
