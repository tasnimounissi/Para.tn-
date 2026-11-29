package com.paratn.professional.utils;

/**
 * Noms des collections et champs Firestore + clés d'Intent.
 * Centraliser ces textes évite les fautes de frappe : une erreur dans un nom de champ
 * ne produit AUCUNE erreur de compilation, seulement des données manquantes.
 */
public final class Constants {

    private Constants() {
    }

    // ---- Collections ----
    public static final String COL_PROFESSIONALS = "professionals";
    public static final String COL_SECRETARIATS = "secretariats";
    public static final String COL_TEAM = "team";                       // professionals/{id}/team
    public static final String COL_AUTHORIZATIONS = "authorizations";   // secretariats/{id}/authorizations
    public static final String COL_REQUESTS = "appointment_requests";
    public static final String COL_REQUEST_PRIVATE = "request_private";
    public static final String COL_APPOINTMENTS = "appointments";
    public static final String COL_CONVERSATIONS = "conversations";
    public static final String COL_MESSAGES = "messages";               // conversations/{id}/messages
    public static final String COL_NOTIFICATIONS = "notifications";
    public static final String COL_FCM_TOKENS = "fcm_tokens";

    // ---- Champs communs ----
    public static final String F_ID = "id";
    public static final String F_FIRST_NAME = "firstName";
    public static final String F_LAST_NAME = "lastName";
    public static final String F_EMAIL = "e-mail";
    public static final String F_PHONE = "phone";
    public static final String F_SPECIALTY = "specialty";
    public static final String F_CABINET_NAME = "cabinetName";
    public static final String F_ADDRESS = "address";
    public static final String F_PROFILE_IMAGE_URL = "profileImageUrl";
    public static final String F_ACCOUNT_ROLE = "accountRole";
    public static final String F_IS_VERIFIED = "isVerified";
    public static final String F_REGION = "region";

    // ---- Demandes ----
    public static final String F_PROFESSIONAL_ID = "professionalId";
    public static final String F_PATIENT_ID = "patientId";
    public static final String F_PATIENT_NAME = "patientName";
    public static final String F_PATIENT_PHONE = "patientPhone";
    public static final String F_PATIENT_EMAIL = "patientEmail";
    public static final String F_PATIENT_ADDRESS = "patientAddress";
    public static final String F_REQUESTED_SERVICE = "requestedService";
    public static final String F_REQUESTED_DATE = "requestedDate";
    public static final String F_PREFERRED_PERIOD = "preferredPeriod";
    public static final String F_APPOINTMENT_TYPE = "appointmentType";
    public static final String F_MESSAGE = "message";
    public static final String F_STATUS = "status";
    public static final String F_CREATED_AT = "createdAt";
    public static final String F_UPDATED_AT = "updatedAt";
    public static final String F_HANDLED_BY = "handledBy";
    public static final String F_PROPOSED_DATE = "proposedDate";
    public static final String F_PROPOSED_PERIOD = "proposedPeriod";
    public static final String F_PROPOSAL_STATUS = "proposalStatus";
    public static final String F_APPOINTMENT_ID = "appointmentId";
    public static final String F_IS_SAMPLE = "isSample";

    // ---- Notes internes ----
    public static final String F_NOTE = "note";
    public static final String F_UPDATED_BY = "updatedBy";
    public static final String F_UPDATED_BY_NAME = "updatedByName";
    public static final String F_UPDATED_BY_ROLE = "updatedByRole";

    // ---- Rendez-vous ----
    public static final String F_REQUEST_ID = "requestId";
    public static final String F_SERVICE = "service";
    public static final String F_START_DATE = "startDate";
    public static final String F_PERIOD = "period";
    public static final String F_CREATED_BY = "createdBy";
    public static final String STATUS_SCHEDULED = "SCHEDULED";

    // ---- Conversations / messages ----
    public static final String F_PARTICIPANTS = "participants";
    public static final String F_LAST_MESSAGE = "lastMessage";
    public static final String F_LAST_MESSAGE_AT = "lastMessageAt";
    public static final String F_UNREAD_PRO = "unreadForProfessional";
    public static final String F_UNREAD_PATIENT = "unreadForPatient";
    public static final String F_CONVERSATION_ID = "conversationId";
    public static final String F_SENDER_ID = "senderId";
    public static final String F_SENDER_ROLE = "senderRole";
    public static final String F_CONTENT = "content";
    public static final String F_TIMESTAMP = "timestamp";
    public static final String F_IS_READ = "isRead";
    public static final String ROLE_PATIENT = "PATIENT";

    // ---- Notifications ----
    public static final String F_TYPE = "type";
    public static final String F_TITLE = "title";
    public static final String F_BODY = "body";

    // ---- Équipe ----
    public static final String F_SECRETARY_ID = "secretaryId";
    public static final String F_ADDED_AT = "addedAt";

    // ---- FCM ----
    public static final String F_TOKEN = "token";

    // ---- Limites de validation ----
    public static final int MAX_MESSAGE_LENGTH = 2000;
    public static final int MAX_NOTE_LENGTH = 2000;

    // ---- Intents ----
    public static final String EXTRA_REQUEST_ID = "extra_request_id";
    public static final String EXTRA_CONVERSATION_ID = "extra_conversation_id";
    public static final String EXTRA_PATIENT_NAME = "extra_patient_name";
    public static final String EXTRA_SUBTITLE = "extra_subtitle";

    // ---- Notifications Android ----
    public static final String NOTIF_CHANNEL_ID = "paratn_requests";
}
