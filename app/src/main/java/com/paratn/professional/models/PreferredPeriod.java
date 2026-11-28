package com.paratn.professional.models;

/** Période préférée du patient. */
public enum PreferredPeriod {
    MORNING("Matin"),
    AFTERNOON("Après-midi"),
    EVENING("Soir");

    private final String label;

    PreferredPeriod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static PreferredPeriod fromString(String raw) {
        if (raw != null) {
            for (PreferredPeriod p : values()) {
                if (p.name().equalsIgnoreCase(raw.trim())) return p;
            }
        }
        return null;
    }

    /** Déduit la période à partir d'une heure (0-23). */
    public static PreferredPeriod fromHour(int hour) {
        if (hour < 12) return MORNING;
        if (hour < 17) return AFTERNOON;
        return EVENING;
    }
}
