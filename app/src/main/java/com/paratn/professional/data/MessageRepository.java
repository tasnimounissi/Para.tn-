package com.paratn.professional.data;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.paratn.professional.models.Message;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FirebaseErrorMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Messages d'une conversation : lecture temps réel, envoi, marquage "lu". */
public class MessageRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private DocumentReference conversationRef(String conversationId) {
        return db.collection(Constants.COL_CONVERSATIONS).document(conversationId);
    }

    /** Messages triés par date croissante (orderBy sur un seul champ : index automatique). */
    public ListenerRegistration listenMessages(final String conversationId,
                                               final RealtimeListener<List<Message>> listener) {
        return conversationRef(conversationId).collection(Constants.COL_MESSAGES)
                .orderBy(Constants.F_TIMESTAMP, Query.Direction.ASCENDING)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) {
                        listener.onError(FirebaseErrorMapper.map(error));
                        return;
                    }
                    if (snap == null) return;
                    List<Message> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        list.add(FirestoreMapper.toMessage(d, conversationId));
                    }
                    listener.onChanged(list, snap.getMetadata().isFromCache());
                });
    }

    /**
     * Envoie un message ET met à jour l'aperçu de la conversation dans un batch atomique.
     */
    public void sendMessage(String conversationId, String content, String senderId, String senderRole,
                            final RepositoryCallback<Void> cb) {
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            cb.onError("Le message est vide.");
            return;
        }
        if (text.length() > Constants.MAX_MESSAGE_LENGTH) {
            cb.onError("Le message est trop long (" + Constants.MAX_MESSAGE_LENGTH + " caractères maximum).");
            return;
        }
        DocumentReference convRef = conversationRef(conversationId);
        DocumentReference msgRef = convRef.collection(Constants.COL_MESSAGES).document(); // id généré

        Map<String, Object> msg = new HashMap<>();
        msg.put(Constants.F_CONVERSATION_ID, conversationId);
        msg.put(Constants.F_SENDER_ID, senderId);
        msg.put(Constants.F_SENDER_ROLE, senderRole);
        msg.put(Constants.F_CONTENT, text);
        msg.put(Constants.F_TIMESTAMP, FieldValue.serverTimestamp());
        msg.put(Constants.F_IS_READ, false);

        Map<String, Object> convUpdate = new HashMap<>();
        convUpdate.put(Constants.F_LAST_MESSAGE, text.length() > 120 ? text.substring(0, 120) : text);
        convUpdate.put(Constants.F_LAST_MESSAGE_AT, FieldValue.serverTimestamp());
        convUpdate.put(Constants.F_UNREAD_PATIENT, FieldValue.increment(1));

        WriteBatch batch = db.batch();
        batch.set(msgRef, msg);
        batch.update(convRef, convUpdate);
        batch.commit()
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    /** Marque comme lus les messages du patient et remet le compteur du cabinet à zéro. */
    public void markIncomingAsRead(final String conversationId) {
        final DocumentReference convRef = conversationRef(conversationId);
        convRef.collection(Constants.COL_MESSAGES)
                .whereEqualTo(Constants.F_SENDER_ROLE, Constants.ROLE_PATIENT)
                .whereEqualTo(Constants.F_IS_READ, false)
                .limit(400)
                .get()
                .addOnSuccessListener(snap -> {
                    WriteBatch batch = db.batch();
                    for (QueryDocumentSnapshot d : snap) {
                        batch.update(d.getReference(), Constants.F_IS_READ, true);
                    }
                    batch.update(convRef, Constants.F_UNREAD_PRO, 0);
                    batch.commit(); // silencieux : un échec n'empêche pas de lire la conversation
                });
    }
}
