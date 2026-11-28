package com.paratn.professional.data;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.paratn.professional.models.AccountRole;
import com.paratn.professional.models.Professional;
import com.paratn.professional.models.SecretaryMember;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FirebaseErrorMapper;
import com.paratn.professional.utils.SessionManager;

import java.util.List;

/**
 * Authentification (Firebase Authentication) + détermination du rôle du compte.
 *
 * Firebase Auth répond seulement à "qui est cet utilisateur ?" (e-mail + mot de passe).
 * Pour savoir s'il a le DROIT d'utiliser l'Espace Professionnel, on cherche son UID dans
 * Firestore : professionals/{uid} (professionnel vérifié) ou secretariats/{uid}
 * (secrétaire autorisé par au moins un professionnel).
 */
public class AuthRepository {

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    public String getCurrentUid() {
        FirebaseUser u = auth.getCurrentUser();
        return u == null ? null : u.getUid();
    }

    public String getCurrentEmail() {
        FirebaseUser u = auth.getCurrentUser();
        return u == null ? null : u.getEmail();
    }

    public void signIn(String email, String password, final RepositoryCallback<Void> cb) {
        auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(result -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    public void sendPasswordReset(String email, final RepositoryCallback<Void> cb) {
        auth.sendPasswordResetEmail(email.trim())
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    public void signOut() {
        auth.signOut();
        SessionManager.get().clear();
    }

    /**
     * Après la connexion : charge le profil et remplit SessionManager.
     * Refuse (et déconnecte) un compte inconnu, non vérifié ou sans cabinet autorisé.
     */
    public void resolveAccount(final RepositoryCallback<AccountRole> cb) {
        final String uid = getCurrentUid();
        if (uid == null) {
            cb.onError("Session expirée. Veuillez vous reconnecter.");
            return;
        }
        db.collection(Constants.COL_PROFESSIONALS).document(uid).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Professional p = FirestoreMapper.toProfessional(doc);
                        if (!p.isVerified()) {
                            deny(cb, "Votre compte professionnel n’a pas encore été vérifié par Para.tn.");
                            return;
                        }
                        SessionManager.get().startAsProfessional(uid, p);
                        cb.onSuccess(AccountRole.PROFESSIONAL);
                    } else {
                        resolveSecretary(uid, cb);
                    }
                })
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    private void resolveSecretary(final String uid, final RepositoryCallback<AccountRole> cb) {
        db.collection(Constants.COL_SECRETARIATS).document(uid).get()
                .addOnSuccessListener(secDoc -> {
                    if (!secDoc.exists()) {
                        deny(cb, "Ce compte n’est pas autorisé à utiliser l’Espace Professionnel.");
                        return;
                    }
                    final SecretaryMember sec = FirestoreMapper.toSecretary(secDoc);
                    db.collection(Constants.COL_SECRETARIATS).document(uid)
                            .collection(Constants.COL_AUTHORIZATIONS).get()
                            .addOnSuccessListener(authSnap -> {
                                if (authSnap.isEmpty()) {
                                    deny(cb, "Aucun professionnel ne vous a encore autorisé à gérer son cabinet.");
                                    return;
                                }
                                loadFirstVerifiedProfessional(authSnap.getDocuments(), 0, uid, sec, cb);
                            })
                            .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
                })
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    /** Essaie les cabinets autorisés un par un jusqu'à en trouver un vérifié. */
    private void loadFirstVerifiedProfessional(final List<DocumentSnapshot> authDocs, final int index,
                                               final String uid, final SecretaryMember sec,
                                               final RepositoryCallback<AccountRole> cb) {
        if (index >= authDocs.size()) {
            deny(cb, "Les cabinets qui vous ont autorisé ne sont pas vérifiés.");
            return;
        }
        String proId = authDocs.get(index).getId();
        db.collection(Constants.COL_PROFESSIONALS).document(proId).get()
                .addOnSuccessListener(proDoc -> {
                    if (proDoc.exists()) {
                        Professional pro = FirestoreMapper.toProfessional(proDoc);
                        if (pro.isVerified()) {
                            SessionManager.get().startAsSecretary(uid, sec, pro);
                            cb.onSuccess(AccountRole.SECRETARIAT);
                            return;
                        }
                    }
                    loadFirstVerifiedProfessional(authDocs, index + 1, uid, sec, cb);
                })
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    private void deny(RepositoryCallback<AccountRole> cb, String message) {
        signOut();
        cb.onError(message);
    }
}
