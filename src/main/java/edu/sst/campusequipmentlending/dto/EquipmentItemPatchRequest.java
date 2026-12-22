package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class EquipmentItemPatchRequest {

    @Size(max = 120, message = "Asset name must be at most 120 characters")
    private String assetName;

    @Size(max = 600, message = "Description must be at most 600 characters")
    private String description;

    private List<@NotBlank(message = "Category cannot be blank") @Size(max = 80) String> categories;

    private Long ownerId;

    public EquipmentItemPatchRequest() {
    }

    public EquipmentItemPatchRequest(String assetName, String description, List<String> categories, Long ownerId) {
        this.assetName = assetName;
        this.description = description;
        this.categories = categories;
        this.ownerId = ownerId;
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = assetName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        this.categories = categories;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
