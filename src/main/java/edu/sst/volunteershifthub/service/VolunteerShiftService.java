package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.VolunteerShiftCreateRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftPatchRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftReplaceRequest;
import edu.sst.volunteershifthub.dto.VolunteerShiftResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.entity.VolunteerShift;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import edu.sst.volunteershifthub.repository.VolunteerShiftRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class VolunteerShiftService {

    private final VolunteerShiftRepository shiftRepository;
    private final OrganizerProfileRepository profileRepository;

    public VolunteerShiftService(
            VolunteerShiftRepository shiftRepository,
            OrganizerProfileRepository profileRepository) {
        this.shiftRepository = shiftRepository;
        this.profileRepository = profileRepository;
    }

    public VolunteerShiftResponse create(VolunteerShiftCreateRequest request) {
        OrganizerProfile owner = getOwnerOrThrow(request.ownerId());

        VolunteerShift shift = new VolunteerShift();
        shift.setTitle(InputUtils.requireNonBlank(request.title(), "title"));
        shift.setDescription(InputUtils.requireNonBlank(request.description(), "description"));
        shift.setTags(InputUtils.normalizeTags(request.tags(), "tags"));
        shift.setOwner(owner);

        return toResponse(shiftRepository.save(shift));
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findAll() {
        return shiftRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VolunteerShiftResponse findById(Long id) {
        return toResponse(getShiftOrThrow(id));
    }

    public VolunteerShiftResponse replace(Long id, VolunteerShiftReplaceRequest request) {
        VolunteerShift existing = getShiftOrThrow(id);
        OrganizerProfile owner = getOwnerOrThrow(request.ownerId());

        existing.setTitle(InputUtils.requireNonBlank(request.title(), "title"));
        existing.setDescription(InputUtils.requireNonBlank(request.description(), "description"));
        existing.setTags(InputUtils.normalizeTags(request.tags(), "tags"));
        existing.setOwner(owner);

        return toResponse(shiftRepository.save(existing));
    }

    public VolunteerShiftResponse patch(Long id, VolunteerShiftPatchRequest request) {
        VolunteerShift existing = getShiftOrThrow(id);

        if (request.title() != null) {
            existing.setTitle(InputUtils.requireNonBlank(request.title(), "title"));
        }
        if (request.description() != null) {
            existing.setDescription(InputUtils.requireNonBlank(request.description(), "description"));
        }
        if (request.tags() != null) {
            existing.setTags(InputUtils.normalizeTags(request.tags(), "tags"));
        }
        if (request.ownerId() != null) {
            existing.setOwner(getOwnerOrThrow(request.ownerId()));
        }

        return toResponse(shiftRepository.save(existing));
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> searchByTag(String tag) {
        String normalizedTag = InputUtils.requireNonBlank(tag, "tag");
        return shiftRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<VolunteerShiftResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Organizer profile not found: " + ownerId);
        }
        return shiftRepository.findByOwner_Id(ownerId).stream()
                .map(this::toResponse)
                .toList();
    }

    private VolunteerShift getShiftOrThrow(Long id) {
        return shiftRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Volunteer shift not found: " + id));
    }

    private OrganizerProfile getOwnerOrThrow(Long ownerId) {
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organizer profile not found: " + ownerId));
    }

    private VolunteerShiftResponse toResponse(VolunteerShift shift) {
        return new VolunteerShiftResponse(
                shift.getId(),
                shift.getTitle(),
                shift.getDescription(),
                List.copyOf(shift.getTags()),
                shift.getOwner().getId()
        );
    }
}
