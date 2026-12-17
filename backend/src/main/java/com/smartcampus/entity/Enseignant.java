package com.smartcampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/**
 * Profil metier d'un enseignant (diagramme de classes : Utilisateur &lt;|-- Enseignant).
 * Le compte de connexion est porte par la table mere utilisateurs (heritage JOINED).
 */
@Entity
@Table(name = "enseignants")
@PrimaryKeyJoinColumn(name = "id")
public class Enseignant extends Utilisateur {

    @Column(nullable = false, unique = true, length = 30)
    private String matricule;

    @Column(nullable = false, length = 150)
    private String specialite;

    @Column(nullable = false, length = 100)
    private String grade;

    protected Enseignant() { }

    public Enseignant(String nom, String prenom, String email, String motDePasse,
                      String matricule, String specialite, String grade) {
        super(nom, prenom, email, motDePasse, Role.ENSEIGNANT, true);
        this.matricule = matricule;
        this.specialite = specialite;
        this.grade = grade;
    }

    public String getMatricule() { return matricule; }
    public void setMatricule(String matricule) { this.matricule = matricule; }
    public String getSpecialite() { return specialite; }
    public void setSpecialite(String specialite) { this.specialite = specialite; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
}
