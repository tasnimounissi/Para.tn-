package com.paratn.professional.models;

/**
 * Rôle d'un compte de l'Espace Professionnel.
 * La valeur texte (PROFESSIONAL / SECRETARIAT) est celle stockée dans Firestore.
 */
public enum AccountRole {
    PROFESSIONAL("Professionnel de santé"),
    SECRETARIAT("Secrétariat");

    private final String label;

    AccountRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Convertit le texte Firestore en enum ; renvoie null si la valeur est inconnue. */
    public static AccountRole fromString(String raw) {
        if (raw == null) return null;
        for (AccountRole r : values()) {
            if (r.name().equalsIgnoreCase(raw.trim())) return r;
        }
        return null;
    }
}
