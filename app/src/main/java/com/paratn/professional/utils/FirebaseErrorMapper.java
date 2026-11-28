package com.paratn.professional.utils;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.firestore.FirebaseFirestoreException;

/** Transforme les exceptions Firebase (en anglais, techniques) en messages français clairs. */
public final class FirebaseErrorMapper {

    private FirebaseErrorMapper() {
    }

    public static String map(Exception e) {
        if (e == null) return "Une erreur inconnue est survenue.";

        if (e instanceof FirebaseAuthInvalidUserException
                || e instanceof FirebaseAuthInvalidCredentialsException) {
            return "E-mail ou mot de passe incorrect.";
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return "Trop de tentatives. Réessayez dans quelques minutes.";
        }
        if (e instanceof FirebaseNetworkException) {
            return "Connexion internet indisponible. Vérifiez votre réseau.";
        }
        if (e instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException fe = (FirebaseFirestoreException) e;
            switch (fe.getCode()) {
                case PERMISSION_DENIED:
                    return "Accès refusé : vous n’avez pas l’autorisation d’effectuer cette action.";
                case UNAUTHENTICATED:
                    return "Session expirée. Veuillez vous reconnecter.";
                case UNAVAILABLE:
                case DEADLINE_EXCEEDED:
                    return "Serveur injoignable. Vérifiez votre connexion et réessayez.";
                case NOT_FOUND:
                    return "Élément introuvable.";
                case ABORTED:
                    return "L’opération a été interrompue par une modification simultanée. Réessayez.";
                default:
                    return "Erreur Firestore (" + fe.getCode() + ").";
            }
        }
        return "Une erreur est survenue : " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
    }
}
