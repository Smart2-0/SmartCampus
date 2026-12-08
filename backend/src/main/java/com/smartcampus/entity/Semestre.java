package com.smartcampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "semestres")
public class Semestre {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(name = "annee_universitaire", nullable = false, length = 20)
    private String anneeUniversitaire;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "filiere_id", nullable = false)
    private Filiere filiere;

    protected Semestre() { }

    public Semestre(String code, String anneeUniversitaire, Filiere filiere) {
        this.code = code;
        this.anneeUniversitaire = anneeUniversitaire;
        this.filiere = filiere;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public Filiere getFiliere() { return filiere; }
}
