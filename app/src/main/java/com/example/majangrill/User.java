package com.example.majangrill;

/** One row of the Users table, without the password hash. */
public class User {

    private final long id;
    private final String fullName;
    private final String role;

    public User(long id, String fullName, String role) {
        this.id = id;
        this.fullName = fullName;
        this.role = role;
    }

    public long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    public boolean isManager() {
        return "manager".equals(role);
    }
}
