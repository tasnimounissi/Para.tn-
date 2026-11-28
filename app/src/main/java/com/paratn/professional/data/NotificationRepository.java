package com.paratn.professional.data;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;
import com.paratn.professional.models.AppNotification;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FirebaseErrorMapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Notifications internes (cloche) + enregistrement du jeton FCM.
 * Les notifications sont CRÉÉES par un backend de confiance (Cloud Functions) ou l'application
 * patient ; ici on les lit et on les marque comme lues.
 */
public class NotificationRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public ListenerRegistration listenForProfessional(String professionalId,
                                                      final RealtimeListener<List<AppNotification>> listener) {
        return db.collection(Constants.COL_NOTIFICATIONS)
                .whereEqualTo(Constants.F_PROFESSIONAL_ID, professionalId)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) {
                        listener.onError(FirebaseErrorMapper.map(error));
                        return;
                    }
                    if (snap == null) return;
                    List<AppNotification> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        list.add(FirestoreMapper.toNotification(d));
                    }
                    Collections.sort(list, new Comparator<AppNotification>() {
                        @Override
                        public int compare(AppNotification a, AppNotification b) {
                            Date da = a.getCreatedAt();
                            Date dbb = b.getCreatedAt();
                            if (da == null && dbb == null) return 0;
                            if (da == null) return -1;
                            if (dbb == null) return 1;
                            return dbb.compareTo(da);
                        }
                    });
                    listener.onChanged(list, snap.getMetadata().isFromCache());
                });
    }

    public void markAllAsRead(List<AppNotification> notifications) {
        WriteBatch batch = db.batch();
        boolean any = false;
        for (AppNotification n : notifications) {
            if (!n.isRead()) {
                batch.update(db.collection(Constants.COL_NOTIFICATIONS).document(n.getId()),
                        Constants.F_IS_READ, true);
                any = true;
            }
        }
        if (any) batch.commit();
    }

    /** Enregistre le jeton FCM de l'appareil : fcm_tokens/{uid}. Utilisé par un backend pour envoyer des push. */
    public void saveFcmToken(String uid, String professionalId, String token) {
        Map<String, Object> data = new HashMap<>();
        data.put(Constants.F_TOKEN, token);
        data.put(Constants.F_PROFESSIONAL_ID, professionalId);
        data.put(Constants.F_UPDATED_AT, FieldValue.serverTimestamp());
        db.collection(Constants.COL_FCM_TOKENS).document(uid).set(data);
    }

    /** À la déconnexion : supprime le jeton pour ne plus recevoir les push de ce compte sur cet appareil. */
    public void deleteFcmToken(String uid, final Runnable whenDone) {
        db.collection(Constants.COL_FCM_TOKENS).document(uid).delete()
                .addOnCompleteListener(task -> whenDone.run());
    }
}
