package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

import sdc.taskmanagement.common.aop.AnnouncementContextHolder;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.security.JwtService;
import sdc.taskmanagement.common.security.SecurityUtil;
import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.dto.task.*;
import sdc.taskmanagement.entity.*;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.enums.ProjectErrorCode;
import sdc.taskmanagement.enums.TaskErrorCode;
import sdc.taskmanagement.enums.TaskPriority;
import sdc.taskmanagement.enums.TaskStatus;
import sdc.taskmanagement.enums.UserErrorCode;
import sdc.taskmanagement.repository.*;
import sdc.taskmanagement.service.impl.TaskServiceImpl;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.hibernate.validator.internal.util.Contracts.assertNotNull;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private AnnouncementContextHolder announcementContextHolder;

    @InjectMocks
    private TaskServiceImpl taskService;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private TaskAssignmentRepository taskAssignmentRepository;

    @Mock
    private LabelRepository labelRepository;

    @Mock
    private TaskLabelRepository taskLabelRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private JwtService jwtService;

    @Mock
    private SecurityUtil securityUtil;

    @Test
    void search_success_withSort() {
        // given
        UUID projectId = UUID.randomUUID();

        TaskSearchRequest request = new TaskSearchRequest();

        // pagination
        TaskSearchRequest.Pagination pagination = new TaskSearchRequest.Pagination();
        pagination.setPage(1);
        pagination.setPageSize(5);
        request.setPagination(pagination);

        // sort
        TaskSearchRequest.Sort sort = new TaskSearchRequest.Sort();
        sort.setSortBy("title");
        sort.setSortOrder("asc");
        request.setSort(sort);

        // filters
        TaskSearchRequest.Filters filters = new TaskSearchRequest.Filters();
        filters.setTitle("task");
        request.setFilters(filters);

        // mock data
        Task task = new Task();
        task.setId(UUID.randomUUID());
        task.setTitle("Test task");

        Page<Task> page = new PageImpl<>(
                List.of(task),
                PageRequest.of(0, 5),
                1
        );

        when(taskRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(page);

        // when
        TaskSearchResponse response = taskService.search(projectId, request);

        // then
        assertNotNull(response);
        assertEquals(1, response.getItems().size());
        assertEquals(1, response.getPagination().getTotal());
        assertEquals(1, response.getPagination().getPage());
        assertFalse(response.getPagination().isHasNext());

        verify(taskRepository).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void search_success_defaultSort() {
        // given
        UUID projectId = UUID.randomUUID();

        TaskSearchRequest request = new TaskSearchRequest();

        TaskSearchRequest.Pagination pagination = new TaskSearchRequest.Pagination();
        pagination.setPage(1);
        pagination.setPageSize(10);
        request.setPagination(pagination);

        request.setSort(null); // ðŸ‘‰ test default sort

        request.setFilters(new TaskSearchRequest.Filters());

        Page<Task> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);

        when(taskRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(page);

        // when
        TaskSearchResponse response = taskService.search(projectId, request);

        // then
        assertNotNull(response);
        assertTrue(response.getItems().isEmpty());
        assertEquals(0, response.getPagination().getTotal());
        assertEquals(0, response.getPagination().getTotalPages());
    }

    @Test
    void search_emptyResult() {
        // given
        UUID projectId = UUID.randomUUID();

        TaskSearchRequest request = new TaskSearchRequest();
        request.setPagination(new TaskSearchRequest.Pagination());
        request.setFilters(new TaskSearchRequest.Filters());

        Page<Task> emptyPage = new PageImpl<>(Collections.emptyList());

        when(taskRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(emptyPage);

        // when
        TaskSearchResponse response = taskService.search(projectId, request);

        // then
        assertNotNull(response);
        assertTrue(response.getItems().isEmpty());
        assertEquals(0, response.getPagination().getTotal());
    }

    @Test
    void search_verifyPageableAndSort() {
        // given
        UUID projectId = UUID.randomUUID();

        TaskSearchRequest request = new TaskSearchRequest();

        TaskSearchRequest.Pagination pagination = new TaskSearchRequest.Pagination();
        pagination.setPage(2);
        pagination.setPageSize(5);
        request.setPagination(pagination);

        TaskSearchRequest.Sort sort = new TaskSearchRequest.Sort();
        sort.setSortBy("title");
        sort.setSortOrder("desc");
        request.setSort(sort);

        request.setFilters(new TaskSearchRequest.Filters());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

        when(taskRepository.findAll(any(Specification.class), pageableCaptor.capture()))
                .thenReturn(Page.empty());

        // when
        taskService.search(projectId, request);

        // then
        Pageable pageable = pageableCaptor.getValue();

        assertEquals(1, pageable.getPageNumber()); // page - 1
        assertEquals(5, pageable.getPageSize());

        Sort.Order order = pageable.getSort().getOrderFor("title");
        assertNotNull(order);
        assertEquals(Sort.Direction.DESC, order.getDirection());
    }

        @Test
        void search_success_sortRequestWithoutSortBy_usesDefaultSort() {
                UUID projectId = UUID.randomUUID();

                TaskSearchRequest request = new TaskSearchRequest();

                TaskSearchRequest.Pagination pagination = new TaskSearchRequest.Pagination();
                pagination.setPage(1);
                pagination.setPageSize(10);
                request.setPagination(pagination);

                TaskSearchRequest.Sort sort = new TaskSearchRequest.Sort();
                sort.setSortOrder("asc");
                request.setSort(sort);

                request.setFilters(new TaskSearchRequest.Filters());

                ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

                when(taskRepository.findAll(any(Specification.class), pageableCaptor.capture()))
                                .thenReturn(Page.empty());

                taskService.search(projectId, request);

                Pageable pageable = pageableCaptor.getValue();

                assertEquals(0, pageable.getPageNumber());
                assertEquals(10, pageable.getPageSize());
                assertThat(pageable.getSort().getOrderFor("createdAt")).isNotNull();
        }

        @Test
        void search_success_sortOrderMissing_usesDescendingSort() {
                UUID projectId = UUID.randomUUID();

                TaskSearchRequest request = new TaskSearchRequest();

                TaskSearchRequest.Pagination pagination = new TaskSearchRequest.Pagination();
                pagination.setPage(1);
                pagination.setPageSize(10);
                request.setPagination(pagination);

                TaskSearchRequest.Sort sort = new TaskSearchRequest.Sort();
                sort.setSortBy("title");
                request.setSort(sort);

                request.setFilters(new TaskSearchRequest.Filters());

                ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

                when(taskRepository.findAll(any(Specification.class), pageableCaptor.capture()))
                                .thenReturn(Page.empty());

                taskService.search(projectId, request);

                Sort.Order order = pageableCaptor.getValue().getSort().getOrderFor("title");
                assertNotNull(order);
                assertEquals(Sort.Direction.DESC, order.getDirection());
        }

        @Test
        void search_success_sortFieldsMissing_usesDefaultSort() {
                UUID projectId = UUID.randomUUID();

                TaskSearchRequest request = new TaskSearchRequest();

                TaskSearchRequest.Pagination pagination = new TaskSearchRequest.Pagination();
                pagination.setPage(1);
                pagination.setPageSize(10);
                request.setPagination(pagination);

                TaskSearchRequest.Sort sort = new TaskSearchRequest.Sort();
                sort.setSortBy(null);
                request.setSort(sort);

                request.setFilters(new TaskSearchRequest.Filters());

                ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);

                when(taskRepository.findAll(any(Specification.class), pageableCaptor.capture()))
                                .thenReturn(Page.empty());

                taskService.search(projectId, request);

                Pageable pageable = pageableCaptor.getValue();

                assertEquals(0, pageable.getPageNumber());
                assertEquals(10, pageable.getPageSize());
                assertThat(pageable.getSort().getOrderFor("createdAt")).isNotNull();
        }

    @Test
    void getDetail_success_withSubtasks() {
        // given
        UUID taskId = UUID.randomUUID();

        Task task = new Task();
        task.setId(taskId);
        task.setTitle("Task 1");
        task.setDescription("Desc");
        task.setPriority(TaskPriority.HIGH);
        task.setStatus(TaskStatus.TODO);

        Task subTask = new Task();
        subTask.setId(UUID.randomUUID());
        subTask.setTitle("Sub 1");

        task.setSubtasks(List.of(subTask));

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        // when
        TaskDetailResponse response = taskService.getDetail(taskId);

        // then
        assertNotNull(response);
        assertEquals(taskId, response.getId());
        assertEquals("Task 1", response.getTitle());
        assertEquals("HIGH", response.getPriority());
        assertEquals("TODO", response.getStatus());

        assertNotNull(response.getSubtasks());
        assertEquals(1, response.getSubtasks().size());
        assertEquals("Sub 1", response.getSubtasks().get(0).getTitle());
    }

    @Test
    void getDetail_success_withoutSubtasks() {
        // given
        UUID taskId = UUID.randomUUID();

        Task task = new Task();
        task.setId(taskId);
        task.setTitle("Task 1");
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.IN_PROGRESS);

        task.setSubtasks(null); // ðŸ‘ˆ case null

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        // when
        TaskDetailResponse response = taskService.getDetail(taskId);

        // then
        assertNotNull(response);
        assertNotNull(response.getSubtasks());
        assertTrue(response.getSubtasks().isEmpty());
    }

    @Test
    void getDetail_notFound() {
        // given
        UUID taskId = UUID.randomUUID();

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.empty());

        // when + then
        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> taskService.getDetail(taskId)
        );

        assertEquals(TaskErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void create_success_withoutParent() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Project project = new Project();
        project.setId(projectId);
                project.setName("Project Alpha");

        User user = new User();
        user.setId(userId);
                user.setFullName("Alice Johnson");

        TaskRequest request = new TaskRequest();
        request.setTitle("Task 1");
        request.setDescription("Desc");
                request.setPriority(TaskPriority.MEDIUM);
                request.setStatus(TaskStatus.TODO);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> {
                    Task t = invocation.getArgument(0);
                    t.setId(UUID.randomUUID());
                    return t;
                });

        TaskResponse response = taskService.create(projectId, request);
        AnnouncementContext context = captureAnnouncementContext();

        assertNotNull(response);
        assertEquals("Task 1", response.getTitle());
        assertNotNull(response.getId());
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_CREATED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.entityId()).isEqualTo(response.getId());
        assertThat(context.actorId()).isEqualTo(userId);
        assertThat(context.actorName()).isEqualTo("Alice Johnson");
        assertThat(context.projectName()).isEqualTo("Project Alpha");
        assertThat(context.taskTitle()).isEqualTo("Task 1");
        assertThat(context.oldData()).isNull();
        assertThat(context.newData()).containsEntry("title", "Task 1");
        assertThat(context.newData()).containsEntry("description", "Desc");
        assertThat(context.newData()).containsEntry("priority", TaskPriority.MEDIUM.name());
        assertThat(context.newData()).containsEntry("status", TaskStatus.TODO.name());

        verify(taskRepository).save(any(Task.class));
    }

    @Test
    void create_success_withParent() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();

        Project project = new Project();
        project.setId(projectId);
        project.setName("Project Beta");

        User user = new User();
        user.setId(userId);
        user.setFullName("Bob Stone");

        Task parentTask = new Task();
        parentTask.setId(parentId);
        parentTask.setProject(project);

        TaskRequest request = new TaskRequest();
        request.setTitle("Child Task");
        request.setParentId(parentId);
        request.setDescription("Child Description");
        request.setPriority(TaskPriority.HIGH);
        request.setStatus(TaskStatus.IN_PROGRESS);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(taskRepository.findById(parentId))
                .thenReturn(Optional.of(parentTask));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(i -> {
                    Task t = i.getArgument(0);
                    t.setId(UUID.randomUUID());
                    return t;
                });

        TaskResponse response = taskService.create(projectId, request);
        AnnouncementContext context = captureAnnouncementContext();

        assertNotNull(response);
        verify(taskRepository).findById(parentId);
        verify(taskRepository).save(any(Task.class));
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_CREATED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.actorId()).isEqualTo(userId);
        assertThat(context.actorName()).isEqualTo("Bob Stone");
        assertThat(context.projectName()).isEqualTo("Project Beta");
        assertThat(context.taskTitle()).isEqualTo("Child Task");
        assertThat(context.newData()).containsEntry("title", "Child Task");
        assertThat(context.newData()).containsEntry("description", "Child Description");
        assertThat(context.newData()).containsEntry("priority", TaskPriority.HIGH.name());
        assertThat(context.newData()).containsEntry("status", TaskStatus.IN_PROGRESS.name());
    }

    @Test
    void create_fail_projectNotFound() {
        UUID projectId = UUID.randomUUID();
        TaskRequest request = new TaskRequest();

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.empty());

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> taskService.create(projectId, request)
        );

        assertEquals(ProjectErrorCode.PROJECT_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void create_fail_userNotFound() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
                TaskRequest request = new TaskRequest();

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(new Project()));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> taskService.create(projectId, request)
        );

        assertEquals(UserErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void create_fail_parentNotFound() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();

        TaskRequest request = new TaskRequest();
        request.setParentId(parentId);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(new Project()));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(new User()));

        when(taskRepository.findById(parentId))
                .thenReturn(Optional.empty());

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> taskService.create(projectId, request)
        );

        assertEquals(TaskErrorCode.PARENT_TASK_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void create_fail_parentDifferentProject() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();

        Project project = new Project();
        project.setId(projectId);

        Project anotherProject = new Project();
        anotherProject.setId(UUID.randomUUID());

        Task parentTask = new Task();
        parentTask.setId(parentId);
        parentTask.setProject(anotherProject);

        TaskRequest request = new TaskRequest();
        request.setParentId(parentId);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(new User()));

        when(taskRepository.findById(parentId))
                .thenReturn(Optional.of(parentTask));

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> taskService.create(projectId, request)
        );

        assertEquals(TaskErrorCode.TASK_PROJECT_MISMATCH, ex.getErrorCode());
    }

    @Test
    void create_fail_parentProjectMissing() {
        UUID projectId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();

        Project project = new Project();
        project.setId(projectId);

        Task parentTask = new Task();
        parentTask.setId(parentId);
        parentTask.setProject(null);

        TaskRequest request = new TaskRequest();
        request.setParentId(parentId);

        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(new User()));

        when(taskRepository.findById(parentId))
                .thenReturn(Optional.of(parentTask));

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> taskService.create(projectId, request)
        );

        assertEquals(TaskErrorCode.TASK_PROJECT_MISMATCH, ex.getErrorCode());
    }

    @Test
    void update_fail_taskNotFound() {
        UUID taskId = UUID.randomUUID();
        TaskRequest request = new TaskRequest();

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> taskService.update(taskId, request));
    }

    @Test
    void update_fail_userNotFound() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
                TaskRequest request = new TaskRequest();

        Task task = new Task();
        task.setId(taskId);

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> taskService.update(taskId, request));
    }

    @Test
    void update_success_sameStatus_skipsStatusTransition() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("Project Update");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setTitle("Old Title");
        task.setDescription("Old Description");
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        task.setActualEffortMinutes(15);

        TaskRequest request = new TaskRequest();
        request.setTitle("New Title");
        request.setStatus(TaskStatus.TODO);

        User currentUser = new User();
        currentUser.setId(userId);
        currentUser.setFullName("Updater User");

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        when(taskRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        TaskResponse response = taskService.update(taskId, request);
        AnnouncementContext context = captureAnnouncementContext();

        assertEquals("New Title", response.getTitle());
        assertEquals(TaskStatus.TODO, response.getStatus());
        verifyNoInteractions(notificationService);
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_UPDATED);
        assertThat(context.newData()).containsEntry("status", TaskStatus.TODO.name());
        assertThat(context.newData()).containsEntry("title", "New Title");
    }

    @Test
    void update_success_nullStatus_updatesOtherFields() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("Project Update Null Status");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setTitle("Old Title");
        task.setStatus(TaskStatus.TODO);

        TaskRequest request = new TaskRequest();
        request.setTitle("Updated Title");
        request.setDueDate(OffsetDateTime.now().plusDays(5));

        User currentUser = new User();
        currentUser.setId(userId);
        currentUser.setFullName("Updater User");

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        when(taskRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        TaskResponse response = taskService.update(taskId, request);

        assertEquals("Updated Title", response.getTitle());
        assertEquals(TaskStatus.TODO, response.getStatus());
        verifyNoInteractions(notificationService);
    }

    @Test
    void update_done_childTask_withoutStartDate_keepsActualEffort() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("Project Delta");

        Task parent = new Task();
        parent.setId(UUID.randomUUID());

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
        task.setTitle("Child Task");
        task.setParentTask(parent);
        task.setActualEffortMinutes(10);

        TaskRequest request = new TaskRequest();
        request.setStatus(TaskStatus.DONE);

        User currentUser = new User();
        currentUser.setId(userId);
        currentUser.setFullName("Test User");

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        when(projectMemberRepository.findMemberEmailsByProjectId(project.getId()))
                .thenReturn(List.of("member@example.com"));

        when(taskRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        TaskResponse response = taskService.update(taskId, request);
        AnnouncementContext context = captureAnnouncementContext();

        assertEquals(10, response.getActualEffortMinutes());
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_UPDATED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.actorName()).isEqualTo("Test User");
        assertThat(context.projectName()).isEqualTo("Project Delta");
        assertThat(context.taskTitle()).isEqualTo("Child Task");
        assertThat(context.newData()).containsEntry("status", TaskStatus.DONE.name());
        assertThat(context.newData()).containsEntry("actualEffortMinutes", 10);
    }

    @Test
    void update_done_childTask_withNullActualEffort_usesElapsedMinutesOnly() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("Project Delta Null Effort");

        Task parent = new Task();
        parent.setId(UUID.randomUUID());

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
        task.setTitle("Child Task");
        task.setParentTask(parent);
        task.setStartDate(OffsetDateTime.now().minusMinutes(30));
        task.setActualEffortMinutes(null);

        TaskRequest request = new TaskRequest();
        request.setStatus(TaskStatus.DONE);

        User currentUser = new User();
        currentUser.setId(userId);
        currentUser.setFullName("Test User");

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        when(projectMemberRepository.findMemberEmailsByProjectId(project.getId()))
                .thenReturn(List.of("member@example.com"));

        when(taskRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        TaskResponse response = taskService.update(taskId, request);

        assertNotNull(response.getActualEffortMinutes());
        assertTrue(response.getActualEffortMinutes() >= 0);
    }

    @Test
    void update_success_basicFields() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("Project Update");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setTitle("Old Title");
        task.setDescription("Old Description");
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        task.setActualEffortMinutes(15);

        TaskRequest request = new TaskRequest();
        request.setTitle("New Title");
        request.setDescription("New Description");
        request.setPriority(TaskPriority.URGENT);
        request.setStatus(TaskStatus.IN_PROGRESS);
        request.setStartDate(OffsetDateTime.now().minusDays(1));
        request.setDueDate(OffsetDateTime.now().plusDays(1));
        request.setEstimatedEffortMinutes(20);

        User currentUser = new User();
        currentUser.setId(userId);
        currentUser.setFullName("Updater User");

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        when(taskRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        TaskResponse response = taskService.update(taskId, request);
        AnnouncementContext context = captureAnnouncementContext();

        assertEquals("New Title", response.getTitle());
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_UPDATED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.entityId()).isEqualTo(taskId);
        assertThat(context.actorId()).isEqualTo(userId);
        assertThat(context.actorName()).isEqualTo("Updater User");
        assertThat(context.projectName()).isEqualTo("Project Update");
        assertThat(context.taskTitle()).isEqualTo("New Title");
        assertThat(context.oldData()).containsEntry("title", "Old Title");
        assertThat(context.oldData()).containsEntry("description", "Old Description");
        assertThat(context.oldData()).containsEntry("priority", TaskPriority.MEDIUM.name());
        assertThat(context.oldData()).containsEntry("status", TaskStatus.TODO.name());
        assertThat(context.newData()).containsEntry("title", "New Title");
        assertThat(context.newData()).containsEntry("description", "New Description");
        assertThat(context.newData()).containsEntry("priority", TaskPriority.URGENT.name());
        assertThat(context.newData()).containsEntry("status", TaskStatus.IN_PROGRESS.name());
    }

    @Test
    void update_done_parentTask_calculateFromSubtasks() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
                project.setName("Project Gamma");

        Task sub1 = new Task();
        sub1.setActualEffortMinutes(10);

        Task sub2 = new Task();
        sub2.setActualEffortMinutes(20);

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
        task.setTitle("Parent Task");
        task.setSubtasks(List.of(sub1, sub2)); // parent task
        task.setParentTask(null);

        TaskRequest request = new TaskRequest();
        request.setStatus(TaskStatus.DONE);

        User currentUser = new User();
        currentUser.setId(userId);
        currentUser.setFullName("Test User");

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        when(taskRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        TaskResponse response = taskService.update(taskId, request);
        AnnouncementContext context = captureAnnouncementContext();

        assertEquals(30, response.getActualEffortMinutes()); // 10 + 20
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_UPDATED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.actorName()).isEqualTo("Test User");
        assertThat(context.projectName()).isEqualTo("Project Gamma");
        assertThat(context.taskTitle()).isEqualTo("Parent Task");
        assertThat(context.oldData()).containsEntry("status", TaskStatus.TODO.name());
        assertThat(context.newData()).containsEntry("status", TaskStatus.DONE.name());
        assertThat(context.newData()).containsEntry("actualEffortMinutes", 30);
    }

    @Test
    void update_done_parentTask_withoutSubtasks_defaultsToZeroEffort() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("Project Gamma No Subtasks");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
        task.setTitle("Parent Task");
        task.setParentTask(null);
        task.setSubtasks(null);

        TaskRequest request = new TaskRequest();
        request.setStatus(TaskStatus.DONE);

        User currentUser = new User();
        currentUser.setId(userId);
        currentUser.setFullName("Test User");

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        when(projectMemberRepository.findMemberEmailsByProjectId(project.getId()))
                .thenReturn(List.of("member@example.com"));

        when(taskRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        TaskResponse response = taskService.update(taskId, request);

        assertEquals(0, response.getActualEffortMinutes());
    }

    @Test
    void update_done_childTask_calculateDuration() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Project project = new Project();
        project.setId(UUID.randomUUID());
                project.setName("Project Delta");

        Task parent = new Task();

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
                task.setTitle("Child Task");
        task.setParentTask(parent);
        task.setStartDate(OffsetDateTime.now().minusMinutes(30));
        task.setActualEffortMinutes(10);

        TaskRequest request = new TaskRequest();
        request.setStatus(TaskStatus.DONE);

                User currentUser = new User();
                currentUser.setId(userId);
                currentUser.setFullName("Test User");

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        when(taskRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        TaskResponse response = taskService.update(taskId, request);
        AnnouncementContext context = captureAnnouncementContext();

        assertTrue(response.getActualEffortMinutes() >= 10); // cÃ³ cá»™ng thÃªm time
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_UPDATED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.actorName()).isEqualTo("Test User");
        assertThat(context.projectName()).isEqualTo("Project Delta");
        assertThat(context.taskTitle()).isEqualTo("Child Task");
        assertThat(context.newData()).containsEntry("status", TaskStatus.DONE.name());
        assertThat(context.newData()).containsEntry("actualEffortMinutes", response.getActualEffortMinutes());
    }

    @Test
    void update_done_emailFail_shouldNotThrow() {
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
                project.setName("Project Email Failure");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setStatus(TaskStatus.TODO);
                task.setTitle("Email Failure Task");

        TaskRequest request = new TaskRequest();
        request.setStatus(TaskStatus.DONE);

                User currentUser = new User();
                currentUser.setId(userId);
                currentUser.setFullName("Test User");

        when(taskRepository.findById(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(userId);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        when(taskRepository.save(any()))
                .thenAnswer(i -> i.getArgument(0));

        doThrow(new RuntimeException("mail fail"))
                .when(notificationService)
                .sendEmail(any());

        assertDoesNotThrow(() -> taskService.update(taskId, request));

        AnnouncementContext context = captureAnnouncementContext();
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_UPDATED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.actorName()).isEqualTo("Test User");
        assertThat(context.projectName()).isEqualTo("Project Email Failure");
        assertThat(context.taskTitle()).isEqualTo("Email Failure Task");
    }

    @Test
    void delete_success() {
        UUID taskId = UUID.randomUUID();

        Project project = new Project();
        project.setId(UUID.randomUUID());
        project.setName("Project Delete");

        User currentUser = new User();
        currentUser.setId(UUID.randomUUID());
        currentUser.setFullName("Deleter User");

        Task task = new Task();
        task.setId(taskId);
        task.setProject(project);
        task.setTitle("Delete Task");
        task.setStatus(TaskStatus.TODO);
        task.setDeletedAt(null);

        when(taskRepository.findByIdAndDeletedAtIsNull(taskId))
                .thenReturn(Optional.of(task));

        when(securityUtil.getCurrentUserIdFromToken())
                .thenReturn(currentUser.getId());

        when(userRepository.findById(currentUser.getId()))
                .thenReturn(Optional.of(currentUser));

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // when
        assertDoesNotThrow(() -> taskService.delete(taskId));
        AnnouncementContext context = captureAnnouncementContext();

        // then
        assertNotNull(task.getDeletedAt());
        verify(taskRepository).save(task);
        assertThat(context.actionType()).isEqualTo(ActionType.TASK_DELETED);
        assertThat(context.entityType()).isEqualTo(EntityType.TASK);
        assertThat(context.actorName()).isEqualTo("Deleter User");
        assertThat(context.projectName()).isEqualTo("Project Delete");
        assertThat(context.taskTitle()).isEqualTo("Delete Task");
        assertThat(context.oldData()).containsEntry("title", "Delete Task");
        assertThat(context.newData()).containsKey("deletedAt");
    }

    @Test
    void delete_fail_notFound() {
        UUID taskId = UUID.randomUUID();

        when(taskRepository.findByIdAndDeletedAtIsNull(taskId))
                .thenReturn(Optional.empty());

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> taskService.delete(taskId)
        );

        assertEquals(TaskErrorCode.NOT_FOUND, ex.getErrorCode());

        verify(taskRepository, never()).save(any());
    }

    private AnnouncementContext captureAnnouncementContext() {
        ArgumentCaptor<AnnouncementContext> captor = ArgumentCaptor.forClass(AnnouncementContext.class);
        verify(announcementContextHolder).set(captor.capture());
        return captor.getValue();
    }
}