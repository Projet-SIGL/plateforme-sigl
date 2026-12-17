package com.sigl.projets.infrastructure;

import com.sigl.projets.domain.Project;
import com.sigl.projets.domain.ProjectStatus;
import com.sigl.projets.domain.Team;
import com.sigl.projets.domain.VisibilityLevel;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * Project filters run by the database. Rule R8 lives only here, so that the search and the
 * direct access to a project can never disagree on who sees what.
 */
public final class ProjectSpecifications {

  private static final char LIKE_ESCAPE = '\\';

  private ProjectSpecifications() {}

  /**
   * Rule R8: INTERNAL_PUBLIC for every user; RESTRICTED for the members of the project teams,
   * their leads (the project manager, and the apprenticeship master of an apprentice member) and
   * the management; CONFIDENTIAL for the project manager and the users authorized by name only.
   *
   * @param supervisedApprentices the user ids of the apprentices this user supervises as a master
   */
  public static Specification<Project> visibleTo(
      UUID userId, boolean management, Set<UUID> supervisedApprentices) {
    return (project, query, cb) -> {
      Path<VisibilityLevel> level = project.get("visibilityLevel");
      Set<UUID> members = new HashSet<>(supervisedApprentices);
      members.add(userId);
      Predicate restrictedAccess =
          management
              ? cb.conjunction()
              : cb.exists(teamMembership(project, query.subquery(UUID.class), cb, members));
      Predicate authorizedByName =
          cb.isMember(userId, project.<Set<UUID>>get("authorizedUserIds"));
      return cb.or(
          cb.equal(level, VisibilityLevel.INTERNAL_PUBLIC),
          cb.equal(project.get("managerId"), userId),
          cb.and(cb.equal(level, VisibilityLevel.RESTRICTED), restrictedAccess),
          cb.and(cb.equal(level, VisibilityLevel.CONFIDENTIAL), authorizedByName));
    };
  }

  /** A team of the project has at least one of these users as a member. */
  private static Subquery<UUID> teamMembership(
      Root<Project> project, Subquery<UUID> subquery, CriteriaBuilder cb, Set<UUID> users) {
    Root<Team> team = subquery.from(Team.class);
    Join<Team, UUID> member = team.join("memberIds");
    return subquery
        .select(team.get("id"))
        .where(cb.equal(team.get("projectId"), project.get("id")), member.in(users));
  }

  /** Case-insensitive match on the name or the description; a blank text matches everything. */
  public static Specification<Project> nameOrDescriptionContains(String text) {
    return (project, query, cb) -> {
      if (text == null || text.isBlank()) {
        return cb.conjunction();
      }
      String pattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT)) + "%";
      return cb.or(
          cb.like(cb.lower(project.get("name")), pattern, LIKE_ESCAPE),
          cb.like(cb.lower(project.get("description")), pattern, LIKE_ESCAPE));
    };
  }

  /** No status means every status. */
  public static Specification<Project> hasStatus(ProjectStatus status) {
    return (project, query, cb) ->
        status == null ? cb.conjunction() : cb.equal(project.get("status"), status);
  }

  /** No visibility level means every level the viewer may see. */
  public static Specification<Project> hasVisibilityLevel(VisibilityLevel visibilityLevel) {
    return (project, query, cb) ->
        visibilityLevel == null
            ? cb.conjunction()
            : cb.equal(project.get("visibilityLevel"), visibilityLevel);
  }

  public static Specification<Project> hasId(UUID projectId) {
    return (project, query, cb) -> cb.equal(project.get("id"), projectId);
  }

  private static String escapeLike(String text) {
    return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
  }
}
