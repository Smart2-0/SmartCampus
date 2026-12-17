package com.smartcampus.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(name = "notes", uniqueConstraints = @UniqueConstraint(
        name = "uk_note_etudiant_module", columnNames = {"etudiant_id", "module_id"}
))
public class Note {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private Module module;

    @Column(name = "note_cc")
    private Double noteCC;

    @Column(name = "note_examen")
    private Double noteExamen;

    @Column(name = "moyenne_module")
    private Double moyenneModule;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_deliberation", length = 20)
    private StatutDeliberation statutDeliberation;

    @Column(name = "date_saisie", nullable = false)
    private LocalDateTime dateSaisie;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "saisie_par_id")
    private Utilisateur saisiePar;

    protected Note() { }

    public Note(Etudiant etudiant, Module module, Double noteCC, Double noteExamen, Utilisateur saisiePar) {
        this.etudiant = etudiant;
        this.module = module;
        this.noteCC = noteCC;
        this.noteExamen = noteExamen;
        this.saisiePar = saisiePar;
    }

    @PrePersist
    @PreUpdate
    void updateDateSaisie() {
        dateSaisie = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Etudiant getEtudiant() { return etudiant; }
    public Module getModule() { return module; }
    public Double getNoteCC() { return noteCC; }
    public void setNoteCC(Double noteCC) { this.noteCC = noteCC; }
    public Double getNoteExamen() { return noteExamen; }
    public void setNoteExamen(Double noteExamen) { this.noteExamen = noteExamen; }
    public Double getMoyenneModule() { return moyenneModule; }
    public void setMoyenneModule(Double moyenneModule) { this.moyenneModule = moyenneModule; }
    public StatutDeliberation getStatutDeliberation() { return statutDeliberation; }
    public void setStatutDeliberation(StatutDeliberation statutDeliberation) {
        this.statutDeliberation = statutDeliberation;
    }
    public LocalDateTime getDateSaisie() { return dateSaisie; }
    public Utilisateur getSaisiePar() { return saisiePar; }
    public void setSaisiePar(Utilisateur saisiePar) { this.saisiePar = saisiePar; }
}
