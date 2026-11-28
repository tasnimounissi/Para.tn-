package com.paratn.professional.models;

import java.util.Date;

/**
 * Note interne privée (document request_private/{requestId}).
 */
public class InternalNote {
    private String note;
    private String updatedByName;
    private String updatedByRole;
    private Date updatedAt;

    public InternalNote() {
        // Constructeur vide : le mapping se fait dans FirestoreMapper.
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getUpdatedByName() {
        return updatedByName;
    }

    public void setUpdatedByName(String updatedByName) {
        this.updatedByName = updatedByName;
    }

    public String getUpdatedByRole() {
        return updatedByRole;
    }

    public void setUpdatedByRole(String updatedByRole) {
        this.updatedByRole = updatedByRole;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }
}
