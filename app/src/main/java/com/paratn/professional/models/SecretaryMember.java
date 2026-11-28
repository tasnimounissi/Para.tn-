package com.paratn.professional.models;

/**
 * Compte secrétariat (document secretariats/{id}).
 */
public class SecretaryMember {
    private String id; // = UID Firebase Auth
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private AccountRole accountRole; // SECRETARIAT

    public SecretaryMember() {
        // Constructeur vide : le mapping se fait dans FirestoreMapper.
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public AccountRole getAccountRole() {
        return accountRole;
    }

    public void setAccountRole(AccountRole accountRole) {
        this.accountRole = accountRole;
    }

    public String getFullName() {
        return ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
    }
}
