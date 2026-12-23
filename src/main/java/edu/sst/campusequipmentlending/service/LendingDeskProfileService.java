package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.LendingDeskProfileCreateRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePageResponse;
import edu.sst.campusequipmentlending.dto.LendingDeskProfilePatchRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileReplaceRequest;
import edu.sst.campusequipmentlending.dto.LendingDeskProfileResponse;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.DuplicateLendingDeskProfileEmailException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
            throw new DuplicateLendingDeskProfileEmailException(email);
        }

        LendingDeskProfile profile = new LendingDeskProfile(
                request.getDeskName().trim(),
                email,
                request.getEquipmentSummary().trim(),
                InputSupport.normalizeCategories(request.getSupportedCategories(), "supportedCategories")
        );

        return toResponse(saveProfile(profile, email));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse findAll(int page, int size) {
        Pageable pageable = InputSupport.buildPageable(page, size);
        return toPageResponse(profileRepository.findAll(pageable));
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
        profile.setSupportedCategories(InputSupport.normalizeCategories(request.getSupportedCategories(), "supportedCategories"));

        return toResponse(saveProfile(profile, email));
    }

    @Transactional
    public LendingDeskProfileResponse patch(Long id, LendingDeskProfilePatchRequest request) {
        LendingDeskProfile profile = getProfileOrThrow(id);
        validateNoExplicitNulls(request);

        String targetEmail = profile.getEmail();
        if (request.hasDeskName()) {
            profile.setDeskName(request.getDeskName().trim());
        }
        if (request.hasEmail()) {
            targetEmail = request.getEmail().trim();
            checkEmailConflict(targetEmail, id);
            profile.setEmail(targetEmail);
        }
        if (request.hasEquipmentSummary()) {
            profile.setEquipmentSummary(request.getEquipmentSummary().trim());
        }
        if (request.hasSupportedCategories()) {
            profile.setSupportedCategories(InputSupport.normalizeCategories(request.getSupportedCategories(), "supportedCategories"));
        }

        return toResponse(saveProfile(profile, targetEmail));
    }

    @Transactional(readOnly = true)
    public LendingDeskProfilePageResponse searchByTag(String tag, int page, int size) {
        String cleanTag = InputSupport.requireValidTag(tag);
        Pageable pageable = InputSupport.buildPageable(page, size);
        return toPageResponse(profileRepository.findDistinctByTag(cleanTag, pageable));
    }

    private LendingDeskProfile getProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(id));
    }

    // ignore the record currently being updated so keeping the same email succeeds
    private void checkEmailConflict(String email, Long currentProfileId) {
        profileRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(currentProfileId))
                .ifPresent(existing -> {
                    throw new DuplicateLendingDeskProfileEmailException(email);
                });
    }

    private LendingDeskProfile saveProfile(LendingDeskProfile profile, String email) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new DuplicateLendingDeskProfileEmailException("A lending desk profile with email '" + email + "' already exists", ex);
        }
    }

    private void validateNoExplicitNulls(LendingDeskProfilePatchRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request.hasDeskName() && request.getDeskName() == null) {
            errors.put("deskName", "Desk name cannot be null");
        }
        if (request.hasEmail() && request.getEmail() == null) {
            errors.put("email", "Contact email cannot be null");
        }
        if (request.hasEquipmentSummary() && request.getEquipmentSummary() == null) {
            errors.put("equipmentSummary", "Equipment summary cannot be null");
        }
        if (request.hasSupportedCategories() && request.getSupportedCategories() == null) {
            errors.put("supportedCategories", "Supported categories cannot be null");
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("Explicit null is not allowed for required fields", errors);
        }
    }

    private LendingDeskProfilePageResponse toPageResponse(Page<LendingDeskProfile> pageResult) {
        List<LendingDeskProfileResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = pageResult.getTotalElements() == 0;
        return new LendingDeskProfilePageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                noMatches || pageResult.isFirst(),
                noMatches || pageResult.isLast()
        );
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
