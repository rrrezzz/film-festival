package edu.sst.filmfestivalsubmissionportal;

import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.Query;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class RepositoryQueryContractTest {

    @Test
    void filmmakerProfileRepositoryExposesRequiredMethodsAndJpql() throws Exception {
        Method byEmail = FilmmakerProfileRepository.class.getMethod("findByEmailIgnoreCase", String.class);
        assertThat(byEmail).isNotNull();

        Method byTag = FilmmakerProfileRepository.class.getMethod("findDistinctByTag", String.class);
        Query query = byTag.getAnnotation(Query.class);
        assertThat(query).isNotNull();
        assertThat(query.value())
                .containsIgnoringCase("DISTINCT")
                .containsIgnoringCase("LOWER(t) = LOWER(:tag)");
    }

    @Test
    void filmEntryRepositoryExposesRequiredMethodsAndJpql() throws Exception {
        Method byOwner = FilmEntryRepository.class.getMethod("findByOwner_Id", Long.class);
        assertThat(byOwner).isNotNull();

        Method byTag = FilmEntryRepository.class.getMethod("findDistinctByTag", String.class);
        Query query = byTag.getAnnotation(Query.class);
        assertThat(query).isNotNull();
        assertThat(query.value())
                .containsIgnoringCase("DISTINCT")
                .containsIgnoringCase("LOWER(t) = LOWER(:tag)");
    }
}
