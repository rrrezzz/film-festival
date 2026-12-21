package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class FilmmakerProfileService {

    private static final int MAX_NAME_LENGTH = 150;
    private static final int MAX_EMAIL_LENGTH = 254;
    private static final int MAX_TAG_LENGTH = 100;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final FilmmakerProfileRepository profileRepository;

    public FilmmakerProfileService(FilmmakerProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }

        String name = normalizeRequiredText(request.name(), "name", MAX_NAME_LENGTH);
        String email = normalizeEmail(request.email());
        String bio = normalizeOptionalText(request.bio(), "bio");
        Set<String> tags = normalizeTags(request.tags());

        ensureEmailAvailable(email, null);

        FilmmakerProfile profile = new FilmmakerProfile(name, email, bio, tags);
        FilmmakerProfile saved = saveHandlingConflicts(profile);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> findAll() {
        return profileRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FilmmakerProfileResponse findById(Long id) {
        FilmmakerProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> notFound(id));
        return toResponse(profile);
    }

    @Transactional
    public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }

        FilmmakerProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> notFound(id));

        String name = normalizeRequiredText(request.name(), "name", MAX_NAME_LENGTH);
        String email = normalizeEmail(request.email());
        String bio = normalizeOptionalText(request.bio(), "bio");
        Set<String> tags = normalizeTags(request.tags());

        ensureEmailAvailable(email, id);

        profile.setName(name);
        profile.setEmail(email);
        profile.setBio(bio);
        profile.setTags(tags);

        return toResponse(saveHandlingConflicts(profile));
    }

    @Transactional
    public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }

        FilmmakerProfile profile = profileRepository.findById(id)
                .orElseThrow(() -> notFound(id));

        if (request.hasName()) {
            profile.setName(normalizeRequiredText(request.getName(), "name", MAX_NAME_LENGTH));
        }

        if (request.hasEmail()) {
            String email = normalizeEmail(request.getEmail());
            ensureEmailAvailable(email, id);
            profile.setEmail(email);
        }

        if (request.hasBio()) {
            profile.setBio(normalizeOptionalText(request.getBio(), "bio"));
        }

        if (request.hasTags()) {
            profile.setTags(normalizeTags(request.getTags()));
        }

        return toResponse(saveHandlingConflicts(profile));
    }

    @Transactional(readOnly = true)
    public List<FilmmakerProfileResponse> searchByTag(String tag) {
        String normalizedTag = normalizeRequiredText(tag, "tag", MAX_TAG_LENGTH);
        return profileRepository.findDistinctByTag(normalizedTag)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        profileRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (currentId == null || !existing.getId().equals(currentId)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "A filmmaker profile with contact email '" + email + "' already exists"
                );
            }
        });
    }

    private FilmmakerProfile saveHandlingConflicts(FilmmakerProfile profile) {
        try {
            return profileRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A filmmaker profile with contact email '" + profile.getEmail() + "' already exists",
                    ex
            );
        }
    }

    private String normalizeEmail(String value) {
        String trimmed = normalizeRequiredText(value, "email", MAX_EMAIL_LENGTH);
        String normalized = trimmed.toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw badRequest("Field 'email' must be a valid email address");
        }
        return normalized;
    }

    private String normalizeRequiredText(String value, String fieldName, int maxLength) {
        if (value == null) {
            throw badRequest("Field '" + fieldName + "' is required and cannot be null");
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw badRequest("Field '" + fieldName + "' must not be blank");
        }
        if (trimmed.length() > maxLength) {
            throw badRequest("Field '" + fieldName + "' must be at most " + maxLength + " characters");
        }
        return trimmed;
    }

    private String normalizeOptionalText(String value, String fieldName) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw badRequest("Field '" + fieldName + "' must not be blank; use null to clear it");
        }
        return trimmed;
    }

    private Set<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null) {
            throw badRequest("Field 'tags' is required and cannot be null");
        }
        Map<String, String> uniqueByLower = new LinkedHashMap<>();
        for (String rawTag : rawTags) {
            String trimmed = normalizeRequiredText(rawTag, "tags[]", MAX_TAG_LENGTH);
            uniqueByLower.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        return new LinkedHashSet<>(uniqueByLower.values());
    }

    private FilmmakerProfileResponse toResponse(FilmmakerProfile profile) {
        return new FilmmakerProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getBio(),
                List.copyOf(profile.getTags())
        );
    }

    private ResponseStatusException notFound(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found: " + id);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
