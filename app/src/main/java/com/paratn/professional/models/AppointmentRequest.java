package com.paratn.professional.models;

import java.util.Date;

/**
 * Demande de rendez-vous envoyée par un patient (document appointment_requests/{id}).
 */
public class AppointmentRequest {
    private String id;
    private String patientId;
    private String professionalId;
    private String patientName;
    private String patientPhone;
    private String patientEmail;
    private String patientAddress; // adresse pour les visites à domicile
    private String requestedService;
    private Date requestedDate;
    private PreferredPeriod preferredPeriod;
    private AppointmentType appointmentType;
    private String message;
    private RequestStatus status;
    private Date createdAt;
    private String internalNote; // chargée depuis request_private/{id}, jamais lue par le patient
    private String internalNoteAuthor;
    private Date internalNoteUpdatedAt;
    private Date proposedDate; // contre-proposition du professionnel
    private PreferredPeriod proposedPeriod;
    private String proposalStatus; // PENDING / ACCEPTED_BY_PATIENT / DECLINED_BY_PATIENT
    private String appointmentId; // renseigné quand la demande est acceptée

    public AppointmentRequest() {
        // Constructeur vide : le mapping se fait dans FirestoreMapper.
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getProfessionalId() {
        return professionalId;
    }

    public void setProfessionalId(String professionalId) {
        this.professionalId = professionalId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getPatientPhone() {
        return patientPhone;
    }

    public void setPatientPhone(String patientPhone) {
        this.patientPhone = patientPhone;
    }

    public String getPatientEmail() {
        return patientEmail;
    }

    public void setPatientEmail(String patientEmail) {
        this.patientEmail = patientEmail;
    }

    public String getPatientAddress() {
        return patientAddress;
    }

    public void setPatientAddress(String patientAddress) {
        this.patientAddress = patientAddress;
    }

    public String getRequestedService() {
        return requestedService;
    }

    public void setRequestedService(String requestedService) {
        this.requestedService = requestedService;
    }

    public Date getRequestedDate() {
        return requestedDate;
    }

    public void setRequestedDate(Date requestedDate) {
        this.requestedDate = requestedDate;
    }

    public PreferredPeriod getPreferredPeriod() {
        return preferredPeriod;
    }

    public void setPreferredPeriod(PreferredPeriod preferredPeriod) {
        this.preferredPeriod = preferredPeriod;
    }

    public AppointmentType getAppointmentType() {
        return appointmentType;
    }

    public void setAppointmentType(AppointmentType appointmentType) {
        this.appointmentType = appointmentType;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public String getInternalNote() {
        return internalNote;
    }

    public void setInternalNote(String internalNote) {
        this.internalNote = internalNote;
    }

    public String getInternalNoteAuthor() {
        return internalNoteAuthor;
    }

    public void setInternalNoteAuthor(String internalNoteAuthor) {
        this.internalNoteAuthor = internalNoteAuthor;
    }

    public Date getInternalNoteUpdatedAt() {
        return internalNoteUpdatedAt;
    }

    public void setInternalNoteUpdatedAt(Date internalNoteUpdatedAt) {
        this.internalNoteUpdatedAt = internalNoteUpdatedAt;
    }

    public Date getProposedDate() {
        return proposedDate;
    }

    public void setProposedDate(Date proposedDate) {
        this.proposedDate = proposedDate;
    }

    public PreferredPeriod getProposedPeriod() {
        return proposedPeriod;
    }

    public void setProposedPeriod(PreferredPeriod proposedPeriod) {
        this.proposedPeriod = proposedPeriod;
    }

    public String getProposalStatus() {
        return proposalStatus;
    }

    public void setProposalStatus(String proposalStatus) {
        this.proposalStatus = proposalStatus;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public void setAppointmentId(String appointmentId) {
        this.appointmentId = appointmentId;
    }

    public static final String PROPOSAL_PENDING = "PENDING";
    public static final String PROPOSAL_ACCEPTED = "ACCEPTED_BY_PATIENT";
    public static final String PROPOSAL_DECLINED = "DECLINED_BY_PATIENT";

    /** Court identifiant lisible affiché dans l'interface (ex. #RDV-A1B2C3). */
    public String getShortId() {
        if (id == null) return "#RDV";
        String clean = id.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
        return "#RDV-" + (clean.length() > 6 ? clean.substring(0, 6) : clean);
    }
}
