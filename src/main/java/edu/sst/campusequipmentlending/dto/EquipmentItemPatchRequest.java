package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class EquipmentItemPatchRequest {

    @Size(min = 2, max = 100, message = "Asset name must be 2 to 100 characters")
    private String assetName;
    private boolean assetNameProvided;

    @Size(min = 5, max = 1000, message = "Description must be 5 to 1000 characters")
    private String description;
    private boolean descriptionProvided;

    @Size(max = 10, message = "At most 10 categories are allowed")
    private List<@NotBlank(message = "Category cannot be blank") @Size(min = 1, max = 40, message = "Each category must be 1 to 40 characters") String> categories;
    private boolean categoriesProvided;

    @Positive(message = "Owner desk ID must be positive")
    private Long ownerId;
    private boolean ownerIdProvided;

    public EquipmentItemPatchRequest() {
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = TrimUtils.trim(assetName);
        this.assetNameProvided = true;
    }

    public boolean hasAssetName() {
        return assetNameProvided;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = TrimUtils.trim(description);
        this.descriptionProvided = true;
    }

    public boolean hasDescription() {
        return descriptionProvided;
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        this.categories = TrimUtils.trimList(categories);
        this.categoriesProvided = true;
    }

    public boolean hasCategories() {
        return categoriesProvided;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    public boolean hasOwnerId() {
        return ownerIdProvided;
    }
}
