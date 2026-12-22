package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class LendingDeskProfileReplaceRequest {

    @NotBlank(message = "Desk name is required")
    @Size(max = 120, message = "Desk name must be at most 120 characters")
    private String deskName;

    @NotBlank(message = "Contact email is required")
    @Email(message = "Contact email must be a valid email address")
    @Size(max = 160, message = "Contact email must be at most 160 characters")
    private String email;

    @NotBlank(message = "Equipment summary is required")
    @Size(max = 500, message = "Equipment summary must be at most 500 characters")
    private String equipmentSummary;

    @NotEmpty(message = "At least one supported category is required")
    private List<@NotBlank(message = "Category cannot be blank") @Size(max = 80) String> supportedCategories;

    public LendingDeskProfileReplaceRequest() {
    }

    public LendingDeskProfileReplaceRequest(String deskName, String email, String equipmentSummary, List<String> supportedCategories) {
        this.deskName = deskName;
        this.email = email;
        this.equipmentSummary = equipmentSummary;
        this.supportedCategories = supportedCategories;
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
        this.supportedCategories = supportedCategories;
    }
}
