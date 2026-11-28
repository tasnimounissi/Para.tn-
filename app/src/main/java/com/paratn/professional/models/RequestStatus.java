package com.paratn.professional.models;

/**
 * Cycle de vie d'une demande de rendez-vous.
 *
 * NEW -> VIEWED -> CONTACTED -> ACCEPTED / REFUSED -> CLOSED
 * Les mêmes transitions sont re-vérifiées côté serveur par les règles Firestore.
 */
public enum RequestStatus {
    NEW("Nouvelle"),
    VIEWED("Vue"),
    CONTACTED("Contactée"),
    ACCEPTED("Acceptée"),
    REFUSED("Refusée"),
    CLOSED("Clôturée");

    private final String label;

    RequestStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Valeur par défaut NEW si le texte est absent ou inconnu. */
    public static RequestStatus fromString(String raw) {
        if (raw != null) {
            for (RequestStatus s : values()) {
                if (s.name().equalsIgnoreCase(raw.trim())) return s;
            }
        }
        return NEW;
    }

    /** Une demande acceptée/refusée/clôturée ne peut plus être négociée. */
    public boolean isOpen() {
        return this == NEW || this == VIEWED || this == CONTACTED;
    }

    public boolean canTransitionTo(RequestStatus target) {
        if (target == this) return true;
        switch (this) {
            case NEW:
            case VIEWED:
                return target != NEW;
            case CONTACTED:
                return target == ACCEPTED || target == REFUSED || target == CLOSED;
            case ACCEPTED:
            case REFUSED:
                return target == CLOSED;
            case CLOSED:
            default:
                return false;
        }
    }
}
