package com.paratn.professional.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.paratn.professional.models.AppointmentRequest;
import com.paratn.professional.models.InternalNote;
import com.paratn.professional.models.PreferredPeriod;
import com.paratn.professional.models.RequestStatus;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FirebaseErrorMapper;
import com.paratn.professional.utils.SessionManager;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Accès Firestore aux demandes de rendez-vous et à leurs notes internes.
 *
 * Requête principale : appointment_requests WHERE professionalId == <cabinet actif>.
 * Un seul filtre d'égalité => aucun index composite à créer. Le tri par date et le filtre
 * par statut sont faits en mémoire (voir RequestsFragment) : plus simple et permet de
 * calculer les compteurs des puces sans requêtes supplémentaires.
 */
public class RequestRepository {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    /** Écoute en temps réel toutes les demandes du cabinet ; à arrêter avec registration.remove(). */
    public ListenerRegistration listenForProfessional(String professionalId,
                                                      final RealtimeListener<List<AppointmentRequest>> listener) {
        return db.collection(Constants.COL_REQUESTS)
                .whereEqualTo(Constants.F_PROFESSIONAL_ID, professionalId)
                .addSnapshotListener((snap, error) -> {
                    if (error != null) {
                        listener.onError(FirebaseErrorMapper.map(error));
                        return;
                    }
                    if (snap == null) return;
                    List<AppointmentRequest> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        list.add(FirestoreMapper.toRequest(d));
                    }
                    Collections.sort(list, new Comparator<AppointmentRequest>() {
                        @Override
                        public int compare(AppointmentRequest a, AppointmentRequest b) {
                            Date da = a.getCreatedAt();
                            Date dbb = b.getCreatedAt();
                            if (da == null && dbb == null) return 0;
                            if (da == null) return -1;   // écriture locale en attente = la plus récente
                            if (dbb == null) return 1;
                            return dbb.compareTo(da);   // récentes d'abord
                        }
                    });
                    listener.onChanged(list, snap.getMetadata().isFromCache());
                });
    }

    /** Écoute une seule demande (l'écran de détails se met à jour tout seul). */
    public ListenerRegistration listenById(String requestId, final RealtimeListener<AppointmentRequest> listener) {
        return db.collection(Constants.COL_REQUESTS).document(requestId)
                .addSnapshotListener((doc, error) -> {
                    if (error != null) {
                        listener.onError(FirebaseErrorMapper.map(error));
                        return;
                    }
                    if (doc == null || !doc.exists()) {
                        listener.onError("Cette demande n’existe plus.");
                        return;
                    }
                    listener.onChanged(FirestoreMapper.toRequest(doc), doc.getMetadata().isFromCache());
                });
    }

    /** Lit la note privée (collection séparée, invisible pour le patient). */
    public void getInternalNote(String requestId, final RepositoryCallback<InternalNote> cb) {
        db.collection(Constants.COL_REQUEST_PRIVATE).document(requestId).get()
                .addOnSuccessListener(doc -> cb.onSuccess(FirestoreMapper.toInternalNote(doc)))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    public void saveInternalNote(String requestId, String professionalId, String note,
                                 String authorUid, String authorName, String authorRole,
                                 final RepositoryCallback<Void> cb) {
        Map<String, Object> data = new HashMap<>();
        data.put(Constants.F_PROFESSIONAL_ID, professionalId);
        data.put(Constants.F_NOTE, note);
        data.put(Constants.F_UPDATED_BY, authorUid);
        data.put(Constants.F_UPDATED_BY_NAME, authorName);
        data.put(Constants.F_UPDATED_BY_ROLE, authorRole);
        data.put(Constants.F_UPDATED_AT, FieldValue.serverTimestamp());
        db.collection(Constants.COL_REQUEST_PRIVATE).document(requestId).set(data)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    // ------------------------------------------------------------------ décisions du cabinet

    /**
     * Change le statut (VIEWED, CONTACTED, REFUSED, CLOSED) après avoir vérifié la règle métier
     * "transition autorisée ?". ACCEPTED passe par AppointmentRepository.acceptRequest().
     * (Les règles Firestore re-vérifient la même chose côté serveur.)
     */
    public void changeStatus(AppointmentRequest request, RequestStatus target, RepositoryCallback<Void> cb) {
        if (target == RequestStatus.ACCEPTED) {
            cb.onError("Utilisez « Accepter le rendez-vous » pour accepter une demande.");
            return;
        }
        if (!request.getStatus().canTransitionTo(target)) {
            cb.onError("Changement de statut impossible : " + request.getStatus().getLabel()
                    + " → " + target.getLabel() + ".");
            return;
        }
        writeStatus(request.getId(), target, SessionManager.get().getUid(), cb);
    }

    /**
     * "Proposer une autre date" : la demande passe à CONTACTED avec proposalStatus = PENDING.
     * Elle n'est JAMAIS acceptée automatiquement : le patient doit répondre.
     */
    public void proposeNewDate(AppointmentRequest request, Date proposedDate, RepositoryCallback<Void> cb) {
        if (!request.getStatus().isOpen()) {
            cb.onError("Impossible de proposer une date : la demande est déjà traitée.");
            return;
        }
        if (proposedDate.before(new Date())) {
            cb.onError("La date proposée doit être dans le futur.");
            return;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(proposedDate);
        PreferredPeriod period = PreferredPeriod.fromHour(cal.get(Calendar.HOUR_OF_DAY));
        writeProposal(request.getId(), proposedDate, period, SessionManager.get().getUid(), cb);
    }

    private void writeStatus(String requestId, RequestStatus target, String actorUid,
                             final RepositoryCallback<Void> cb) {
        Map<String, Object> data = new HashMap<>();
        data.put(Constants.F_STATUS, target.name());
        data.put(Constants.F_UPDATED_AT, FieldValue.serverTimestamp());
        data.put(Constants.F_HANDLED_BY, actorUid);
        db.collection(Constants.COL_REQUESTS).document(requestId).update(data)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }

    private void writeProposal(String requestId, Date date, PreferredPeriod period, String actorUid,
                               final RepositoryCallback<Void> cb) {
        Map<String, Object> data = new HashMap<>();
        data.put(Constants.F_PROPOSED_DATE, new Timestamp(date));
        data.put(Constants.F_PROPOSED_PERIOD, period.name());
        data.put(Constants.F_PROPOSAL_STATUS, AppointmentRequest.PROPOSAL_PENDING);
        data.put(Constants.F_STATUS, RequestStatus.CONTACTED.name());
        data.put(Constants.F_UPDATED_AT, FieldValue.serverTimestamp());
        data.put(Constants.F_HANDLED_BY, actorUid);
        db.collection(Constants.COL_REQUESTS).document(requestId).update(data)
                .addOnSuccessListener(v -> cb.onSuccess(null))
                .addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }
}
