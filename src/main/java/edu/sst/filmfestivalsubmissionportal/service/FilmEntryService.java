package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class FilmEntryService {

    private static final int MAX_TITLE_LENGTH = 200;
    private static final int MAX_TAG_LENGTH = 100;

    private final FilmEntryRepository entryRepository;
    private final FilmmakerProfileRepository profileRepository;

    public FilmEntryService(
            FilmEntryRepository entryRepository,
            FilmmakerProfileRepository profileRepository
    ) {
        this.entryRepository = entryRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public FilmEntryResponse create(FilmEntryCreateRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }

        String title = normalizeRequiredText(request.title(), "title", MAX_TITLE_LENGTH);
        String synopsis = normalizeOptionalText(request.synopsis(), "synopsis");
        Set<String> tags = normalizeTags(request.tags());
        FilmmakerProfile owner = requireOwner(request.ownerId());

        FilmEntry entry = new FilmEntry(title, synopsis, tags, owner);
        return toResponse(entryRepository.saveAndFlush(entry));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findAll() {
        return entryRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public FilmEntryResponse findById(Long id) {
        FilmEntry entry = entryRepository.findById(id)
                .orElseThrow(() -> notFound(id));
        return toResponse(entry);
    }

    @Transactional
    public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }

        FilmEntry entry = entryRepository.findById(id)
                .orElseThrow(() -> notFound(id));

        String title = normalizeRequiredText(request.title(), "title", MAX_TITLE_LENGTH);
        String synopsis = normalizeOptionalText(request.synopsis(), "synopsis");
        Set<String> tags = normalizeTags(request.tags());
        FilmmakerProfile owner = requireOwner(request.ownerId());

        entry.setTitle(title);
        entry.setSynopsis(synopsis);
        entry.setTags(tags);
        entry.setOwner(owner);

        return toResponse(entryRepository.saveAndFlush(entry));
    }

    @Transactional
    public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
        if (request == null) {
            throw badRequest("Request body is required");
        }

        FilmEntry entry = entryRepository.findById(id)
                .orElseThrow(() -> notFound(id));

        if (request.hasTitle()) {
            entry.setTitle(normalizeRequiredText(request.getTitle(), "title", MAX_TITLE_LENGTH));
        }

        if (request.hasSynopsis()) {
            entry.setSynopsis(normalizeOptionalText(request.getSynopsis(), "synopsis"));
        }

        if (request.hasTags()) {
            entry.setTags(normalizeTags(request.getTags()));
        }

        if (request.hasOwnerId()) {
            entry.setOwner(requireOwner(request.getOwnerId()));
        }

        return toResponse(entryRepository.saveAndFlush(entry));
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> searchByTag(String tag) {
        String normalizedTag = normalizeRequiredText(tag, "tag", MAX_TAG_LENGTH);
        return entryRepository.findDistinctByTag(normalizedTag)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FilmEntryResponse> findByOwnerId(Long ownerId) {
        if (!profileRepository.existsById(ownerId)) {
            throw ownerNotFound(ownerId);
        }
        return entryRepository.findByOwner_Id(ownerId)
                .stream()
                .map(this::toResponse)
                .sorted(Comparator.comparing(FilmEntryResponse::id))
                .toList();
    }

    private FilmmakerProfile requireOwner(Long ownerId) {
        if (ownerId == null) {
            throw badRequest("Field 'ownerId' is required and cannot be null");
        }
        return profileRepository.findById(ownerId)
                .orElseThrow(() -> ownerNotFound(ownerId));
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

    private FilmEntryResponse toResponse(FilmEntry entry) {
        return new FilmEntryResponse(
                entry.getId(),
                entry.getTitle(),
                entry.getSynopsis(),
                List.copyOf(entry.getTags()),
                entry.getOwner().getId()
        );
    }

    private ResponseStatusException notFound(Long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Film entry not found: " + id);
    }

    private ResponseStatusException ownerNotFound(Long ownerId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found: " + ownerId);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
