package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public class EquipmentItemReplaceRequest {

    @NotBlank(message = "Asset name is required")
    @Size(min = 2, max = 100, message = "Asset name must be 2 to 100 characters")
    private String assetName;

    @NotBlank(message = "Description is required")
    @Size(min = 5, max = 1000, message = "Description must be 5 to 1000 characters")
    private String description;

    @NotNull(message = "Categories array is required")
    @Size(max = 10, message = "At most 10 categories are allowed")
    private List<@NotBlank(message = "Category cannot be blank") @Size(min = 1, max = 40, message = "Each category must be 1 to 40 characters") String> categories;

    @NotNull(message = "Owner desk ID is required")
    @Positive(message = "Owner desk ID must be positive")
    private Long ownerId;

    public EquipmentItemReplaceRequest() {
    }

    public EquipmentItemReplaceRequest(String assetName, String description, List<String> categories, Long ownerId) {
        setAssetName(assetName);
        setDescription(description);
        setCategories(categories);
        setOwnerId(ownerId);
    }

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = TrimUtils.trim(assetName);
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = TrimUtils.trim(description);
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        this.categories = TrimUtils.trimList(categories);
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }
}
