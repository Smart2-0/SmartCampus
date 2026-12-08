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
@Table(name = "modules")
public class Module {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(nullable = false, length = 120)
    private String intitule;

    @Column(nullable = false)
    private Double coefficient;

    @Column(nullable = false)
    private Integer credits;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semestre_id", nullable = false)
    private Semestre semestre;

    protected Module() { }

    public Module(String code, String intitule, Double coefficient, Integer credits, Semestre semestre) {
        this.code = code;
        this.intitule = intitule;
        this.coefficient = coefficient;
        this.credits = credits;
        this.semestre = semestre;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getIntitule() { return intitule; }
    public Double getCoefficient() { return coefficient; }
    public Integer getCredits() { return credits; }
    public Semestre getSemestre() { return semestre; }
}
