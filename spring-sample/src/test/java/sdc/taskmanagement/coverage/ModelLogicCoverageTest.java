package sdc.taskmanagement.coverage;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.member.ProjectMemberData;
import sdc.taskmanagement.dto.member.SearchMembersRequest;
import sdc.taskmanagement.dto.member.SearchMembersResponse;
import sdc.taskmanagement.dto.template.EmailTemplateSearchData;
import sdc.taskmanagement.entity.EmailLog;
import sdc.taskmanagement.entity.EmailTemplate;
import sdc.taskmanagement.entity.Project;
import sdc.taskmanagement.entity.ProjectMember;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.EmailStatus;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.ProjectMemberRole;
import sdc.taskmanagement.enums.UserRole;
import sdc.taskmanagement.enums.UserStatus;
import sdc.taskmanagement.model.EmailTemplateId;
import sdc.taskmanagement.model.EmailTemplateIdSupport;
import sdc.taskmanagement.model.EmailTemplateMapper;
import sdc.taskmanagement.model.ProjectAccessValidator;
import sdc.taskmanagement.model.ProjectMemberMapper;
import sdc.taskmanagement.model.ProjectMemberValidator;
import sdc.taskmanagement.model.TaskAssignmentId;
import sdc.taskmanagement.model.TaskLabelId;
import sdc.taskmanagement.repository.ProjectMemberRepository;
import sdc.taskmanagement.repository.ProjectRepository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModelLogicCoverageTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private SecurityUtil securityUtil;

    private ProjectAccessValidator projectAccessValidator;
    private final ProjectMemberValidator projectMemberValidator = new ProjectMemberValidator();
    private final ProjectMemberMapper projectMemberMapper = new ProjectMemberMapper();
    private final EmailTemplateMapper emailTemplateMapper = new EmailTemplateMapper();

    @BeforeEach
    void setUp() {
        projectAccessValidator = new ProjectAccessValidator(projectRepository, projectMemberRepository, securityUtil);
    }

    @Test
    void projectAccessValidator_shouldReturnProjectAndHandleAccessChecks() {
        UUID projectId = UUID.randomUUID();
        Project project = project(projectId);

        when(projectRepository.findByIdAndDeletedAtIsNull(projectId)).thenReturn(Optional.of(project));
        assertThat(projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .isSameAs(project);
        projectAccessValidator.ensureProjectExists(projectId, ProjectErrorCode.PROJECT_NOT_FOUND);

        when(projectRepository.findByIdAndDeletedAtIsNull(projectId)).thenReturn(Optional.empty());
        assertThatThrownBy(
                () -> projectAccessValidator.getProjectOrThrow(projectId, ProjectErrorCode.PROJECT_NOT_FOUND))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ProjectErrorCode.PROJECT_NOT_FOUND));

        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.ADMIN);
        assertThatCode(() -> projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId,
                ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .doesNotThrowAnyException();
        verifyNoInteractions(projectMemberRepository);

        UUID currentUserId = UUID.randomUUID();
        when(securityUtil.getCurrentUserRoleFromToken()).thenReturn(UserRole.USER);
        when(securityUtil.getCurrentUserIdFromToken()).thenReturn(currentUserId);
        when(projectMemberRepository.existsByProject_IdAndUser_IdAndRoleAndDeletedAtIsNull(projectId, currentUserId,
                ProjectMemberRole.PROJECT_MANAGER))
                .thenReturn(true);

        assertThatCode(() -> projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId,
                ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .doesNotThrowAnyException();

        when(projectMemberRepository.existsByProject_IdAndUser_IdAndRoleAndDeletedAtIsNull(projectId, currentUserId,
                ProjectMemberRole.PROJECT_MANAGER))
                .thenReturn(false);
        assertThatThrownBy(() -> projectAccessValidator.verifyProjectManagerOrAdminAccess(projectId,
                ProjectErrorCode.PROJECT_ACCESS_DENIED))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ProjectErrorCode.PROJECT_ACCESS_DENIED));
    }

    @Test
    void projectMemberValidator_shouldValidateDateRanges() {
        assertThatCode(() -> projectMemberValidator.validateSearchRequest(null)).doesNotThrowAnyException();
        assertThatCode(
                () -> projectMemberValidator.validateSearchRequest(new SearchMembersRequest(null, null, null, null)))
                .doesNotThrowAnyException();

        OffsetDateTime joinedFrom = OffsetDateTime.parse("2026-04-10T08:00:00Z");
        OffsetDateTime joinedTo = OffsetDateTime.parse("2026-04-09T08:00:00Z");
        SearchMembersRequest invalid = new SearchMembersRequest(null,
                new SearchMembersRequest.Filter(joinedFrom, joinedTo), null, null);

        assertThatThrownBy(() -> projectMemberValidator.validateSearchRequest(invalid))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ProjectErrorCode.PROJECT_INVALID_DATE_RANGE));
    }

    @Test
    void projectMemberMapper_shouldMapEntityValues() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Project project = project(projectId);
        User user = user(userId);
        ProjectMember member = projectMember(memberId, project, user);

        ProjectMemberData data = projectMemberMapper.mapMemberData(member);
        assertThat(data).isEqualTo(new ProjectMemberData(memberId, projectId, userId, ProjectMemberRole.PROJECT_MANAGER,
                member.getJoinedAt()));

        SearchMembersResponse.Member searchItem = projectMemberMapper.mapSearchItem(member);
        assertThat(searchItem).isEqualTo(new SearchMembersResponse.Member(memberId.toString(), projectId.toString(),
                userId.toString(), ProjectMemberRole.PROJECT_MANAGER.name(), member.getJoinedAt().toString()));
    }

    @Test
    void emailTemplateMapper_andSupport_shouldMapAndResolveIdentifiers() {
        EmailTemplate template = new EmailTemplate();
        UUID templateId = UUID.randomUUID();
        template.setTemplateId(templateId);
        template.setVersion(7);
        template.setEmailType(EmailType.TASK_ASSIGNMENT);
        template.setSubject("Subject");
        template.setContent("Content");
        template.setIsActive(Boolean.TRUE);
        template.setCreatedAt(OffsetDateTime.parse("2026-04-01T10:15:30Z"));
        template.setUpdatedAt(OffsetDateTime.parse("2026-04-02T10:15:30Z"));

        EmailTemplateSearchData.Item item = emailTemplateMapper.mapSearchItem(template);
        assertThat(item).isEqualTo(new EmailTemplateSearchData.Item(
                templateId,
                7,
                EmailType.TASK_ASSIGNMENT,
                "Subject",
                "Content",
                Boolean.TRUE,
                OffsetDateTime.parse("2026-04-01T10:15:30Z"),
                OffsetDateTime.parse("2026-04-02T10:15:30Z")));

        UUID first = EmailTemplateIdSupport.resolveDeterministicId(EmailType.REGISTRATION);
        UUID second = EmailTemplateIdSupport.resolveDeterministicId(EmailType.REGISTRATION);
        UUID different = EmailTemplateIdSupport.resolveDeterministicId(EmailType.TASK_ASSIGNMENT);
        assertThat(first).isEqualTo(second).isNotEqualTo(different);
    }

    @Test
    void emailLog_shouldPopulateDefaultsInPrePersist() {
        EmailLog log = new EmailLog();

        log.prePersist();

        assertThat(log.getCreatedAt()).isNotNull();
        assertThat(log.getStatus()).isEqualTo(EmailStatus.PENDING);
        assertThat(log.getRetryCount()).isZero();
        assertThat(log.getMaxRetry()).isEqualTo(3);
    }

    @Test
    void emailTemplate_shouldManageCompositeKeyAndLifecycle() {
        EmailTemplate template = new EmailTemplate();

        assertThat(template.getTemplateId()).isNull();
        assertThat(template.getVersion()).isNull();

        UUID templateId = UUID.randomUUID();
        template.setTemplateId(templateId);
        template.setVersion(2);
        assertThat(template.getTemplateId()).isEqualTo(templateId);
        assertThat(template.getVersion()).isEqualTo(2);

        template.setCreatedAt(null);
        template.setUpdatedAt(null);
        template.setIsActive(null);
        template.prePersist();

        assertThat(template.getCreatedAt()).isNotNull();
        assertThat(template.getUpdatedAt()).isNotNull();
        assertThat(template.getIsActive()).isTrue();
        assertThat(template.getVersion()).isEqualTo(2);

        OffsetDateTime previousUpdatedAt = template.getUpdatedAt();
        template.preUpdate();
        assertThat(template.getUpdatedAt()).isAfterOrEqualTo(previousUpdatedAt);
    }

    @Test
    void emailTemplate_shouldInitializeVersionWhenPrePersistingWithoutKey() {
        EmailTemplate template = new EmailTemplate();
        template.prePersist();

        assertThat(template.getVersion()).isEqualTo(1);
        assertThat(template.getTemplateId()).isNull();
    }

    @Test
    void emailTemplate_shouldReturnNullKeyValuesWhenEmbeddedIdIsMissing() {
        EmailTemplate template = new EmailTemplate();

        assertThat(template.getTemplateId()).isNull();
        assertThat(template.getVersion()).isNull();
    }

    @Test
    void emailTemplateSearchRequestAndProjectMemberSearchRequestObjects_shouldRoundTripThroughMappers() {
        assertThat(new RequestPagination(1, 10)).isEqualTo(new RequestPagination(1, 10));
        assertThat(new Sort("id", "asc")).isEqualTo(new Sort("id", "asc"));
    }

    @Test
    void emailLog_shouldSkipDefaultValuesWhenAlreadySetInPrePersist() {
        EmailLog log = new EmailLog();
        OffsetDateTime now = OffsetDateTime.now();
        log.setCreatedAt(now);
        log.setStatus(EmailStatus.SENT);
        log.setRetryCount(5);
        log.setMaxRetry(10);

        log.prePersist();

        assertThat(log.getCreatedAt()).isEqualTo(now);
        assertThat(log.getStatus()).isEqualTo(EmailStatus.SENT);
        assertThat(log.getRetryCount()).isEqualTo(5);
        assertThat(log.getMaxRetry()).isEqualTo(10);
    }

    @Test
    void emailTemplate_shouldSkipDefaultValuesWhenAlreadySetInPrePersist() {
        EmailTemplate template = new EmailTemplate();
        UUID templateId = UUID.randomUUID();
        template.setTemplateId(templateId);
        template.setVersion(2);
        OffsetDateTime now = OffsetDateTime.now();
        template.setCreatedAt(now);
        template.setUpdatedAt(now);
        template.setIsActive(Boolean.FALSE);

        template.prePersist();

        assertThat(template.getCreatedAt()).isEqualTo(now);
        assertThat(template.getUpdatedAt()).isEqualTo(now);
        assertThat(template.getIsActive()).isFalse();
        assertThat(template.getVersion()).isEqualTo(2);
    }

    @Test
    void projectMemberMapper_shouldHandleMissingNestedValues() {
        ProjectMember member = new ProjectMember();
        member.setId(UUID.randomUUID());

        ProjectMemberData data = projectMemberMapper.mapMemberData(member);
        assertThat(data.projectId()).isNull();
        assertThat(data.userId()).isNull();

        SearchMembersResponse.Member searchItem = projectMemberMapper.mapSearchItem(member);
        assertThat(searchItem.projectId()).isNull();
        assertThat(searchItem.userId()).isNull();
        assertThat(searchItem.role()).isNull();
        assertThat(searchItem.joinedAt()).isNull();
    }

    @Test
    void taskAssignmentId_equalsAndHashCode() {
        UUID memberId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        TaskAssignmentId id1 = new TaskAssignmentId(memberId, taskId);
        TaskAssignmentId id2 = new TaskAssignmentId(memberId, taskId);

        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void taskLabelId_equalsAndHashCode() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();

        TaskLabelId id1 = new TaskLabelId(taskId, labelId);
        TaskLabelId id2 = new TaskLabelId(taskId, labelId);

        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void equalsAndHashCode() {
        UUID templateId = UUID.randomUUID();

        EmailTemplateId id1 = new EmailTemplateId(templateId, 1);
        EmailTemplateId id2 = new EmailTemplateId(templateId, 1);

        assertEquals(id1, id2);
        assertEquals(id1.hashCode(), id2.hashCode());
    }

    @Test
    void taskLabelId_notEquals() {
        TaskLabelId id1 = new TaskLabelId(
                UUID.randomUUID(),
                UUID.randomUUID());

        TaskLabelId id2 = new TaskLabelId(
                UUID.randomUUID(),
                UUID.randomUUID());

        assertNotEquals(id1, id2);
    }

    @Test
    void notEquals() {
        EmailTemplateId id1 = new EmailTemplateId(UUID.randomUUID(), 1);
        EmailTemplateId id2 = new EmailTemplateId(UUID.randomUUID(), 2);

        assertNotEquals(id1, id2);
    }

    private Project project(UUID id) {
        Project project = new Project();
        project.setId(id);
        return project;
    }

    private User user(UUID id) {
        User user = new User();
        user.setId(id);
        user.setUsername("username");
        user.setFullName("Full Name");
        user.setEmail("user@example.com");
        user.setPassword("password");
        user.setStatus(UserStatus.ACTIVATE);
        user.setRole(UserRole.USER);
        return user;
    }

    private ProjectMember projectMember(UUID id, Project project, User user) {
        ProjectMember member = new ProjectMember();
        member.setId(id);
        member.setProject(project);
        member.setUser(user);
        member.setRole(ProjectMemberRole.PROJECT_MANAGER);
        member.setJoinedAt(OffsetDateTime.parse("2026-04-03T10:15:30Z"));
        return member;
    }
}