package dev.hazoe.springecom.model;

public enum Role {
    USER, ADMIN;

    public String asRole() {
        return name(); // ADMIN
    }
}

