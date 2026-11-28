package com.paratn.professional.data;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.paratn.professional.models.AppointmentRequest;
import com.paratn.professional.models.Conversation;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FirebaseErrorMapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Liste des conversations du cabinet + création (une conversation par couple professionnel/patient). */
public class ConversationRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    /** Identifiant déterministe : retrouver/créer la même conversation sans doublon. */
    public static String buildConversationId(String professionalId, String patientId) {
        return professionalId + "_" + patientId;
    }

    public ListenerRegistration listenForProfessional(String professionalId,
                                                      final RealtimeListener<List<Conversation>> listener) {
        return db.collection(Constants.COL_CONVERSATIONS)
                .whereEqualTo(Constants.F_PROFESSIONAL_ID, professionalId)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) {
                        listener.onError(FirebaseErrorMapper.map(error));
                        return;
                    }
                    if (snap == null) return;
                    List<Conversation> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        list.add(FirestoreMapper.toConversation(d));
                    }
                    Collections.sort(list, new Comparator<Conversation>() {
                        @Override
                        public int compare(Conversation a, Conversation b) {
                            Date da = a.getLastMessageAt();
                            Date dbb = b.getLastMessageAt();
                            if (da == null && dbb == null) return 0;
                            if (da == null) return -1;
                            if (dbb == null) return 1;
                            return dbb.compareTo(da);
                        }
                    });
                    listener.onChanged(list, snap.getMetadata().isFromCache());
                });
    }

    /**
     * Retourne l'id de la conversation avec le patient de cette demande ; la crée si besoin.
     * Transaction : si deux personnes cliquent en même temps, une seule création a lieu.
     */
    public void getOrCreateForRequest(final AppointmentRequest request, final RepositoryCallback<String> cb) {
        if (request.getPatientId() == null || request.getPatientId().isEmpty()) {
            cb.onError("Cette demande n’est associée à aucun compte patient.");
            return;
        }
        final String convId = buildConversationId(request.getProfessionalId(), request.getPatientId());
        final DocumentReference ref = db.collection(Constants.COL_CONVERSATIONS).document(convId);

        db.runTransaction(transaction -> {
            DocumentSnapshot snap = transaction.get(ref);
            if (!snap.exists()) {
                Map<String, Object> data = new HashMap<>();
                data.put(Constants.F_PROFESSIONAL_ID, request.getProfessionalId());
                data.put(Constants.F_PATIENT_ID, request.getPatientId());
                data.put(Constants.F_PATIENT_NAME, request.getPatientName());
                data.put(Constants.F_REQUEST_ID, request.getId());
                data.put(Constants.F_PARTICIPANTS,
                        Arrays.asList(request.getProfessionalId(), request.getPatientId()));
                data.put(Constants.F_LAST_MESSAGE, "");
                data.put(Constants.F_LAST_MESSAGE_AT, FieldValue.serverTimestamp());
                data.put(Constants.F_UNREAD_PRO, 0);
                data.put(Constants.F_UNREAD_PATIENT, 0);
                data.put(Constants.F_CREATED_AT, FieldValue.serverTimestamp());
                transaction.set(ref, data);
            }
            return convId;
        }).addOnSuccessListener(id -> cb.onSuccess(id))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }
}
