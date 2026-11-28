package com.paratn.professional.models;

/** Lieu du rendez-vous : au cabinet ou au domicile du patient. */
public enum AppointmentType {
    CABINET("Cabinet"),
    HOME("Domicile");

    private final String label;

    AppointmentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static AppointmentType fromString(String raw) {
        if (raw != null) {
            for (AppointmentType t : values()) {
                if (t.name().equalsIgnoreCase(raw.trim())) return t;
            }
        }
        return CABINET;
    }
}
