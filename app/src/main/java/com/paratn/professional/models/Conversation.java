package com.paratn.professional.models;

import java.util.Date;

/**
 * Fil de discussion patient-professionnel (document conversations/{id}).
 */
public class Conversation {
    private String id; // professionalId_patientId
    private String professionalId;
    private String patientId;
    private String patientName;
    private String requestId;
    private String lastMessage;
    private Date lastMessageAt;
    private int unreadForProfessional;
    private int unreadForPatient;

    public Conversation() {
        // Constructeur vide : le mapping se fait dans FirestoreMapper.
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProfessionalId() {
        return professionalId;
    }

    public void setProfessionalId(String professionalId) {
        this.professionalId = professionalId;
    }

    public String getPatientId() {
        return patientId;
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getLastMessage() {
        return lastMessage;
    }

    public void setLastMessage(String lastMessage) {
        this.lastMessage = lastMessage;
    }

    public Date getLastMessageAt() {
        return lastMessageAt;
    }

    public void setLastMessageAt(Date lastMessageAt) {
        this.lastMessageAt = lastMessageAt;
    }

    public int getUnreadForProfessional() {
        return unreadForProfessional;
    }

    public void setUnreadForProfessional(int unreadForProfessional) {
        this.unreadForProfessional = unreadForProfessional;
    }

    public int getUnreadForPatient() {
        return unreadForPatient;
    }

    public void setUnreadForPatient(int unreadForPatient) {
        this.unreadForPatient = unreadForPatient;
    }
}
