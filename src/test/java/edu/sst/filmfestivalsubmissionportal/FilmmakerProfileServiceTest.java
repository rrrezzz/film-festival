package edu.sst.filmfestivalsubmissionportal;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import edu.sst.filmfestivalsubmissionportal.service.FilmmakerProfileService;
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
class FilmmakerProfileServiceTest {

    @Mock
    private FilmmakerProfileRepository profileRepository;

    @InjectMocks
    private FilmmakerProfileService profileService;

    @Test
    void createNormalizesEmailAndDeduplicatesTagsCaseInsensitively() {
        when(profileRepository.findByEmailIgnoreCase("mira@example.test")).thenReturn(Optional.empty());
        when(profileRepository.saveAndFlush(any(FilmmakerProfile.class))).thenAnswer(invocation -> {
            FilmmakerProfile saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });

        FilmmakerProfileResponse response = profileService.create(new FilmmakerProfileCreateRequest(
                "  Mira Sen  ",
                "  Mira@Example.Test ",
                "  Independent documentary filmmaker ",
                List.of("documentary", "Documentary", " indie ")
        ));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Mira Sen");
        assertThat(response.email()).isEqualTo("mira@example.test");
        assertThat(response.bio()).isEqualTo("Independent documentary filmmaker");
        assertThat(response.tags()).containsExactly("documentary", "indie");
    }

    @Test
    void createRejectsDuplicateEmailWith409() {
        FilmmakerProfile existing = new FilmmakerProfile("Mira Sen", "mira@example.test", "Bio", Set.of("doc"));
        ReflectionTestUtils.setField(existing, "id", 1L);
        when(profileRepository.findByEmailIgnoreCase("mira@example.test")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> profileService.create(new FilmmakerProfileCreateRequest(
                "Other Person",
                "MIRA@example.test",
                "Bio",
                List.of("doc")
        )))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void createRejectsInvalidEmailAndBlankTagsWith400() {
        assertThatThrownBy(() -> profileService.create(new FilmmakerProfileCreateRequest(
                "Mira Sen",
                "not-an-email",
                "Bio",
                List.of("documentary")
        )))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);

        assertThatThrownBy(() -> profileService.create(new FilmmakerProfileCreateRequest(
                "Mira Sen",
                "mira@example.test",
                "Bio",
                List.of("   ")
        )))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void replaceAllowsKeepingSameEmailAndPreservesId() {
        FilmmakerProfile existing = new FilmmakerProfile(
                "Mira Sen", "mira@example.test", "Old bio", Set.of("documentary"));
        ReflectionTestUtils.setField(existing, "id", 5L);

        when(profileRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(profileRepository.findByEmailIgnoreCase("mira@example.test")).thenReturn(Optional.of(existing));
        when(profileRepository.saveAndFlush(existing)).thenReturn(existing);

        FilmmakerProfileResponse updated = profileService.replace(5L, new FilmmakerProfileReplaceRequest(
                "Mira Sen",
                "MIRA@example.test",
                "New bio",
                List.of("short-film")
        ));

        assertThat(updated.id()).isEqualTo(5L);
        assertThat(updated.bio()).isEqualTo("New bio");
        assertThat(updated.tags()).containsExactly("short-film");
    }

    @Test
    void patchPreservesOmittedFieldsAndAllowsClearingBioWithNull() {
        FilmmakerProfile existing = new FilmmakerProfile(
                "Mira Sen", "mira@example.test", "Old bio", Set.of("documentary"));
        ReflectionTestUtils.setField(existing, "id", 1L);

        when(profileRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(profileRepository.saveAndFlush(existing)).thenReturn(existing);

        FilmmakerProfilePatchRequest patchRequest = new FilmmakerProfilePatchRequest();
        patchRequest.setBio(null);

        FilmmakerProfileResponse patched = profileService.patch(1L, patchRequest);

        assertThat(patched.id()).isEqualTo(1L);
        assertThat(patched.name()).isEqualTo("Mira Sen");
        assertThat(patched.email()).isEqualTo("mira@example.test");
        assertThat(patched.bio()).isNull();
        assertThat(patched.tags()).containsExactly("documentary");
    }

    @Test
    void patchRejectsExplicitNullOnRequiredField() {
        FilmmakerProfile existing = new FilmmakerProfile(
                "Mira Sen", "mira@example.test", "Old bio", Set.of("documentary"));
        ReflectionTestUtils.setField(existing, "id", 1L);
        when(profileRepository.findById(1L)).thenReturn(Optional.of(existing));

        FilmmakerProfilePatchRequest patchRequest = new FilmmakerProfilePatchRequest();
        patchRequest.setName(null);

        assertThatThrownBy(() -> profileService.patch(1L, patchRequest))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void searchByTagRejectsBlankTag() {
        assertThatThrownBy(() -> profileService.searchByTag("   "))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(ex -> ((ResponseStatusException) ex).getStatusCode())
                .isEqualTo(HttpStatus.BAD_REQUEST);
    }
}
