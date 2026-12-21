package edu.sst.filmfestivalsubmissionportal.dto;

import java.util.List;

/**
 * Partial update payload for FilmmakerProfile.
 * Tracks field presence so omitted properties remain unchanged while explicit JSON nulls
 * can be handled distinctly by the service layer.
 */
public class FilmmakerProfilePatchRequest {

    private String name;
    private boolean namePresent;

    private String email;
    private boolean emailPresent;

    private String bio;
    private boolean bioPresent;

    private List<String> tags;
    private boolean tagsPresent;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.namePresent = true;
    }

    public boolean hasName() {
        return namePresent;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailPresent = true;
    }

    public boolean hasEmail() {
        return emailPresent;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
        this.bioPresent = true;
    }

    public boolean hasBio() {
        return bioPresent;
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
}
