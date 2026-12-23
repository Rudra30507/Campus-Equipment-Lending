package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public class LendingDeskProfileReplaceRequest {

    @NotBlank(message = "Desk name is required")
    @Size(min = 2, max = 100, message = "Desk name must be 2 to 100 characters")
    private String deskName;

    @NotBlank(message = "Contact email is required")
    @Email(message = "Contact email must be a valid email address")
    @Size(max = 254, message = "Contact email must be at most 254 characters")
    private String email;

    @NotBlank(message = "Equipment summary is required")
    @Size(min = 5, max = 1000, message = "Equipment summary must be 5 to 1000 characters")
    private String equipmentSummary;

    @NotNull(message = "Supported categories array is required")
    @Size(max = 10, message = "At most 10 supported categories are allowed")
    private List<@NotBlank(message = "Category cannot be blank") @Size(min = 1, max = 40, message = "Each category must be 1 to 40 characters") String> supportedCategories;

    public LendingDeskProfileReplaceRequest() {
    }

    public LendingDeskProfileReplaceRequest(String deskName, String email, String equipmentSummary, List<String> supportedCategories) {
        setDeskName(deskName);
        setEmail(email);
        setEquipmentSummary(equipmentSummary);
        setSupportedCategories(supportedCategories);
    }

    public String getDeskName() {
        return deskName;
    }

    public void setDeskName(String deskName) {
        this.deskName = TrimUtils.trim(deskName);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = TrimUtils.trim(email);
    }

    public String getEquipmentSummary() {
        return equipmentSummary;
    }

    public void setEquipmentSummary(String equipmentSummary) {
        this.equipmentSummary = TrimUtils.trim(equipmentSummary);
    }

    public List<String> getSupportedCategories() {
        return supportedCategories;
    }

    public void setSupportedCategories(List<String> supportedCategories) {
        this.supportedCategories = TrimUtils.trimList(supportedCategories);
    }
}
