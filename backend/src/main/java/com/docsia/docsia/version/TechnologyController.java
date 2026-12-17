package com.docsia.docsia.version;

import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/technologies")
public class TechnologyController {
    private static final String SLUG_PATTERN = "[a-z0-9-]{1,50}";
    private final VersionService versionService;

    public TechnologyController(VersionService versionService) {
        this.versionService = versionService;
    }

    @GetMapping
    public List<TechnologySummary> technologies() {
        return versionService.lisTechnologies();
    }

    @GetMapping("/{slug}/versions")
    public TechnologyVersions versions(@PathVariable @Pattern(regexp = SLUG_PATTERN) String slug) {
        return versionService.listVersions(slug);
    }
}
