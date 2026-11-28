package com.paratn.professional;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.paratn.professional.data.NotificationRepository;
import com.paratn.professional.utils.NotificationHelper;
import com.paratn.professional.utils.SessionManager;

/**
 * Reçoit les notifications push FCM.
 *
 * - onNewToken : Firebase change parfois le jeton de l'appareil ; on l'enregistre dans Firestore
 *   pour qu'un backend (Cloud Functions) sache à qui envoyer.
 * - onMessageReceived : appelée quand l'application est au premier plan (en arrière-plan,
 *   Android affiche lui-même les messages de type "notification").
 *
 * L'ENVOI des push nécessite un backend : voir docs/SECURITY_AND_BACKEND.md.
 */
public class ParaFirebaseMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        SessionManager session = SessionManager.get();
        if (session.isReady()) {
            new NotificationRepository().saveFcmToken(session.getUid(), session.getActingProfessionalId(), token);
        }
        // Sinon : le jeton sera enregistré à la prochaine connexion (MainActivity).
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        String title = "Para.tn Pro";
        String body = "";
        if (message.getNotification() != null) {
            if (message.getNotification().getTitle() != null) title = message.getNotification().getTitle();
            if (message.getNotification().getBody() != null) body = message.getNotification().getBody();
        } else if (message.getData().containsKey("body")) {
            if (message.getData().containsKey("title")) title = message.getData().get("title");
            body = message.getData().get("body");
        }
        NotificationHelper.show(this, title, body);
    }
}
