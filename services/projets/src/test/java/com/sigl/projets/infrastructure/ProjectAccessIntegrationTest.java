package com.sigl.projets.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sigl.projets.application.ApprenticeDirectory;
import com.sigl.projets.application.ProjectAccessService;
import com.sigl.projets.application.ProjectService;
import com.sigl.projets.application.ProjectService.ProjectFilter;
import com.sigl.projets.application.ProjectService.Viewer;
import com.sigl.projets.domain.ForbiddenActionException;
import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.VisibilityLevel;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;

/** Story C02 against PostgreSQL: a level changed by the manager is what rule R8 then applies. */
@Import({ProjectService.class, ProjectAccessService.class})
class ProjectAccessIntegrationTest extends PostgresMigrationTest {

  @Autowired ProjectService projects;
  @Autowired ProjectAccessService access;
  @Autowired TestEntityManager entities;
  @MockBean ApprenticeDirectory apprentices;

  private final UUID manager = UUID.randomUUID();
  private final UUID member = UUID.randomUUID();
  private final UUID collaborator = UUID.randomUUID();
  private final UUID outsider = UUID.randomUUID();
  private final UUID managementUser = UUID.randomUUID();
  private UUID project;

  @BeforeEach
  void createProject() {
    project = UUID.randomUUID();
    jdbc.update(
        """
        INSERT INTO project (id, manager_id, name, status, description, client,
                             start_date, end_date, visibility_level)
        VALUES (?, ?, ?, 'IN_PROGRESS', 'Merger', 'client', ?, ?, 'INTERNAL_PUBLIC')
        """,
        project, manager, "Project " + project, Date.valueOf(LocalDate.of(2026, 9, 1)), Date.valueOf(LocalDate.of(2027, 6, 30)));
    UUID team = UUID.randomUUID();
    jdbc.update("INSERT INTO team (id, project_id, name) VALUES (?, ?, 'Back-end')", team, project);
    jdbc.update("INSERT INTO team_member (team_id, user_id) VALUES (?, ?)", team, member);
  }

  private List<UUID> visibleTo(UUID user, boolean management) {
    return projects.search(new Viewer(user, management, false), new ProjectFilter(null, null, null)).stream()
        .map(Project::getId)
        .filter(project::equals)
        .toList();
  }

  private void reload() {
    entities.flush();
    entities.clear();
  }

  @Test
  void aRestrictedProjectIsHiddenFromACollaboratorWhoIsNotAMember() {
    access.changeVisibility(manager, project, VisibilityLevel.RESTRICTED);
    reload();

    assertThat(visibleTo(outsider, false)).isEmpty();
    assertThatThrownBy(() -> projects.details(new Viewer(outsider, false, false), project))
        .isInstanceOf(ForbiddenActionException.class);
    assertThat(visibleTo(member, false)).containsExactly(project);
  }

  @Test
  void aConfidentialProjectIsSeenByTheManagerAndTheNamedCollaboratorOnly() {
    access.changeVisibility(manager, project, VisibilityLevel.CONFIDENTIAL);
    access.authorizeByName(manager, project, Set.of(collaborator));
    reload();

    assertThat(visibleTo(manager, false)).containsExactly(project);
    assertThat(visibleTo(collaborator, false)).containsExactly(project);
    assertThat(visibleTo(managementUser, true)).isEmpty();
    assertThat(visibleTo(member, false)).isEmpty();
  }

  @Test
  void theNamedAccessIsKeptAfterAReload() {
    access.authorizeByName(manager, project, Set.of(collaborator, outsider));
    reload();
    access.authorizeByName(manager, project, Set.of(collaborator));
    reload();

    assertThat(jdbc.queryForList("SELECT user_id FROM project_authorized_user WHERE project_id = ?", UUID.class, project))
        .containsExactly(collaborator);
  }

  @Test
  void aMemberWhoIsNotTheManagerCannotChangeTheLevel() {
    assertThatThrownBy(() -> access.changeVisibility(member, project, VisibilityLevel.CONFIDENTIAL))
        .isInstanceOf(ForbiddenActionException.class);
  }

  @Test
  void anUnknownProjectGetsTheSameRefusal() {
    assertThatThrownBy(() -> access.changeVisibility(manager, UUID.randomUUID(), VisibilityLevel.RESTRICTED))
        .isInstanceOf(ForbiddenActionException.class);
  }
}
