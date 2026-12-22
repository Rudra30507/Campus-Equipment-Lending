package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.dto.EquipmentItemCreateRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemPatchRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemReplaceRequest;
import edu.sst.campusequipmentlending.dto.EquipmentItemResponse;
import edu.sst.campusequipmentlending.entity.EquipmentItem;
import edu.sst.campusequipmentlending.entity.LendingDeskProfile;
import edu.sst.campusequipmentlending.repository.EquipmentItemRepository;
import edu.sst.campusequipmentlending.repository.LendingDeskProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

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
                InputSupport.normalizeCategories(request.getCategories()),
                owner
        );

        EquipmentItem saved = itemRepository.save(item);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findAll() {
        return itemRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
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
        item.setCategories(InputSupport.normalizeCategories(request.getCategories()));
        item.setOwner(owner);

        EquipmentItem saved = itemRepository.save(item);
        return toResponse(saved);
    }

    @Transactional
    public EquipmentItemResponse patch(Long id, EquipmentItemPatchRequest request) {
        EquipmentItem item = getItemOrThrow(id);

        if (request.getAssetName() != null) {
            item.setAssetName(InputSupport.requireNonBlank(request.getAssetName(), "Asset name"));
        }
        if (request.getDescription() != null) {
            item.setDescription(InputSupport.requireNonBlank(request.getDescription(), "Description"));
        }
        if (request.getCategories() != null) {
            item.setCategories(InputSupport.normalizeCategories(request.getCategories()));
        }
        if (request.getOwnerId() != null) {
            item.setOwner(getOwnerOrThrow(request.getOwnerId()));
        }

        EquipmentItem saved = itemRepository.save(item);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> searchByTag(String tag) {
        String cleanTag = InputSupport.requireNonBlank(tag, "Search tag");
        return itemRepository.findDistinctByTag(cleanTag).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<EquipmentItemResponse> findByOwnerId(Long ownerId) {
        // verify the desk exists first so unknown owners return 404 instead of an empty list
        if (!profileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Lending desk profile not found with id: " + ownerId
            );
        }

        return itemRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private EquipmentItem getItemOrThrow(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Equipment item not found with id: " + id
                ));
    }

    private LendingDeskProfile getOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Owning lending desk profile not found with id: " + ownerId
                ));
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
