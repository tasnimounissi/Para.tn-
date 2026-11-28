package com.paratn.professional.data;

import com.google.firebase.firestore.FirebaseFirestore;
import com.paratn.professional.models.Professional;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FirebaseErrorMapper;

/** Lecture et mise à jour du profil professionnel (collection professionals). */
public class ProfessionalRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public void getById(String professionalId, final RepositoryCallback<Professional> cb) {
        db.collection(Constants.COL_PROFESSIONALS).document(professionalId).get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        cb.onSuccess(FirestoreMapper.toProfessional(doc));
                    } else {
                        cb.onError("Profil introuvable.");
                    }
                })
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    /** N'écrit que les champs modifiables ; isVerified et accountRole sont refusés par les règles. */
    public void updateProfile(final Professional professional, final RepositoryCallback<Professional> cb) {
        db.collection(Constants.COL_PROFESSIONALS).document(professional.getId())
                .update(FirestoreMapper.professionalProfileUpdate(professional))
                .addOnSuccessListener(v -> cb.onSuccess(professional))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }
}
