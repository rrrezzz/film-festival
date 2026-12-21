package edu.sst.filmfestivalsubmissionportal;

import edu.sst.filmfestivalsubmissionportal.controller.FilmEntryController;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.service.FilmEntryService;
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

@WebMvcTest(FilmEntryController.class)
class FilmEntryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FilmEntryService entryService;

    @Test
    void createReturns201WithDtoFields() throws Exception {
        FilmEntryResponse response = new FilmEntryResponse(
                10L,
                "Night Market",
                "Short documentary about an evening market",
                List.of("short-film"),
                1L
        );
        when(entryService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Night Market",
                                  "synopsis": "Short documentary about an evening market",
                                  "tags": ["short-film"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.title").value("Night Market"))
                .andExpect(jsonPath("$.synopsis").value("Short documentary about an evening market"))
                .andExpect(jsonPath("$.tags[0]").value("short-film"))
                .andExpect(jsonPath("$.ownerId").value(1));
    }

    @Test
    void findByOwnerIdReturnsListings() throws Exception {
        FilmEntryResponse response = new FilmEntryResponse(
                10L,
                "Night Market",
                "Short documentary about an evening market",
                List.of("short-film"),
                1L
        );
        when(entryService.findByOwnerId(1L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/listings/by-owner/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].ownerId").value(1));
    }

    @Test
    void findByOwnerIdReturns404ForUnknownOwner() throws Exception {
        when(entryService.findByOwnerId(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found: 999"));

        mockMvc.perform(get("/api/listings/by-owner/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void findAllReturnsEmptyArrayWhenNoEntriesExist() throws Exception {
        when(entryService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void replaceReturns200() throws Exception {
        FilmEntryResponse updated = new FilmEntryResponse(
                10L,
                "Night Market (Cut 2)",
                "Updated synopsis",
                List.of("short-film", "documentary"),
                1L
        );
        when(entryService.replace(eq(10L), any())).thenReturn(updated);

        mockMvc.perform(put("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Night Market (Cut 2)",
                                  "synopsis": "Updated synopsis",
                                  "tags": ["short-film", "documentary"],
                                  "ownerId": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Night Market (Cut 2)"));
    }

    @Test
    void patchDistinguishesOmittedFieldsFromExplicitNull() throws Exception {
        FilmEntryResponse patched = new FilmEntryResponse(
                10L,
                "Night Market",
                null,
                List.of("short-film"),
                1L
        );
        when(entryService.patch(eq(10L), any())).thenReturn(patched);

        mockMvc.perform(patch("/api/listings/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "synopsis": null
                                }
                                """))
                .andExpect(status().isOk());

        ArgumentCaptor<FilmEntryPatchRequest> captor = ArgumentCaptor.forClass(FilmEntryPatchRequest.class);
        verify(entryService).patch(eq(10L), captor.capture());

        FilmEntryPatchRequest sent = captor.getValue();
        assertThat(sent.hasSynopsis()).isTrue();
        assertThat(sent.getSynopsis()).isNull();
        assertThat(sent.hasTitle()).isFalse();
        assertThat(sent.hasTags()).isFalse();
        assertThat(sent.hasOwnerId()).isFalse();
    }

    @Test
    void searchByTagReturns200() throws Exception {
        when(entryService.searchByTag("Short-Film")).thenReturn(List.of());

        mockMvc.perform(get("/api/listings/search").param("tag", "Short-Film"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }
}
