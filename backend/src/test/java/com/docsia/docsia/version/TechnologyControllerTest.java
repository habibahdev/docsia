package com.docsia.docsia.version;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TechnologyController.class)
public class TechnologyControllerTest {
  @Autowired private MockMvc mockMvc;

  @MockitoBean private VersionService versionService;

  @Test
  void technologies_returnsSlugNameAndLatestStableVersion() throws Exception {
    when(versionService.lisTechnologies())
        .thenReturn(
            List.of(
                new TechnologySummary("spring-boot", "Spring Boot", "4.1"),
                new TechnologySummary("java-se", "Java SE", null)));

    mockMvc
        .perform(get("/api/v1/technologies"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].slug").value("spring-boot"))
        .andExpect(jsonPath("$[0].name").value("Spring Boot"))
        .andExpect(jsonPath("$[0].latestStableVersion").value("4.1"))
        .andExpect(jsonPath("$[1].latestStableVersion").isEmpty());
  }

  @Test
  void versions_returnsTheStableVersionsOfATechnology() throws Exception {
    when(versionService.listVersions("spring-boot"))
        .thenReturn(
            new TechnologyVersions(
                "spring-boot",
                "4.1",
                List.of(
                    new VersionSummary("4.1", true, false, LocalDate.parse("2026-11-20")),
                    new VersionSummary("3.5", false, false, null))));

    mockMvc
        .perform(get("/api/v1/technologies/spring-boot/versions"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.technology").value("spring-boot"))
        .andExpect(jsonPath("$.latestStable").value("4.1"))
        .andExpect(jsonPath("$.versions[0].latest").value(true))
        .andExpect(jsonPath("$.versions[1].version").value("3.5"));
  }

  @Test
  void versions_unknownTechnology_returnsAProblemWithStatus404() throws Exception {
    when(versionService.listVersions("inconnue"))
        .thenThrow(new TechnologyNotFoundException("inconnue"));

    mockMvc
        .perform(get("/api/v1/technologies/inconnue/versions"))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.type").value("urn:docsia:error:technology-not-found"));
  }

  @Test
  void versions_invalidSlug_returnsAValidationProblem() throws Exception {
    mockMvc
        .perform(get("/api/v1/technologies/Bad_Slug/versions"))
        .andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print())
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.type").value("urn:docsia:error:validation"));
  }
}
