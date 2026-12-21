package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.List;

public record FilmEntryReplaceRequest(
        String title,
        String synopsis,
        List<String> tags,
        Long ownerId
) {
}
