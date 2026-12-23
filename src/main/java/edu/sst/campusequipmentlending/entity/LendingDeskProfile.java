package edu.sst.campusequipmentlending.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "lending_desk_profiles")
public class LendingDeskProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "desk_name", nullable = false, length = 100)
    private String deskName;

    @Column(name = "email", nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "equipment_summary", nullable = false, length = 1000)
    private String equipmentSummary;

    @ElementCollection
    @CollectionTable(
            name = "lending_desk_profile_categories",
            joinColumns = @JoinColumn(name = "profile_id")
    )
    @Column(name = "category", nullable = false, length = 40)
    private List<String> supportedCategories = new ArrayList<>();

    @OneToMany(mappedBy = "owner")
    private List<EquipmentItem> equipmentItems = new ArrayList<>();

    public LendingDeskProfile() {
    }

    public LendingDeskProfile(String deskName, String email, String equipmentSummary, List<String> supportedCategories) {
        this.deskName = deskName;
        this.email = email;
        this.equipmentSummary = equipmentSummary;
        setSupportedCategories(supportedCategories);
    }

    public Long getId() {
        return id;
    }

    public String getDeskName() {
        return deskName;
    }

    public void setDeskName(String deskName) {
        this.deskName = deskName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEquipmentSummary() {
        return equipmentSummary;
    }

    public void setEquipmentSummary(String equipmentSummary) {
        this.equipmentSummary = equipmentSummary;
    }

    public List<String> getSupportedCategories() {
        return supportedCategories;
    }

    public void setSupportedCategories(List<String> supportedCategories) {
        this.supportedCategories.clear();
        if (supportedCategories != null) {
            this.supportedCategories.addAll(supportedCategories);
        }
    }

    public List<EquipmentItem> getEquipmentItems() {
        return equipmentItems;
    }
}
