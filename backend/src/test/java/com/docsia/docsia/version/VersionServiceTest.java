package com.docsia.docsia.version;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
public class VersionServiceTest {
  private static final Instant NOW = Instant.parse("2026-12-13T09:00:00Z");

  @Mock private TechnologyRepository technologies;

  @Mock private DocVersionRepository docVersions;

  private VersionService service;

  @BeforeEach
  void setUp() {
    service = new VersionService(technologies, docVersions, Clock.fixed(NOW, ZoneOffset.UTC));
  }

  @Test
  void resolveScope_withoutVersion_returnsLatestReadyVersion() {
    Technology boot = technology("spring-boot");
    when(technologies.findBySlugAndEnabledTrue("spring-boot")).thenReturn(Optional.of(boot));
    when(docVersions.findByTechnologyId(boot.getId()))
        .thenReturn(
            List.of(
                version(boot, "3.5", DocVersionStatus.READY),
                version(boot, "4.1", DocVersionStatus.READY),
                version(boot, "4.2", DocVersionStatus.DEGRADED)));

    assertThat(service.resolveScope("spring-boot", null))
        .containsExactly(new ResolvedVersion("spring-boot", "4.1"));
  }

  @Test
  void resolveScope_withRequestedVersion_returnsThatVersion() {
    Technology boot = technology("spring-boot");
    when(technologies.findBySlugAndEnabledTrue("spring-boot")).thenReturn(Optional.of(boot));
    when(docVersions.findByTechnologyId(boot.getId()))
        .thenReturn(
            List.of(
                version(boot, "3.5", DocVersionStatus.READY),
                version(boot, "4.1", DocVersionStatus.READY)));

    assertThat(service.resolveScope("spring-boot", "3.5"))
        .containsExactly(new ResolvedVersion("spring-boot", "3.5"));
  }

  @Test
  void resolveScope_unknownVersion_throwsWithAvailableVersions() {
    Technology boot = technology("spring-boot");
    when(technologies.findBySlugAndEnabledTrue("spring-boot")).thenReturn(Optional.of(boot));
    when(docVersions.findByTechnologyId(boot.getId()))
        .thenReturn(List.of(version(boot, "4.1", DocVersionStatus.READY)));

    assertThatThrownBy(() -> service.resolveScope("spring-boot", "9.9"))
        .isInstanceOfSatisfying(
            VersionNotAvailableException.class,
            e -> {
              assertThat(e.code()).isEqualTo("version-not-available");
              assertThat(e.getAvailableVersions()).containsExactly("4.1");
            });
  }

  @Test
  void resolveScope_unknownTechnology_throws() {
    when(technologies.findBySlugAndEnabledTrue("inconnue")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.resolveScope("inconnue", null))
        .isInstanceOf(TechnologyNotFoundException.class);
  }

  @Test
  void resolveScope_versionWithoutTechnology_throws() {
    assertThatThrownBy(() -> service.resolveScope(null, "4.1"))
        .isInstanceOf(VersionRequiresTechnologyException.class);
  }

  @Test
  void resolveScope_autoMode_returnsLatestStableOfEachTechnologyWithReadyVersion() {
    Technology boot = technology("spring-boot");
    Technology java = technology("java-se");
    Technology empty = technology("spring-security");
    when(technologies.findByEnabledTrueOrderByNameAsc()).thenReturn(List.of(java, boot, empty));
    when(docVersions.findByTechnologyId(java.getId()))
        .thenReturn(
            List.of(
                version(java, "17", DocVersionStatus.READY),
                version(java, "21", DocVersionStatus.READY)));
    when(docVersions.findByTechnologyId(boot.getId()))
        .thenReturn(List.of(version(boot, "4.1", DocVersionStatus.READY)));
    when(docVersions.findByTechnologyId(empty.getId()))
        .thenReturn(List.of(version(empty, "7.0", DocVersionStatus.PENDING)));

    assertThat(service.resolveScope(null, null))
        .containsExactly(
            new ResolvedVersion("java-se", "21"), new ResolvedVersion("spring-boot", "4.1"));
  }

  @Test
  void listVersions_marksTheLatestVersion() {
    Technology boot = technology("spring-boot");
    when(technologies.findBySlugAndEnabledTrue("spring-boot")).thenReturn(Optional.of(boot));
    when(docVersions.findByTechnologyId(boot.getId()))
        .thenReturn(
            List.of(
                version(boot, "3.5", DocVersionStatus.READY),
                version(boot, "4.1", DocVersionStatus.READY),
                version(boot, "4.2", DocVersionStatus.DEGRADED)));

    TechnologyVersions result = service.listVersions("spring-boot");

    assertThat(result.latestStable()).isEqualTo("4.1");
    assertThat(result.versions()).extracting(VersionSummary::version).containsExactly("4.1", "3.5");
    assertThat(result.versions()).extracting(VersionSummary::latest).containsExactly(true, false);
  }

  @Test
  void refreshLatestStable_movesTheFlagToTheNewestReadyVersion() {
    Technology boot = technology("spring-boot");
    DocVersion v40 = version(boot, "4.0", DocVersionStatus.READY);
    v40.markLatestStable(true, NOW);
    DocVersion v41 = version(boot, "4.1", DocVersionStatus.READY);
    when(technologies.findById(boot.getId())).thenReturn(Optional.of(boot));
    when(docVersions.findByTechnologyId(boot.getId())).thenReturn(List.of(v40, v41));
    when(docVersions.findById(v41.getId())).thenReturn(Optional.of(v41));

    service.refreshLatestStable(boot.getId());

    InOrder order = inOrder(docVersions);
    order.verify(docVersions).clearLatestStable(boot.getId(), NOW);
    assertThat(v41.isLatestStable()).isTrue();
  }

  @Test
  void refreshLatestStable_whenAlreadyConsistent_doesNotTouchTheDatabase() {
    Technology boot = technology("spring-boot");
    DocVersion v41 = version(boot, "4.1", DocVersionStatus.READY);
    v41.markLatestStable(true, NOW);
    when(technologies.findById(boot.getId())).thenReturn(Optional.of(boot));
    when(docVersions.findByTechnologyId(boot.getId())).thenReturn(List.of(v41));

    service.refreshLatestStable(boot.getId());

    verify(docVersions, never()).clearLatestStable(any(), any());
  }

  private static Technology technology(String slug) {
    Technology technology = new Technology(slug, slug, null, NOW);
    ReflectionTestUtils.setField(technology, "id", UUID.randomUUID());
    return technology;
  }

  private static DocVersion version(Technology technology, String number, DocVersionStatus status) {
    DocVersion version = new DocVersion(technology, number, false, null, NOW);
    ReflectionTestUtils.setField(version, "id", UUID.randomUUID());
    version.changeStatus(status, NOW);
    return version;
  }
}
