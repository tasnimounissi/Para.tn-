package com.paratn.professional.models;

import java.util.Date;

/**
 * Message d'une conversation (document conversations/{id}/messages/{id}).
 */
public class Message {
    private String id;
    private String conversationId;
    private String senderId;
    private String senderRole; // PATIENT / PROFESSIONAL / SECRETARIAT
    private String content;
    private Date timestamp;
    private boolean isRead;
    private boolean pending; // vrai tant que le serveur n'a pas confirmé l'écriture

    public Message() {
        // Constructeur vide : le mapping se fait dans FirestoreMapper.
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderRole() {
        return senderRole;
    }

    public void setSenderRole(String senderRole) {
        this.senderRole = senderRole;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean isRead) {
        this.isRead = isRead;
    }

    public boolean isPending() {
        return pending;
    }

    public void setPending(boolean pending) {
        this.pending = pending;
    }

    /** Les messages du patient sont à gauche, ceux de l'équipe du cabinet à droite. */
    public boolean isFromPatient() {
        return "PATIENT".equals(senderRole);
    }
}
