package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.List;

/**
 * Partial update payload for FilmEntry.
 * Tracks field presence so omitted properties remain unchanged while explicit JSON nulls
 * can be handled distinctly by the service layer.
 */
public class FilmEntryPatchRequest {

    private String title;
    private boolean titlePresent;

    private String synopsis;
    private boolean synopsisPresent;

    private List<String> tags;
    private boolean tagsPresent;

    private Long ownerId;
    private boolean ownerIdPresent;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.titlePresent = true;
    }

    public boolean hasTitle() {
        return titlePresent;
    }

    public String getSynopsis() {
        return synopsis;
    }

    public void setSynopsis(String synopsis) {
        this.synopsis = synopsis;
        this.synopsisPresent = true;
    }

    public boolean hasSynopsis() {
        return synopsisPresent;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
        this.tagsPresent = true;
    }

    public boolean hasTags() {
        return tagsPresent;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdPresent = true;
    }

    public boolean hasOwnerId() {
        return ownerIdPresent;
    }
}
