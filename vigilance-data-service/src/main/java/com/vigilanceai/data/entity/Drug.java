package com.vigilanceai.data.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "drugs")
public class Drug {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Drug name is required")
    @Column(nullable = false, unique = true)
    private String name;

    @NotBlank(message = "Active ingredient is required")
    @Column(name = "active_ingredient", nullable = false)
    private String activeIngredient;

    @Column(name = "therapeutic_class")
    private String therapeuticClass;

    private String manufacturer;

    @JsonIgnore
    @OneToMany(mappedBy = "drug", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AdverseEventReport> adverseReports = new ArrayList<>();

    public Drug() {
    }

    public Drug(String name, String activeIngredient, String therapeuticClass, String manufacturer) {
        this.name = name;
        this.activeIngredient = activeIngredient;
        this.therapeuticClass = therapeuticClass;
        this.manufacturer = manufacturer;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getActiveIngredient() {
        return activeIngredient;
    }

    public void setActiveIngredient(String activeIngredient) {
        this.activeIngredient = activeIngredient;
    }

    public String getTherapeuticClass() {
        return therapeuticClass;
    }

    public void setTherapeuticClass(String therapeuticClass) {
        this.therapeuticClass = therapeuticClass;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public void setManufacturer(String manufacturer) {
        this.manufacturer = manufacturer;
    }

    public List<AdverseEventReport> getAdverseReports() {
        return adverseReports;
    }

    public void setAdverseReports(List<AdverseEventReport> adverseReports) {
        this.adverseReports = adverseReports;
    }
}
