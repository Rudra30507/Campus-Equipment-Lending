package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class LendingDeskProfileService {

    private final LendingDeskProfileRepository profileRepository;

    public LendingDeskProfileService(LendingDeskProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public LendingDeskProfileResponse create(LendingDeskProfileCreateRequest request) {
        String email = request.getEmail().trim();
        if (profileRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A profile with this contact email already exists");
        }

        LendingDeskProfile profile = new LendingDeskProfile(
                request.getDeskName().trim(),
                email,
                request.getEquipmentSummary().trim(),
                InputSupport.normalizeCategories(request.getSupportedCategories())
        );

        LendingDeskProfile saved = profileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> findAll() {
        return profileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LendingDeskProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    @Transactional
    public LendingDeskProfileResponse replace(Long id, LendingDeskProfileReplaceRequest request) {
        LendingDeskProfile profile = getProfileOrThrow(id);
        String email = request.getEmail().trim();
        checkEmailConflict(email, id);

        profile.setDeskName(request.getDeskName().trim());
        profile.setEmail(email);
        profile.setEquipmentSummary(request.getEquipmentSummary().trim());
        profile.setSupportedCategories(InputSupport.normalizeCategories(request.getSupportedCategories()));

        LendingDeskProfile saved = profileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = getProfileOrThrow(id);

        if (request.getDeskName() != null) {
            profile.setDeskName(InputSupport.requireNonBlank(request.getDeskName(), "Desk name"));
        }
        if (request.getEmail() != null) {
            String email = InputSupport.requireNonBlank(request.getEmail(), "Contact email");
            checkEmailConflict(email, id);
            profile.setEmail(email);
        }
        if (request.getEquipmentSummary() != null) {
            profile.setEquipmentSummary(InputSupport.requireNonBlank(request.getEquipmentSummary(), "Equipment summary"));
        }
        if (request.getSupportedCategories() != null) {
            profile.setSupportedCategories(InputSupport.normalizeCategories(request.getSupportedCategories()));
        }

        LendingDeskProfile saved = profileRepository.save(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LendingDeskProfileResponse> searchByTag(String tag) {
        String cleanTag = InputSupport.requireNonBlank(tag, "Search tag");
        return profileRepository.findDistinctByTag(cleanTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private LendingDeskProfile getProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lending desk profile not found with id: " + id
                ));
    }

    // ignore the record currently being updated so keeping the same email succeeds
    private void checkEmailConflict(String email, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "A profile with this contact email already exists"
                    );
                });
    }

    private LendingDeskProfileResponse toResponse(LendingDeskProfile profile) {
        return new LendingDeskProfileResponse(
                profile.getId(),
                profile.getDeskName(),
                profile.getEmail(),
                profile.getEquipmentSummary(),
                List.copyOf(profile.getSupportedCategories())
        );
    }
}
