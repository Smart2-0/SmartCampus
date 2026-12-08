package com.smartcampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "filieres")
public class Filiere {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 120)
    private String intitule;

    @Column(length = 500)
    private String description;

    protected Filiere() { }

    public Filiere(String code, String intitule, String description) {
        this.code = code;
        this.intitule = intitule;
        this.description = description;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getIntitule() { return intitule; }
    public String getDescription() { return description; }
}
