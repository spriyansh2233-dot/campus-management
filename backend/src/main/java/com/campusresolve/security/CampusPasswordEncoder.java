package com.campusresolve.security;

import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public final class CampusPasswordEncoder extends BCryptPasswordEncoder {
    public static boolean fitsBcryptLimit(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    protected boolean matchesNonNull(String password, String hash) {
        return fitsBcryptLimit(password) && super.matchesNonNull(password, hash);
    }
}
