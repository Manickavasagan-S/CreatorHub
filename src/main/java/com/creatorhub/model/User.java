package com.creatorhub.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "users")
public class User {
    @Id
    private String id;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(unique = true, length = 60)
    private String username;
    @Column(unique = true)
    private String email;
    @JsonIgnore
    private String passwordHash;
    @Column(nullable = false)
    private String role;
    private boolean verified;
    private boolean disabled;
    @Column(length = 1000)
    private String bio;
}
