package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPageResponse;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.exception.EquipmentItemNotFoundException;
import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import edu.sst.campusequipmentlending.exception.LendingDeskProfileNotFoundException;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class EquipmentItemService {

    private final EquipmentItemRepository itemRepository;
    private final LendingDeskProfileRepository profileRepository;

    public EquipmentItemService(EquipmentItemRepository itemRepository, LendingDeskProfileRepository profileRepository) {
        this.itemRepository = itemRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public EquipmentItemResponse create(EquipmentItemCreateRequest request) {
        LendingDeskProfile owner = getOwnerOrThrow(request.getOwnerId());

        EquipmentItem item = new EquipmentItem(
                request.getAssetName().trim(),
                request.getDescription().trim(),
                InputSupport.normalizeCategories(request.getCategories(), "categories"),
                owner
        );

        EquipmentItem saved = itemRepository.save(item);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findAll(int page, int size) {
        Pageable pageable = InputSupport.buildPageable(page, size);
        return toPageResponse(itemRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public EquipmentItemResponse findById(Long id) {
        return toResponse(getItemOrThrow(id));
    }

    @Transactional
    public EquipmentItemResponse replace(Long id, EquipmentItemReplaceRequest request) {
        EquipmentItem item = getItemOrThrow(id);
        LendingDeskProfile owner = getOwnerOrThrow(request.getOwnerId());

        item.setAssetName(request.getAssetName().trim());
        item.setDescription(request.getDescription().trim());
        item.setCategories(InputSupport.normalizeCategories(request.getCategories(), "categories"));
        item.setOwner(owner);

        EquipmentItem saved = itemRepository.save(item);
        return toResponse(saved);
    }

    @Transactional
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = getItemOrThrow(id);
        validateNoExplicitNulls(request);

        if (request.hasAssetName()) {
            item.setAssetName(request.getAssetName().trim());
        }
        if (request.hasDescription()) {
            item.setDescription(request.getDescription().trim());
        }
        if (request.hasCategories()) {
            item.setCategories(InputSupport.normalizeCategories(request.getCategories(), "categories"));
        }
        if (request.hasOwnerId()) {
            item.setOwner(getOwnerOrThrow(request.getOwnerId()));
        }

        EquipmentItem saved = itemRepository.save(item);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse searchByTag(String tag, int page, int size) {
        String cleanTag = InputSupport.requireValidTag(tag);
        Pageable pageable = InputSupport.buildPageable(page, size);
        return toPageResponse(itemRepository.findDistinctByTag(cleanTag, pageable));
    }

    @Transactional(readOnly = true)
    public EquipmentItemPageResponse findByOwnerId(Long ownerId, int page, int size) {
        // verify the desk exists first so unknown owners return 404 instead of an empty page
        if (!profileRepository.existsById(ownerId)) {
            throw new LendingDeskProfileNotFoundException(ownerId);
        }

        Pageable pageable = InputSupport.buildPageable(page, size);
        return toPageResponse(itemRepository.findByOwner_Id(ownerId, pageable));
    }

    private EquipmentItem getItemOrThrow(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new EquipmentItemNotFoundException(id));
    }

    private LendingDeskProfile getOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new LendingDeskProfileNotFoundException(ownerId));
    }

    private void validateNoExplicitNulls(EquipmentItemPatchRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (request.hasAssetName() && request.getAssetName() == null) {
            errors.put("assetName", "Asset name cannot be null");
        }
        if (request.hasDescription() && request.getDescription() == null) {
            errors.put("description", "Description cannot be null");
        }
        if (request.hasCategories() && request.getCategories() == null) {
            errors.put("categories", "Categories cannot be null");
        }
        if (request.hasOwnerId() && request.getOwnerId() == null) {
            errors.put("ownerId", "Owner desk ID cannot be null");
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException("Explicit null is not allowed for required fields", errors);
        }
    }

    private EquipmentItemPageResponse toPageResponse(Page<EquipmentItem> pageResult) {
        List<EquipmentItemResponse> content = pageResult.getContent().stream()
                .map(this::toResponse)
                .toList();
        boolean noMatches = pageResult.getTotalElements() == 0;
        return new EquipmentItemPageResponse(
                content,
                pageResult.getNumber(),
                pageResult.getSize(),
                pageResult.getTotalElements(),
                pageResult.getTotalPages(),
                noMatches || pageResult.isFirst(),
                noMatches || pageResult.isLast()
        );
    }

    private EquipmentItemResponse toResponse(EquipmentItem item) {
        return new EquipmentItemResponse(
                item.getId(),
                item.getAssetName(),
                item.getDescription(),
                List.copyOf(item.getCategories()),
                item.getOwner().getId()
        );
    }
}
