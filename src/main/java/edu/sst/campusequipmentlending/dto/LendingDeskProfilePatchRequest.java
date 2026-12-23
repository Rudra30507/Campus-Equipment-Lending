package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class LendingDeskProfilePatchRequest {

    @Size(min = 2, max = 100, message = "Desk name must be 2 to 100 characters")
    private String deskName;
    private boolean deskNameProvided;

    @Email(message = "Contact email must be a valid email address")
    @Size(min = 1, max = 254, message = "Contact email must be 1 to 254 characters")
    private String email;
    private boolean emailProvided;

    @Size(min = 5, max = 1000, message = "Equipment summary must be 5 to 1000 characters")
    private String equipmentSummary;
    private boolean equipmentSummaryProvided;

    @Size(max = 10, message = "At most 10 supported categories are allowed")
    private List<@NotBlank(message = "Category cannot be blank") @Size(min = 1, max = 40, message = "Each category must be 1 to 40 characters") String> supportedCategories;
    private boolean supportedCategoriesProvided;

    public LendingDeskProfilePatchRequest() {
    }

    public String getDeskName() {
        return deskName;
    }

    public void setDeskName(String deskName) {
        this.deskName = TrimUtils.trim(deskName);
        this.deskNameProvided = true;
    }

    public boolean hasDeskName() {
        return deskNameProvided;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = TrimUtils.trim(email);
        this.emailProvided = true;
    }

    public boolean hasEmail() {
        return emailProvided;
    }

    public String getEquipmentSummary() {
        return equipmentSummary;
    }

    public void setEquipmentSummary(String equipmentSummary) {
        this.equipmentSummary = TrimUtils.trim(equipmentSummary);
        this.equipmentSummaryProvided = true;
    }

    public boolean hasEquipmentSummary() {
        return equipmentSummaryProvided;
    }

    public List<String> getSupportedCategories() {
        return supportedCategories;
    }

    public void setSupportedCategories(List<String> supportedCategories) {
        this.supportedCategories = TrimUtils.trimList(supportedCategories);
        this.supportedCategoriesProvided = true;
    }

    public boolean hasSupportedCategories() {
        return supportedCategoriesProvided;
    }
}
