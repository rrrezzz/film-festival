package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.List;

public record FilmmakerProfileCreateRequest(
        String name,
        String email,
        String bio,
        List<String> tags
) {
}
