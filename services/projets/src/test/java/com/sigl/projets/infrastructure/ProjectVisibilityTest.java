package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.sigl.projets.application.ProjectService;
import com.sigl.projets.application.ApprenticeDirectory;
import com.sigl.projets.application.ProjectService.ProjectDetails;
import com.sigl.projets.application.ProjectService.ProjectFilter;
import com.sigl.projets.application.ProjectService.TeamView;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.Milestone;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.domain.VisibilityLevel;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

/** Story L01 and rule R8 against PostgreSQL: the visibility filter is a database query. */
@Import(ProjectService.class)
class ProjectVisibilityTest extends PostgresMigrationTest {

  private static final LocalDate START = LocalDate.of(2026, 9, 1);
  private static final LocalDate END = LocalDate.of(2027, 6, 30);

  @Autowired ProjectService service;
  @MockBean ApprenticeDirectory apprentices;

  private final UUID manager = UUID.randomUUID();
  private final UUID teamMember = UUID.randomUUID();
  private final UUID authorizedByName = UUID.randomUUID();
  private final UUID otherCollaborator = UUID.randomUUID();
  private final UUID managementUser = UUID.randomUUID();
  private final UUID masterOfMember = UUID.randomUUID();

  private UUID internalPublic;
  private UUID restricted;
  private UUID confidential;

  @BeforeEach
  void createProjects() {
    internalPublic =
        project("Intranet public", "Shared documents", "INTERNAL_PUBLIC", "IN_PROGRESS");
    restricted = project("Intranet restricted", "HR portal", "RESTRICTED", "IN_PROGRESS");
    confidential = project("Intranet confidential", "Merger", "CONFIDENTIAL", "DRAFT");
    // A team member and a user authorized by name on both non-public projects: membership opens
    // RESTRICTED only, the authorization by name opens CONFIDENTIAL only.
    for (UUID project : List.of(restricted, confidential)) {
      addTeam(project, "Back-end", teamMember);
      jdbc.update(
          "INSERT INTO project_authorized_user (project_id, user_id) VALUES (?, ?)",
          project,
          authorizedByName);
    }
  }

  private UUID project(String name, String description, String visibility, String status) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO project (id, manager_id, name, status, description, client,
                             start_date, end_date, visibility_level)
        VALUES (?, ?, ?, ?, ?, 'client', ?, ?, ?)
        """,
        id, manager, name, status, description, Date.valueOf(START), Date.valueOf(END), visibility);
    return id;
  }

  private UUID addTeam(UUID project, String name, UUID member) {
    UUID team = UUID.randomUUID();
    jdbc.update("INSERT INTO team (id, project_id, name) VALUES (?, ?, ?)", team, project, name);
    jdbc.update("INSERT INTO team_member (team_id, user_id) VALUES (?, ?)", team, member);
    return team;
  }

  private static Viewer collaborator(UUID user) {
    return new Viewer(user, false, false);
  }

  private static ProjectFilter filterBy(String text) {
    return new ProjectFilter(text, null, null);
  }

  private List<UUID> visibleTo(UUID user, boolean management) {
    return service.search(new Viewer(user, management, false), filterBy(null)).stream()
        .map(Project::getId)
        .toList();
  }

  @Test
  void anyCollaboratorSeesOnlyInternalPublicProjects() {
    assertThat(visibleTo(otherCollaborator, false)).containsExactly(internalPublic);
  }

  @Test
  void aTeamMemberSeesTheRestrictedProjectButNotTheConfidentialOne() {
    assertThat(visibleTo(teamMember, false)).containsExactlyInAnyOrder(internalPublic, restricted);
  }

  @Test
  void theManagementSeesRestrictedProjectsButNotConfidentialOnes() {
    assertThat(visibleTo(managementUser, true))
        .containsExactlyInAnyOrder(internalPublic, restricted);
  }

  @Test
  void aUserAuthorizedByNameSeesTheConfidentialProjectOnly() {
    assertThat(visibleTo(authorizedByName, false))
        .containsExactlyInAnyOrder(internalPublic, confidential);
  }

  @Test
  void theProjectManagerSeesAllTheirProjects() {
    assertThat(visibleTo(manager, false))
        .containsExactlyInAnyOrder(internalPublic, restricted, confidential);
  }

  @Test
  void searchMatchesNameOrDescriptionWhateverTheCase() {
    UUID byDescription = project("HR portal", "The new INTRANET of HR", "INTERNAL_PUBLIC", "DRAFT");
    project("Extranet", "Customer portal", "INTERNAL_PUBLIC", "DRAFT");

    List<Project> found = service.search(collaborator(otherCollaborator), filterBy("intranet"));

    assertThat(found)
        .extracting(Project::getId)
        .containsExactlyInAnyOrder(internalPublic, byDescription);
  }

  @Test
  void hiddenProjectsNeverMatchASearch() {
    List<Project> found = service.search(collaborator(otherCollaborator), filterBy("restricted"));

    assertThat(found).isEmpty();
  }

  @Test
  void wildcardsInTheSearchTextAreLiteral() {
    UUID withPercent = project("Budget 100% cloud", "Migration", "INTERNAL_PUBLIC", "DRAFT");
    project("1000 users", "Load test", "INTERNAL_PUBLIC", "DRAFT");

    assertThat(service.search(collaborator(otherCollaborator), filterBy("100%")))
        .extracting(Project::getId)
        .containsExactly(withPercent);
  }

  @Test
  void resultsAreSortedByName() {
    project("Accounting", "Ledger", "INTERNAL_PUBLIC", "DRAFT");

    assertThat(service.search(collaborator(otherCollaborator), filterBy(null)))
        .extracting(Project::getName)
        .containsExactly("Accounting", "Intranet public");
  }

  @Test
  void theStatusFilterKeepsOnlyThatStatus() {
    ProjectFilter drafts = new ProjectFilter(null, ProjectStatus.DRAFT, null);
    assertThat(service.search(collaborator(manager), drafts))
        .extracting(Project::getId)
        .containsExactly(confidential);
  }

  @Test
  void aHiddenProjectAndAnUnknownOneAreRefusedAlike() {
    Viewer viewer = collaborator(otherCollaborator);

    assertThatThrownBy(() -> service.details(viewer, confidential))
        .isInstanceOf(ForbiddenActionException.class)
        .hasMessage("You do not have access to this project");
    assertThatThrownBy(() -> service.details(viewer, UUID.randomUUID()))
        .isInstanceOf(ForbiddenActionException.class)
        .hasMessage("You do not have access to this project");
  }

  @Test
  void aVisibleProjectComesWithItsTeamsAndMilestonesInOrder() {
    addTeam(restricted, "Analytics", UUID.randomUUID());
    insertMilestone(restricted, "Delivery", END);
    insertMilestone(restricted, "Kick-off", START);

    ProjectDetails details = service.details(collaborator(teamMember), restricted);

    assertThat(details.project().getName()).isEqualTo("Intranet restricted");
    assertThat(details.teams()).extracting(TeamView::name).containsExactly("Analytics", "Back-end");
    assertThat(details.teams().get(1).memberIds()).containsExactly(teamMember);
    assertThat(details.milestones())
        .extracting(Milestone::getLabel)
        .containsExactly("Kick-off", "Delivery");
  }

  @Test
  void aUserIsAuthorizedByNameOnceOnAProject() {
    assertThatThrownBy(
            () ->
                jdbc.update(
                    "INSERT INTO project_authorized_user (project_id, user_id) VALUES (?, ?)",
                    confidential,
                    authorizedByName))
        .isInstanceOf(DuplicateKeyException.class);
  }

  @Test
  void anAuthorizationNeedsAnExistingProject() {
    assertThatThrownBy(
            () ->
                jdbc.update(
                    "INSERT INTO project_authorized_user (project_id, user_id) VALUES (?, ?)",
                    UUID.randomUUID(),
                    authorizedByName))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  private void insertMilestone(UUID project, String label, LocalDate dueDate) {
    jdbc.update(
        "INSERT INTO milestone (id, project_id, label, due_date) VALUES (?, ?, ?, ?)",
        UUID.randomUUID(), project, label, Date.valueOf(dueDate));
  }

  private List<UUID> visibleToMaster(UUID master, Set<UUID> apprenticesOfMaster) {
    when(apprentices.apprenticesSupervisedBy(master)).thenReturn(apprenticesOfMaster);
    return service.search(new Viewer(master, false, true), filterBy(null))
        .stream()
        .map(Project::getId)
        .toList();
  }

  @Test
  void theMasterOfAnApprenticeMemberSeesTheRestrictedProjectButNotTheConfidentialOne() {
    assertThat(visibleToMaster(masterOfMember, Set.of(teamMember)))
        .containsExactlyInAnyOrder(internalPublic, restricted);
  }

  @Test
  void aMasterWhoseApprenticesAreNotMembersSeesOnlyInternalPublicProjects() {
    assertThat(visibleToMaster(masterOfMember, Set.of(UUID.randomUUID())))
        .containsExactly(internalPublic);
  }

  @Test
  void theMasterOfAnApprenticeMemberOpensTheRestrictedProjectPage() {
    when(apprentices.apprenticesSupervisedBy(masterOfMember)).thenReturn(Set.of(teamMember));

    Viewer master = new Viewer(masterOfMember, false, true);

    assertThat(service.details(master, restricted).project().getId()).isEqualTo(restricted);
  }

  @Test
  void theVisibilityFilterKeepsOnlyThatLevelAmongVisibleProjects() {
    assertThat(
            service.search(
                collaborator(manager),
                new ProjectFilter(null, null, VisibilityLevel.RESTRICTED)))
        .extracting(Project::getId)
        .containsExactly(restricted);
    assertThat(
            service.search(
                collaborator(otherCollaborator),
                new ProjectFilter(null, null, VisibilityLevel.CONFIDENTIAL)))
        .isEmpty();
  }
}
