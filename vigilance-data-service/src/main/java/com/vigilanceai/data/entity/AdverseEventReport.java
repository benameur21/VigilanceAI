package com.vigilanceai.data.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

@Entity
@Table(name = "adverse_event_reports")
public class AdverseEventReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Case reference is required")
    @Column(name = "case_reference", nullable = false, unique = true)
    private String caseReference;

    @NotBlank(message = "Reaction is required")
    @Column(nullable = false)
    private String reaction;

    @Column(length = 1500)
    private String description;

    @NotNull(message = "Severity is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    private Outcome outcome;

    @Column(name = "patient_age")
    private Integer patientAge;

    @Column(name = "patient_sex", length = 10)
    private String patientSex;

    @Column(name = "report_date")
    private LocalDate reportDate;

    @Column(name = "reporter_role")
    private String reporterRole;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "drug_id", nullable = false)
    private Drug drug;

    public AdverseEventReport() {
    }

    public AdverseEventReport(
            String caseReference,
            String reaction,
            String description,
            Severity severity,
            Outcome outcome,
            Integer patientAge,
            String patientSex,
            LocalDate reportDate,
            String reporterRole,
            Drug drug
    ) {
        this.caseReference = caseReference;
        this.reaction = reaction;
        this.description = description;
        this.severity = severity;
        this.outcome = outcome;
        this.patientAge = patientAge;
        this.patientSex = patientSex;
        this.reportDate = reportDate;
        this.reporterRole = reporterRole;
        this.drug = drug;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCaseReference() {
        return caseReference;
    }

    public void setCaseReference(String caseReference) {
        this.caseReference = caseReference;
    }

    public String getReaction() {
        return reaction;
    }

    public void setReaction(String reaction) {
        this.reaction = reaction;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public Outcome getOutcome() {
        return outcome;
    }

    public void setOutcome(Outcome outcome) {
        this.outcome = outcome;
    }

    public Integer getPatientAge() {
        return patientAge;
    }

    public void setPatientAge(Integer patientAge) {
        this.patientAge = patientAge;
    }

    public String getPatientSex() {
        return patientSex;
    }

    public void setPatientSex(String patientSex) {
        this.patientSex = patientSex;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public void setReportDate(LocalDate reportDate) {
        this.reportDate = reportDate;
    }

    public String getReporterRole() {
        return reporterRole;
    }

    public void setReporterRole(String reporterRole) {
        this.reporterRole = reporterRole;
    }

    public Drug getDrug() {
        return drug;
    }

    public void setDrug(Drug drug) {
        this.drug = drug;
    }
}
