package com.smartcampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "etudiants")
@PrimaryKeyJoinColumn(name = "id")
public class Etudiant extends Utilisateur {
    @Column(nullable = false, unique = true, length = 30)
    private String cne;

    @Column(name = "date_naissance", nullable = false)
    private LocalDate dateNaissance;

    @Column(name = "statut_academique", nullable = false, length = 40)
    private String statutAcademique;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "filiere_id")
    private Filiere filiere;

    protected Etudiant() { }

    public Etudiant(String nom, String prenom, String email, String motDePasse, String cne,
                    LocalDate dateNaissance, String statutAcademique, Filiere filiere) {
        super(nom, prenom, email, motDePasse, Role.ETUDIANT, true);
        this.cne = cne;
        this.dateNaissance = dateNaissance;
        this.statutAcademique = statutAcademique;
        this.filiere = filiere;
    }

    public String getCne() { return cne; }
    public void setCne(String cne) { this.cne = cne; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }
    public String getStatutAcademique() { return statutAcademique; }
    public void setStatutAcademique(String statutAcademique) { this.statutAcademique = statutAcademique; }
    public Filiere getFiliere() { return filiere; }
    public void setFiliere(Filiere filiere) { this.filiere = filiere; }
}
