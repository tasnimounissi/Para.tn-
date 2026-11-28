package com.paratn.professional.utils;

import com.paratn.professional.models.AccountRole;
import com.paratn.professional.models.Professional;
import com.paratn.professional.models.SecretaryMember;

/**
 * Mémorise EN MÉMOIRE qui est connecté et pour quel cabinet il agit.
 *
 * - Un professionnel agit pour son propre compte (actingProfessionalId = son UID).
 * - Un secrétaire agit pour le professionnel qui l'a autorisé.
 *
 * Attention : cette mémoire est perdue si Android tue le processus. MainActivity vérifie
 * donc isReady() et renvoie vers l'écran de connexion si nécessaire.
 * Ce n'est PAS un mécanisme de sécurité : la sécurité est dans les règles Firestore.
 */
public final class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();

    private String uid;
    private AccountRole role;
    private Professional actingProfessional;
    private SecretaryMember secretary;

    private SessionManager() {
    }

    public static SessionManager get() {
        return INSTANCE;
    }

    public void startAsProfessional(String uid, Professional professional) {
        this.uid = uid;
        this.role = AccountRole.PROFESSIONAL;
        this.actingProfessional = professional;
        this.secretary = null;
    }

    public void startAsSecretary(String uid, SecretaryMember secretary, Professional actingFor) {
        this.uid = uid;
        this.role = AccountRole.SECRETARIAT;
        this.secretary = secretary;
        this.actingProfessional = actingFor;
    }

    public void clear() {
        uid = null;
        role = null;
        actingProfessional = null;
        secretary = null;
    }

    public boolean isReady() {
        return uid != null && role != null && actingProfessional != null;
    }

    public String getUid() {
        return uid;
    }

    public AccountRole getRole() {
        return role;
    }

    public boolean isProfessional() {
        return role == AccountRole.PROFESSIONAL;
    }

    public boolean isSecretariat() {
        return role == AccountRole.SECRETARIAT;
    }

    /** Seul le professionnel gère son secrétariat. */
    public boolean canManageSecretariat() {
        return isProfessional();
    }

    public Professional getActingProfessional() {
        return actingProfessional;
    }

    public void setActingProfessional(Professional professional) {
        this.actingProfessional = professional;
    }

    public String getActingProfessionalId() {
        return actingProfessional == null ? null : actingProfessional.getId();
    }

    public SecretaryMember getSecretary() {
        return secretary;
    }

    /** Nom de la personne connectée (pas du cabinet). */
    public String getDisplayName() {
        if (isSecretariat() && secretary != null) return secretary.getFullName();
        return actingProfessional == null ? "" : actingProfessional.getFullName();
    }

    /** Valeur écrite dans senderRole des messages. */
    public String getSenderRole() {
        return role == null ? "" : role.name();
    }
}
