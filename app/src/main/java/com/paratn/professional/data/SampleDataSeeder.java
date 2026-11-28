package com.paratn.professional.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FirebaseErrorMapper;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * DONNÉES D'EXEMPLE POUR LE DÉVELOPPEMENT UNIQUEMENT.
 *
 * - N'est appelée que si BuildConfig.DEBUG est vrai (bouton dans Paramètres, build debug).
 * - Tous les documents portent isSample = true et des identifiants "sample_*" :
 *   ils ne se mélangent jamais avec de vraies données et se suppriment facilement.
 * - Nécessite d'activer le bloc "DEV ONLY" de firestore.rules (désactivé par défaut,
 *   car en production un professionnel ne doit pas pouvoir fabriquer des demandes).
 * - Les noms/téléphones/e-mails sont fictifs (numéros +216 20 000 0xx, domaine example.com).
 */
public class SampleDataSeeder {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    private static Date minutesAgo(int minutes) {
        return new Date(System.currentTimeMillis() - minutes * 60000L);
    }

    private static Date inDays(int days, int hour, int minute) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, days);
        c.set(Calendar.HOUR_OF_DAY, hour);
        c.set(Calendar.MINUTE, minute);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    private Map<String, Object> request(String professionalId, int n, String name, String service,
                                        Date requestedDate, String period, String type, String address,
                                        String status, String message, Date createdAt) {
        Map<String, Object> m = new HashMap<>();
        m.put(Constants.F_PROFESSIONAL_ID, professionalId);
        m.put(Constants.F_PATIENT_ID, "sample_patient_" + n);
        m.put(Constants.F_PATIENT_NAME, name);
        m.put(Constants.F_PATIENT_PHONE, "+216 20 000 00" + n);
        m.put(Constants.F_PATIENT_EMAIL, "patient" + n + "@example.com");
        m.put(Constants.F_PATIENT_ADDRESS, address);
        m.put(Constants.F_REQUESTED_SERVICE, service);
        m.put(Constants.F_REQUESTED_DATE, new Timestamp(requestedDate));
        m.put(Constants.F_PREFERRED_PERIOD, period);
        m.put(Constants.F_APPOINTMENT_TYPE, type);
        m.put(Constants.F_MESSAGE, message);
        m.put(Constants.F_STATUS, status);
        m.put(Constants.F_CREATED_AT, new Timestamp(createdAt));
        m.put(Constants.F_IS_SAMPLE, true);
        return m;
    }

    public void seed(String professionalId, final RepositoryCallback<Integer> cb) {
        WriteBatch batch = db.batch();

        Object[][] rows = {
                {1, "Mohamed Ali Ben Salem", "Rééducation post-opératoire (ligamentoplastie du genou)",
                        inDays(1, 9, 0), "MORNING", "CABINET", "", "NEW",
                        "Bonjour, j’ai une ordonnance pour 20 séances. Douleurs à l’appui depuis l’intervention.", 18},
                {2, "Sarra Mansouri", "Kinésithérapie respiratoire pédiatrique (bébé de 6 mois)",
                        inDays(2, 15, 30), "AFTERNOON", "HOME", "Ariana Centre, Rue Habib Bourguiba", "CONTACTED",
                        "Bébé enrhumé depuis 4 jours, le pédiatre a prescrit des séances.", 1500},
                {3, "Kamel Trabelsi", "Lumbago aigu — séance de physiothérapie",
                        inDays(3, 17, 30), "EVENING", "CABINET", "", "VIEWED",
                        "Douleur lombaire depuis ce matin, disponible en fin de journée.", 240},
                {4, "Amira Jaziri", "Drainage lymphatique manuel (membres inférieurs)",
                        inDays(5, 10, 0), "MORNING", "CABINET", "", "REFUSED",
                        "Séances recommandées par mon médecin traitant.", 4300},
                {5, "Ines Gharbi", "Bilan orthophonique (retard de langage)",
                        inDays(4, 14, 0), "AFTERNOON", "CABINET", "", "NEW",
                        "Mon fils de 4 ans parle peu. Pouvons-nous prévoir un bilan ?", 55},
        };
        for (Object[] r : rows) {
            int n = (Integer) r[0];
            Map<String, Object> data = request(professionalId, n, (String) r[1], (String) r[2],
                    (Date) r[3], (String) r[4], (String) r[5], (String) r[6], (String) r[7],
                    (String) r[8], minutesAgo((Integer) r[9]));
            batch.set(db.collection(Constants.COL_REQUESTS).document("sample_req_" + n), data);
        }

        // Une conversation d'exemple avec 3 messages (patient 1).
        String convId = ConversationRepository.buildConversationId(professionalId, "sample_patient_1");
        Map<String, Object> conv = new HashMap<>();
        conv.put(Constants.F_PROFESSIONAL_ID, professionalId);
        conv.put(Constants.F_PATIENT_ID, "sample_patient_1");
        conv.put(Constants.F_PATIENT_NAME, "Mohamed Ali Ben Salem");
        conv.put(Constants.F_REQUEST_ID, "sample_req_1");
        conv.put(Constants.F_PARTICIPANTS, Arrays.asList(professionalId, "sample_patient_1"));
        conv.put(Constants.F_LAST_MESSAGE, "Oui tout à fait, attelle bloquée à 30 degrés pour le moment.");
        conv.put(Constants.F_LAST_MESSAGE_AT, new Timestamp(minutesAgo(10)));
        conv.put(Constants.F_UNREAD_PRO, 1);
        conv.put(Constants.F_UNREAD_PATIENT, 0);
        conv.put(Constants.F_CREATED_AT, FieldValue.serverTimestamp());
        conv.put(Constants.F_IS_SAMPLE, true);
        batch.set(db.collection(Constants.COL_CONVERSATIONS).document(convId), conv);

        String[][] msgs = {
                {"m1", "PATIENT", "Bonjour, je fais suite à ma demande de rendez-vous pour ma rééducation du genou.", "40"},
                {"m2", "PROFESSIONAL", "Bonjour, bien reçu. Avez-vous une attelle articulée prescrite ?", "25"},
                {"m3", "PATIENT", "Oui tout à fait, attelle bloquée à 30 degrés pour le moment.", "10"},
        };
        for (String[] m : msgs) {
            Map<String, Object> md = new HashMap<>();
            md.put(Constants.F_CONVERSATION_ID, convId);
            md.put(Constants.F_SENDER_ID, "PATIENT".equals(m[1]) ? "sample_patient_1" : professionalId);
            md.put(Constants.F_SENDER_ROLE, m[1]);
            md.put(Constants.F_CONTENT, m[2]);
            md.put(Constants.F_TIMESTAMP, new Timestamp(minutesAgo(Integer.parseInt(m[3]))));
            md.put(Constants.F_IS_READ, !"m3".equals(m[0]));
            md.put(Constants.F_IS_SAMPLE, true);
            batch.set(db.collection(Constants.COL_CONVERSATIONS).document(convId)
                    .collection(Constants.COL_MESSAGES).document(m[0]), md);
        }

        batch.commit()
                .addOnSuccessListener(v -> cb.onSuccess(rows.length))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)
                        + " (Avez-vous activé le bloc DEV ONLY dans firestore.rules ?)"));
    }
}
