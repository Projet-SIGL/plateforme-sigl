package com.sigl.projets.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.sigl.projets.application.ProjectService.NewProject;
import com.sigl.projets.application.ProjectService.ProjectDetails;
import com.sigl.projets.application.ProjectService.ProjectFilter;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.DuplicateResourceException;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.InvalidRequestException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.domain.Team;
import com.sigl.projets.domain.VisibilityLevel;
import com.sigl.projets.infrastructure.MilestoneRepository;
import com.sigl.projets.infrastructure.ProjectRepository;
import com.sigl.projets.infrastructure.TeamRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

  @Mock ProjectRepository projects;
  @Mock TeamRepository teams;
  @Mock MilestoneRepository milestones;
  @Mock ApprenticeDirectory apprentices;

  private ProjectService service;
  private final UUID manager = UUID.randomUUID();

  private static NewProject request(String name, LocalDate start, LocalDate end) {
    return new NewProject(name, "Nouvel intranet", "DSI", start, end, VisibilityLevel.INTERNAL_PUBLIC);
  }

  @BeforeEach
  void setUp() {
    service = new ProjectService(projects, teams, milestones, apprentices);
  }

  @Test
  void theProjectIsSavedWithItsCreatorAsManager() {
    when(projects.existsByNameIgnoreCase("Refonte de l'intranet")).thenReturn(false);
    when(projects.save(any(Project.class))).thenAnswer(i -> i.getArgument(0));

    Project project =
        service.create(
            manager,
            request("Refonte de l'intranet", LocalDate.of(2030, 4, 1), LocalDate.of(2030, 6, 30)));

    assertThat(project.getManagerId()).isEqualTo(manager);
    verify(projects).save(project);
  }

  @Test
  void aSecondProjectWithTheSameNameIsRefused() {
    when(projects.existsByNameIgnoreCase("Refonte de l'intranet")).thenReturn(true);

    assertThatThrownBy(
            () ->
                service.create(
                    manager,
                    request(
                        "Refonte de l'intranet", LocalDate.of(2030, 4, 1), LocalDate.of(2030, 6, 30))))
        .isInstanceOf(DuplicateResourceException.class);
    verify(projects, never()).save(any());
  }

  @Test
  void inconsistentDatesAreRefusedBeforeAnyQuery() {
    assertThatThrownBy(
            () ->
                service.create(
                    manager, request("P", LocalDate.of(2030, 6, 30), LocalDate.of(2030, 4, 1))))
        .isInstanceOf(InvalidRequestException.class);
    verify(projects, never()).save(any());
  }

  @SuppressWarnings("unchecked")
  private static Specification<Project> anySpec() {
    return any(Specification.class);
  }

  private final Viewer collaborator = new Viewer(UUID.randomUUID(), false, false);

  private Project existingProject() {
    return Project.create(
        manager, "Intranet", "New intranet", "IT department", LocalDate.of(2030, 4, 1),
        LocalDate.of(2030, 6, 30), VisibilityLevel.INTERNAL_PUBLIC);
  }

  @Test
  void searchReturnsWhatTheVisibilityFilterFinds() {
    Project project = existingProject();
    when(projects.findAll(anySpec(), any(Sort.class))).thenReturn(List.of(project));

    ProjectFilter filter = new ProjectFilter("intranet", ProjectStatus.DRAFT, null);
    assertThat(service.search(collaborator, filter))
        .containsExactly(project);
  }

  @Test
  void aHiddenOrUnknownProjectIsForbiddenWithoutDetails() {
    when(projects.findOne(anySpec())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> service.details(collaborator, UUID.randomUUID()))
        .isInstanceOf(ForbiddenActionException.class)
        .hasMessage(ProjectService.NO_ACCESS);
    verify(teams, never()).findByProjectIdOrderByName(any());
    verify(milestones, never()).findByProjectIdOrderByDueDate(any());
  }

  @Test
  void aVisibleProjectComesWithItsTeamsAndMilestones() {
    Project project = existingProject();
    UUID member = UUID.randomUUID();
    Team team = new Team(project.getId(), "Back-end");
    team.replaceMembers(Set.of(member));
    Milestone milestone = Milestone.plan(project, "Kick-off", LocalDate.of(2030, 4, 15));
    when(projects.findOne(anySpec())).thenReturn(Optional.of(project));
    when(teams.findByProjectIdOrderByName(project.getId())).thenReturn(List.of(team));
    when(milestones.findByProjectIdOrderByDueDate(project.getId())).thenReturn(List.of(milestone));

    ProjectDetails details = service.details(collaborator, project.getId());

    assertThat(details.project()).isSameAs(project);
    assertThat(details.teams())
        .singleElement()
        .satisfies(t -> assertThat(t.memberIds()).containsExactly(member));
    assertThat(details.milestones()).containsExactly(milestone);
  }

  @Test
  void theApprenticesOfAMasterAreLookedUp() {
    Viewer master = new Viewer(UUID.randomUUID(), false, true);
    when(apprentices.apprenticesSupervisedBy(master.userId())).thenReturn(Set.of());

    service.search(master, new ProjectFilter(null, null, null));

    verify(apprentices).apprenticesSupervisedBy(master.userId());
  }

  @Test
  void theApprenticeDirectoryIsNotCalledForOtherUsers() {
    service.search(collaborator, new ProjectFilter(null, null, null));

    verifyNoInteractions(apprentices);
  }
}
