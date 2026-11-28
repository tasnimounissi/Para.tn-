package com.paratn.professional.utils;

import android.util.Patterns;

/** Validation des saisies côté client (la validation de sécurité reste dans les règles Firestore). */
public final class Validators {

    private Validators() {
    }

    public static boolean isValidEmail(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    /** Numéro tunisien (8 chiffres, +216 facultatif) ou numéro international simple. */
    public static boolean isValidPhone(String phone) {
        if (phone == null) return false;
        String digits = phone.replaceAll("[\\s.\\-()]", "");
        return digits.matches("^(\\+216|00216)?[0-9]{8}$") || digits.matches("^\\+[0-9]{8,15}$");
    }

    public static boolean isNotBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    /** Ne conserve que l'URL https (évite http en clair et les schémas dangereux). */
    public static boolean isHttpsUrl(String url) {
        return url != null && url.trim().toLowerCase().startsWith("https://");
    }
}
