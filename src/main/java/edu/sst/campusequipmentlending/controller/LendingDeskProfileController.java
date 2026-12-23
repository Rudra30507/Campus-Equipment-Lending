package edu.sst.campusequipmentlending.controller;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.service.LendingDeskProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/profiles")
public class LendingDeskProfileController {

    private final LendingDeskProfileService profileService;

    public LendingDeskProfileController(LendingDeskProfileService profileService) {
        this.profileService = profileService;
    }

    @PostMapping
    public ResponseEntity<LendingDeskProfileResponse> create(@Valid @RequestBody LendingDeskProfileCreateRequest request) {
        LendingDeskProfileResponse created = profileService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public LendingDeskProfilePageResponse findAll(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be 0 or greater") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be between 1 and 100") @Max(value = 100, message = "Size must be between 1 and 100") int size
    ) {
        return profileService.findAll(page, size);
    }

    @GetMapping("/{id}")
    public LendingDeskProfileResponse findById(
            @PathVariable @Positive(message = "ID must be positive") Long id
    ) {
        return profileService.findById(id);
    }

    @PutMapping("/{id}")
    public LendingDeskProfileResponse replace(
            @PathVariable @Positive(message = "ID must be positive") Long id,
            @Valid @RequestBody LendingDeskProfileReplaceRequest request
    ) {
        return profileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public LendingDeskProfileResponse patch(
            @PathVariable @Positive(message = "ID must be positive") Long id,
            @Valid @RequestBody LendingDeskProfilePatchRequest request
    ) {
        return profileService.patch(id, request);
    }

    @GetMapping("/search")
    public LendingDeskProfilePageResponse searchByTag(
            @RequestParam @NotBlank(message = "Tag is required") String tag,
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page must be 0 or greater") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "Size must be between 1 and 100") @Max(value = 100, message = "Size must be between 1 and 100") int size
    ) {
        return profileService.searchByTag(tag, page, size);
    }
}
