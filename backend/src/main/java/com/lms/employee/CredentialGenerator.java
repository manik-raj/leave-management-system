package com.lms.employee;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** Generates usernames ("Neha Gupta" -> "ngupta", "ngupta2", ...) and strong temporary passwords. */
@Component
public class CredentialGenerator {

    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";   // no I/O (look like 1/0)
    private static final String LOWER = "abcdefghijkmnpqrstuvwxyz";   // no l/o
    private static final String DIGITS = "23456789";
    private static final String SPECIAL = "@#$%&*!";
    private static final String ALL = UPPER + LOWER + DIGITS + SPECIAL;

    // SecureRandom (not Random): cryptographically strong, so passwords are not predictable.
    private final SecureRandom random = new SecureRandom();

    public String username(String fullName, Predicate<String> isTaken) {
        String[] parts = Normalizer.normalize(fullName, Normalizer.Form.NFD)
                .replaceAll("[^A-Za-z ]", "")
                .trim()
                .toLowerCase(Locale.ROOT)
                .split("\\s+");
        String base = parts.length == 1 || parts[0].isEmpty()
                ? parts[parts.length - 1]
                : parts[0].charAt(0) + parts[parts.length - 1];
        if (base.isBlank()) {
            base = "user";
        }
        base = base.length() > 20 ? base.substring(0, 20) : base;

        String candidate = base;
        int suffix = 2;
        while (isTaken.test(candidate)) {
            candidate = base + suffix++;
        }
        return candidate;
    }

    /** 12 characters, guaranteed to contain upper, lower, digit and special character. */
    public String temporaryPassword() {
        List<Character> chars = new ArrayList<>();
        chars.add(pick(UPPER));
        chars.add(pick(LOWER));
        chars.add(pick(DIGITS));
        chars.add(pick(SPECIAL));
        while (chars.size() < 12) {
            chars.add(pick(ALL));
        }
        Collections.shuffle(chars, random);
        StringBuilder sb = new StringBuilder();
        chars.forEach(sb::append);
        return sb.toString();
    }

    private char pick(String source) {
        return source.charAt(random.nextInt(source.length()));
    }
}
