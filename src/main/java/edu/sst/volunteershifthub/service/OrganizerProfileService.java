package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.dto.OrganizerProfileCreateRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfilePatchRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileReplaceRequest;
import edu.sst.volunteershifthub.dto.OrganizerProfileResponse;
import edu.sst.volunteershifthub.entity.OrganizerProfile;
import edu.sst.volunteershifthub.repository.OrganizerProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class OrganizerProfileService {

    private final OrganizerProfileRepository profileRepository;

    public OrganizerProfileService(OrganizerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    public OrganizerProfileResponse create(OrganizerProfileCreateRequest request) {
        String normalizedEmail = InputUtils.requireNonBlank(request.email(), "email");
        ensureEmailAvailable(normalizedEmail, null);

        OrganizerProfile profile = new OrganizerProfile();
        profile.setName(InputUtils.requireNonBlank(request.name(), "name"));
        profile.setEmail(normalizedEmail);
        profile.setMission(InputUtils.requireNonBlank(request.mission(), "mission"));
        profile.setCauses(InputUtils.normalizeTags(request.causes(), "causes"));

        return toResponse(profileRepository.save(profile));
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> findAll() {
        return profileRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrganizerProfileResponse findById(Long id) {
        return toResponse(getProfileOrThrow(id));
    }

    public OrganizerProfileResponse replace(Long id, OrganizerProfileReplaceRequest request) {
        OrganizerProfile existing = getProfileOrThrow(id);
        String normalizedEmail = InputUtils.requireNonBlank(request.email(), "email");
        ensureEmailAvailable(normalizedEmail, id);

        existing.setName(InputUtils.requireNonBlank(request.name(), "name"));
        existing.setEmail(normalizedEmail);
        existing.setMission(InputUtils.requireNonBlank(request.mission(), "mission"));
        existing.setCauses(InputUtils.normalizeTags(request.causes(), "causes"));

        return toResponse(profileRepository.save(existing));
    }

    public OrganizerProfileResponse patch(Long id, OrganizerProfilePatchRequest request) {
        OrganizerProfile existing = getProfileOrThrow(id);

        if (request.name() != null) {
            existing.setName(InputUtils.requireNonBlank(request.name(), "name"));
        }
        if (request.email() != null) {
            String normalizedEmail = InputUtils.requireNonBlank(request.email(), "email");
            ensureEmailAvailable(normalizedEmail, id);
            existing.setEmail(normalizedEmail);
        }
        if (request.mission() != null) {
            existing.setMission(InputUtils.requireNonBlank(request.mission(), "mission"));
        }
        if (request.causes() != null) {
            existing.setCauses(InputUtils.normalizeTags(request.causes(), "causes"));
        }

        return toResponse(profileRepository.save(existing));
    }

    @Transactional(readOnly = true)
    public List<OrganizerProfileResponse> searchByTag(String tag) {
        String normalizedTag = InputUtils.requireNonBlank(tag, "tag");
        return profileRepository.findDistinctByTag(normalizedTag).stream()
                .map(this::toResponse)
                .toList();
    }

    private OrganizerProfile getProfileOrThrow(Long id) {
        return profileRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Organizer profile not found: " + id));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email).ifPresent(conflict -> {
            if (currentId == null || !conflict.getId().equals(currentId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Contact email is already in use: " + email);
            }
        });
    }

    private OrganizerProfileResponse toResponse(OrganizerProfile profile) {
        return new OrganizerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getMission(),
                List.copyOf(profile.getCauses())
        );
    }
}
