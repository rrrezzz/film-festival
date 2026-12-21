package edu.sst.filmfestivalsubmissionportal;

import edu.sst.filmfestivalsubmissionportal.controller.FilmmakerProfileController;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.service.FilmmakerProfileService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FilmmakerProfileController.class)
class FilmmakerProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FilmmakerProfileService profileService;

    @Test
    void createReturns201WithDtoFields() throws Exception {
        FilmmakerProfileResponse response = new FilmmakerProfileResponse(
                1L,
                "Mira Sen",
                "mira@example.test",
                "Independent documentary filmmaker",
                List.of("documentary")
        );
        when(profileService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mira Sen",
                                  "email": "mira@example.test",
                                  "bio": "Independent documentary filmmaker",
                                  "tags": ["documentary"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Mira Sen"))
                .andExpect(jsonPath("$.email").value("mira@example.test"))
                .andExpect(jsonPath("$.bio").value("Independent documentary filmmaker"))
                .andExpect(jsonPath("$.tags[0]").value("documentary"));
    }

    @Test
    void findAllReturnsEmptyArrayWhenNoProfilesExist() throws Exception {
        when(profileService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void findByIdReturns404WhenMissing() throws Exception {
        when(profileService.findById(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found: 99"));

        mockMvc.perform(get("/api/profiles/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createReturns409OnDuplicateEmail() throws Exception {
        when(profileService.create(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Duplicate email"));

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mira Clone",
                                  "email": "mira@example.test",
                                  "bio": "Duplicate",
                                  "tags": ["documentary"]
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void replaceReturns200() throws Exception {
        FilmmakerProfileResponse updated = new FilmmakerProfileResponse(
                1L,
                "Mira Sen",
                "mira@example.test",
                "Award-winning documentary filmmaker",
                List.of("documentary", "feature")
        );
        when(profileService.replace(eq(1L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Mira Sen",
                                  "email": "mira@example.test",
                                  "bio": "Award-winning documentary filmmaker",
                                  "tags": ["documentary", "feature"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.bio").value("Award-winning documentary filmmaker"))
                .andExpect(jsonPath("$.tags.length()").value(2));
    }

    @Test
    void patchDistinguishesOmittedFieldsFromExplicitNull() throws Exception {
        FilmmakerProfileResponse patched = new FilmmakerProfileResponse(
                1L,
                "Mira Sen",
                "mira@example.test",
                null,
                List.of("documentary")
        );
        when(profileService.patch(eq(1L), any())).thenReturn(patched);

        mockMvc.perform(patch("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bio": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").doesNotExist());

        ArgumentCaptor<FilmmakerProfilePatchRequest> captor =
                ArgumentCaptor.forClass(FilmmakerProfilePatchRequest.class);
        verify(profileService).patch(eq(1L), captor.capture());

        FilmmakerProfilePatchRequest sent = captor.getValue();
        assertThat(sent.hasBio()).isTrue();
        assertThat(sent.getBio()).isNull();
        assertThat(sent.hasName()).isFalse();
        assertThat(sent.hasEmail()).isFalse();
        assertThat(sent.hasTags()).isFalse();
    }

    @Test
    void searchByTagDelegatesAndReturns200() throws Exception {
        FilmmakerProfileResponse response = new FilmmakerProfileResponse(
                1L,
                "Mira Sen",
                "mira@example.test",
                "Independent documentary filmmaker",
                List.of("documentary")
        );
        when(profileService.searchByTag("DoCuMeNtArY")).thenReturn(List.of(response));

        mockMvc.perform(get("/api/profiles/search").param("tag", "DoCuMeNtArY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Mira Sen"));
    }

    @Test
    void searchWithoutTagReturns400() throws Exception {
        mockMvc.perform(get("/api/profiles/search"))
                .andExpect(status().isBadRequest());
    }
}
