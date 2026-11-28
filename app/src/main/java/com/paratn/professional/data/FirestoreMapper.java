package com.paratn.professional.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.paratn.professional.models.AccountRole;
import com.paratn.professional.models.AppNotification;
import com.paratn.professional.models.AppointmentRequest;
import com.paratn.professional.models.AppointmentType;
import com.paratn.professional.models.Conversation;
import com.paratn.professional.models.InternalNote;
import com.paratn.professional.models.Message;
import com.paratn.professional.models.PreferredPeriod;
import com.paratn.professional.models.Professional;
import com.paratn.professional.models.RequestStatus;
import com.paratn.professional.models.SecretaryMember;
import com.paratn.professional.utils.Constants;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Convertit les documents Firestore (Map de champs) en objets Java, et inversement.
 *
 * Pourquoi à la main plutôt que snapshot.toObject(Classe.class) ?
 *  - contrôle total des noms de champs (isVerified, isRead...)
 *  - valeurs par défaut sûres si un champ manque (aucun plantage)
 *  - pas de réflexion : on voit exactement ce qui est lu.
 */
public final class FirestoreMapper {

    private FirestoreMapper() {
    }

    // ---------- Aides ----------

    /** Date d'un champ Timestamp ; ESTIMATE donne une valeur provisoire pour serverTimestamp() en attente. */
    static Date date(DocumentSnapshot d, String field) {
        Timestamp t = d.getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return t == null ? null : t.toDate();
    }

    static boolean bool(DocumentSnapshot d, String field) {
        Boolean b = d.getBoolean(field);
        return b != null && b;
    }

    static int integer(DocumentSnapshot d, String field) {
        Long l = d.getLong(field);
        return l == null ? 0 : l.intValue();
    }

    static String str(DocumentSnapshot d, String field) {
        String s = d.getString(field);
        return s == null ? "" : s;
    }

    // ---------- Professional ----------

    public static Professional toProfessional(DocumentSnapshot d) {
        Professional p = new Professional();
        p.setId(d.getId());
        p.setFirstName(str(d, Constants.F_FIRST_NAME));
        p.setLastName(str(d, Constants.F_LAST_NAME));
        p.setEmail(str(d, Constants.F_EMAIL));
        p.setPhone(str(d, Constants.F_PHONE));
        p.setSpecialty(str(d, Constants.F_SPECIALTY));
        p.setCabinetName(str(d, Constants.F_CABINET_NAME));
        p.setAddress(str(d, Constants.F_ADDRESS));
        p.setProfileImageUrl(str(d, Constants.F_PROFILE_IMAGE_URL));
        AccountRole role = AccountRole.fromString(d.getString(Constants.F_ACCOUNT_ROLE));
        p.setAccountRole(role == null ? AccountRole.PROFESSIONAL : role);
        p.setVerified(bool(d, Constants.F_IS_VERIFIED));
        return p;
    }

    /** Seuls les champs modifiables par le professionnel (les règles refusent le reste). */
    public static Map<String, Object> professionalProfileUpdate(Professional p) {
        Map<String, Object> m = new HashMap<>();
        m.put(Constants.F_FIRST_NAME, p.getFirstName());
        m.put(Constants.F_LAST_NAME, p.getLastName());
        m.put(Constants.F_PHONE, p.getPhone());
        m.put(Constants.F_SPECIALTY, p.getSpecialty());
        m.put(Constants.F_CABINET_NAME, p.getCabinetName());
        m.put(Constants.F_ADDRESS, p.getAddress());
        m.put(Constants.F_PROFILE_IMAGE_URL, p.getProfileImageUrl());
        return m;
    }

    // ---------- Secrétariat ----------

    public static SecretaryMember toSecretary(DocumentSnapshot d) {
        SecretaryMember s = new SecretaryMember();
        s.setId(d.getId());
        s.setFirstName(str(d, Constants.F_FIRST_NAME));
        s.setLastName(str(d, Constants.F_LAST_NAME));
        s.setEmail(str(d, Constants.F_EMAIL));
        s.setPhone(str(d, Constants.F_PHONE));
        s.setAccountRole(AccountRole.SECRETARIAT);
        return s;
    }

    /** Document professionals/{pro}/team/{secretaire} : copie légère du secrétaire. */
    public static SecretaryMember teamDocToSecretary(DocumentSnapshot d) {
        SecretaryMember s = toSecretary(d);
        String sid = d.getString(Constants.F_SECRETARY_ID);
        s.setId(sid == null ? d.getId() : sid);
        return s;
    }

    // ---------- Demande ----------

    public static AppointmentRequest toRequest(DocumentSnapshot d) {
        AppointmentRequest r = new AppointmentRequest();
        r.setId(d.getId());
        r.setPatientId(str(d, Constants.F_PATIENT_ID));
        r.setProfessionalId(str(d, Constants.F_PROFESSIONAL_ID));
        r.setPatientName(str(d, Constants.F_PATIENT_NAME));
        r.setPatientPhone(str(d, Constants.F_PATIENT_PHONE));
        r.setPatientEmail(str(d, Constants.F_PATIENT_EMAIL));
        r.setPatientAddress(str(d, Constants.F_PATIENT_ADDRESS));
        r.setRequestedService(str(d, Constants.F_REQUESTED_SERVICE));
        r.setRequestedDate(date(d, Constants.F_REQUESTED_DATE));
        r.setPreferredPeriod(PreferredPeriod.fromString(d.getString(Constants.F_PREFERRED_PERIOD)));
        r.setAppointmentType(AppointmentType.fromString(d.getString(Constants.F_APPOINTMENT_TYPE)));
        r.setMessage(str(d, Constants.F_MESSAGE));
        r.setStatus(RequestStatus.fromString(d.getString(Constants.F_STATUS)));
        r.setCreatedAt(date(d, Constants.F_CREATED_AT));
        r.setProposedDate(date(d, Constants.F_PROPOSED_DATE));
        r.setProposedPeriod(PreferredPeriod.fromString(d.getString(Constants.F_PROPOSED_PERIOD)));
        String proposal = d.getString(Constants.F_PROPOSAL_STATUS);
        r.setProposalStatus(proposal);
        r.setAppointmentId(d.getString(Constants.F_APPOINTMENT_ID));
        return r;
    }

    public static InternalNote toInternalNote(DocumentSnapshot d) {
        InternalNote n = new InternalNote();
        if (d != null && d.exists()) {
            n.setNote(str(d, Constants.F_NOTE));
            n.setUpdatedByName(str(d, Constants.F_UPDATED_BY_NAME));
            n.setUpdatedByRole(str(d, Constants.F_UPDATED_BY_ROLE));
            n.setUpdatedAt(date(d, Constants.F_UPDATED_AT));
        } else {
            n.setNote("");
        }
        return n;
    }

    // ---------- Conversation / message ----------

    public static Conversation toConversation(DocumentSnapshot d) {
        Conversation c = new Conversation();
        c.setId(d.getId());
        c.setProfessionalId(str(d, Constants.F_PROFESSIONAL_ID));
        c.setPatientId(str(d, Constants.F_PATIENT_ID));
        c.setPatientName(str(d, Constants.F_PATIENT_NAME));
        c.setRequestId(str(d, Constants.F_REQUEST_ID));
        c.setLastMessage(str(d, Constants.F_LAST_MESSAGE));
        c.setLastMessageAt(date(d, Constants.F_LAST_MESSAGE_AT));
        c.setUnreadForProfessional(integer(d, Constants.F_UNREAD_PRO));
        c.setUnreadForPatient(integer(d, Constants.F_UNREAD_PATIENT));
        return c;
    }

    public static Message toMessage(DocumentSnapshot d, String conversationId) {
        Message m = new Message();
        m.setId(d.getId());
        m.setConversationId(conversationId);
        m.setSenderId(str(d, Constants.F_SENDER_ID));
        m.setSenderRole(str(d, Constants.F_SENDER_ROLE));
        m.setContent(str(d, Constants.F_CONTENT));
        m.setTimestamp(date(d, Constants.F_TIMESTAMP));
        m.setRead(bool(d, Constants.F_IS_READ));
        m.setPending(d.getMetadata().hasPendingWrites());
        return m;
    }

    // ---------- Notification ----------

    public static AppNotification toNotification(DocumentSnapshot d) {
        AppNotification n = new AppNotification();
        n.setId(d.getId());
        n.setProfessionalId(str(d, Constants.F_PROFESSIONAL_ID));
        n.setType(str(d, Constants.F_TYPE));
        n.setTitle(str(d, Constants.F_TITLE));
        n.setBody(str(d, Constants.F_BODY));
        n.setRequestId(str(d, Constants.F_REQUEST_ID));
        n.setRead(bool(d, Constants.F_IS_READ));
        n.setCreatedAt(date(d, Constants.F_CREATED_AT));
        return n;
    }
}
