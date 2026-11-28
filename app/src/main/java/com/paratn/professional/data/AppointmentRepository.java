package com.paratn.professional.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.paratn.professional.models.AppointmentRequest;
import com.paratn.professional.models.RequestStatus;
import com.paratn.professional.utils.Constants;
import com.paratn.professional.utils.FirebaseErrorMapper;

import java.util.HashMap;
import java.util.Map;

/**
 * Création atomique d'un rendez-vous à partir d'une demande.
 *
 * ANTI-DOUBLON : l'identifiant du rendez-vous est EXACTEMENT l'identifiant de la demande
 * (appointments/{requestId}). Deux clics, deux appareils ou un secrétaire + le professionnel
 * ne peuvent donc jamais créer deux rendez-vous : le second voit que le document existe déjà.
 * La lecture + les deux écritures se font dans une TRANSACTION Firestore (tout ou rien).
 */
public class AppointmentRepository {

    private static final String OUTCOME_OK = "OK";
    private static final String OUTCOME_NOT_FOUND = "NOT_FOUND";
    private static final String OUTCOME_ALREADY = "ALREADY_ACCEPTED";
    private static final String OUTCOME_NOT_ALLOWED = "NOT_ALLOWED";

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public void acceptRequest(final String requestId, final String actorUid,
                              final RepositoryCallback<Void> cb) {
        final DocumentReference requestRef = db.collection(Constants.COL_REQUESTS).document(requestId);
        final DocumentReference appointmentRef = db.collection(Constants.COL_APPOINTMENTS).document(requestId);

        db.runTransaction(transaction -> {
            DocumentSnapshot req = transaction.get(requestRef);
            if (!req.exists()) return OUTCOME_NOT_FOUND;

            DocumentSnapshot existing = transaction.get(appointmentRef);
            RequestStatus status = RequestStatus.fromString(req.getString(Constants.F_STATUS));
            if (existing.exists() || status == RequestStatus.ACCEPTED) return OUTCOME_ALREADY;
            if (!status.isOpen()) return OUTCOME_NOT_ALLOWED;

            // Si le patient a accepté notre contre-proposition, on retient la date proposée.
            boolean useProposal = AppointmentRequest.PROPOSAL_ACCEPTED.equals(
                    req.getString(Constants.F_PROPOSAL_STATUS))
                    && req.getTimestamp(Constants.F_PROPOSED_DATE) != null;
            Timestamp start = useProposal
                    ? req.getTimestamp(Constants.F_PROPOSED_DATE)
                    : req.getTimestamp(Constants.F_REQUESTED_DATE);
            String period = useProposal
                    ? req.getString(Constants.F_PROPOSED_PERIOD)
                    : req.getString(Constants.F_PREFERRED_PERIOD);

            Map<String, Object> appointment = new HashMap<>();
            appointment.put(Constants.F_REQUEST_ID, requestId);
            appointment.put(Constants.F_PROFESSIONAL_ID, req.getString(Constants.F_PROFESSIONAL_ID));
            appointment.put(Constants.F_PATIENT_ID, req.getString(Constants.F_PATIENT_ID));
            appointment.put(Constants.F_PATIENT_NAME, req.getString(Constants.F_PATIENT_NAME));
            appointment.put(Constants.F_PATIENT_PHONE, req.getString(Constants.F_PATIENT_PHONE));
            appointment.put(Constants.F_SERVICE, req.getString(Constants.F_REQUESTED_SERVICE));
            appointment.put(Constants.F_START_DATE, start);
            appointment.put(Constants.F_PERIOD, period);
            appointment.put(Constants.F_APPOINTMENT_TYPE, req.getString(Constants.F_APPOINTMENT_TYPE));
            appointment.put(Constants.F_STATUS, Constants.STATUS_SCHEDULED);
            appointment.put(Constants.F_CREATED_BY, actorUid);
            appointment.put(Constants.F_CREATED_AT, FieldValue.serverTimestamp());

            Map<String, Object> requestUpdate = new HashMap<>();
            requestUpdate.put(Constants.F_STATUS, RequestStatus.ACCEPTED.name());
            requestUpdate.put(Constants.F_APPOINTMENT_ID, requestId);
            requestUpdate.put(Constants.F_UPDATED_AT, FieldValue.serverTimestamp());
            requestUpdate.put(Constants.F_HANDLED_BY, actorUid);

            transaction.set(appointmentRef, appointment);
            transaction.update(requestRef, requestUpdate);
            return OUTCOME_OK;
        }).addOnSuccessListener(outcome -> {
            switch (outcome) {
                case OUTCOME_OK:
                    cb.onSuccess(null);
                    break;
                case OUTCOME_ALREADY:
                    cb.onError("Cette demande a déjà été acceptée : aucun doublon n’a été créé.");
                    break;
                case OUTCOME_NOT_ALLOWED:
                    cb.onError("Cette demande ne peut plus être acceptée (déjà refusée ou clôturée).");
                    break;
                default:
                    cb.onError("Demande introuvable.");
            }
        }).addOnFailureListener(e -> cb.onError(FirebaseErrorMapper.map(e)));
    }
}
