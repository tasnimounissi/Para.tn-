package com.paratn.professional.data;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import com.paratn.professional.models.Professional;
import com.paratn.professional.models.SecretaryMember;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FirebaseErrorMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Gestion de l'équipe de secrétariat d'un professionnel.
 *
 * Une autorisation est écrite en DEUX endroits, dans un seul batch atomique :
 *   professionals/{pro}/team/{secretaire}          -> pour que le pro liste son équipe
 *   secretariats/{secretaire}/authorizations/{pro} -> pour que les règles Firestore et le
 *                                                     secrétaire retrouvent ses cabinets
 * Seul le professionnel concerné peut écrire ces deux documents (règles Firestore).
 */
public class SecretariatRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public void listTeam(String professionalId, final RepositoryCallback<List<SecretaryMember>> cb) {
        db.collection(Constants.COL_PROFESSIONALS).document(professionalId)
                .collection(Constants.COL_TEAM).get()
                .addOnSuccessListener(snap -> {
                    List<SecretaryMember> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        list.add(FirestoreMapper.teamDocToSecretary(d));
                    }
                    cb.onSuccess(list);
                })
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    /** Cherche un compte secrétariat existant par e-mail (créé au préalable par l'administrateur). */
    public void findByEmail(String email, final RepositoryCallback<SecretaryMember> cb) {
        db.collection(Constants.COL_SECRETARIATS)
                .whereEqualTo(Constants.F_EMAIL, email.trim().toLowerCase(Locale.ROOT))
                .limit(1).get()
                .addOnSuccessListener(snap -> {
                    if (snap.isEmpty()) {
                        cb.onError("Aucun compte secrétariat trouvé pour cet e-mail. "
                                + "Le compte doit d’abord être créé par l’administrateur Para.tn.");
                    } else {
                        cb.onSuccess(FirestoreMapper.toSecretary(snap.getDocuments().get(0)));
                    }
                })
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    public void authorize(Professional pro, SecretaryMember sec, final RepositoryCallback<Void> cb) {
        WriteBatch batch = db.batch();

        Map<String, Object> team = new HashMap<>();
        team.put(Constants.F_SECRETARY_ID, sec.getId());
        team.put(Constants.F_FIRST_NAME, sec.getFirstName());
        team.put(Constants.F_LAST_NAME, sec.getLastName());
        team.put(Constants.F_EMAIL, sec.getEmail());
        team.put(Constants.F_PHONE, sec.getPhone());
        team.put(Constants.F_ADDED_AT, FieldValue.serverTimestamp());
        batch.set(db.collection(Constants.COL_PROFESSIONALS).document(pro.getId())
                .collection(Constants.COL_TEAM).document(sec.getId()), team);

        Map<String, Object> auth = new HashMap<>();
        auth.put(Constants.F_PROFESSIONAL_ID, pro.getId());
        auth.put(Constants.F_CABINET_NAME, pro.getCabinetName());
        auth.put(Constants.F_ADDED_AT, FieldValue.serverTimestamp());
        batch.set(db.collection(Constants.COL_SECRETARIATS).document(sec.getId())
                .collection(Constants.COL_AUTHORIZATIONS).document(pro.getId()), auth);

        batch.commit()
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    public void revoke(String professionalId, String secretaryId, final RepositoryCallback<Void> cb) {
        WriteBatch batch = db.batch();
        batch.delete(db.collection(Constants.COL_PROFESSIONALS).document(professionalId)
                .collection(Constants.COL_TEAM).document(secretaryId));
        batch.delete(db.collection(Constants.COL_SECRETARIATS).document(secretaryId)
                .collection(Constants.COL_AUTHORIZATIONS).document(professionalId));
        batch.commit()
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }
}
