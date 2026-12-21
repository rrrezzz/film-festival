package edu.sst.filmfestivalsubmissionportal;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import edu.sst.filmfestivalsubmissionportal.service.FilmEntryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FilmEntryServiceTest {

    @Mock
    private FilmEntryRepository entryRepository;

    @Mock
    private FilmmakerProfileRepository profileRepository;

    @InjectMocks
    private FilmEntryService entryService;

    @Test
    void createLinksExistingOwner() {
        FilmmakerProfile owner = new FilmmakerProfile(
                "Mira Sen", "mira@example.test", "Independent documentary filmmaker", Set.of("documentary"));
        ReflectionTestUtils.setField(owner, "id", 1L);

        when(profileRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(entryRepository.saveAndFlush(any(FilmEntry.class))).thenAnswer(invocation -> {
            FilmEntry saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 10L);
            return saved;
        });

        FilmEntryResponse created = entryService.create(new FilmEntryCreateRequest(
                "Night Market",
                "Short documentary about an evening market",
                List.of("short-film", "SHORT-FILM"),
                1L
        ));

        assertThat(created.id()).isEqualTo(10L);
        assertThat(created.title()).isEqualTo("Night Market");
        assertThat(created.tags()).containsExactly("short-film");
        assertThat(created.ownerId()).isEqualTo(1L);
    }

    @Test
    void createReturns404WhenOwnerDoesNotExist() {
        when(profileRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> entryService.create(new FilmEntryCreateRequest(
                "Night Market",
                "Synopsis",
                List.of("short-film"),
                404L
        )))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void findByOwnerIdReturns404WhenOwnerDoesNotExist() {
        when(profileRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> entryService.findByOwnerId(999L))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void findByOwnerIdReturnsEmptyListWhenExistingOwnerHasNoListings() {
        when(profileRepository.existsById(2L)).thenReturn(true);
        when(entryRepository.findByOwner_Id(2L)).thenReturn(List.of());

        assertThat(entryService.findByOwnerId(2L)).isEmpty();
    }

    @Test
    void patchPreservesOtherFieldsAndRejectsNullOwnerId() {
        FilmmakerProfile owner = new FilmmakerProfile("Mira Sen", "mira@example.test", "Bio", Set.of("doc"));
        ReflectionTestUtils.setField(owner, "id", 1L);
        FilmEntry entry = new FilmEntry("Night Market", "Evening market", Set.of("short-film"), owner);
        ReflectionTestUtils.setField(entry, "id", 10L);

        when(entryRepository.findById(10L)).thenReturn(Optional.of(entry));
        when(entryRepository.saveAndFlush(entry)).thenReturn(entry);

        FilmEntryPatchRequest titleOnly = new FilmEntryPatchRequest();
        titleOnly.setTitle("Night Market: Extended Cut");

        FilmEntryResponse patched = entryService.patch(10L, titleOnly);
        assertThat(patched.title()).isEqualTo("Night Market: Extended Cut");
        assertThat(patched.synopsis()).isEqualTo("Evening market");
        assertThat(patched.tags()).containsExactly("short-film");
        assertThat(patched.ownerId()).isEqualTo(1L);

        FilmEntryPatchRequest nullOwner = new FilmEntryPatchRequest();
        nullOwner.setOwnerId(null);

        assertThatThrownBy(() -> entryService.patch(10L, nullOwner))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
