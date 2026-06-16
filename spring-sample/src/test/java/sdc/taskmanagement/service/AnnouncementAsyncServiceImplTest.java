package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.dto.systemlog.SystemLogWriteRequest;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.enums.ProjectStatus;
import sdc.taskmanagement.service.impl.AnnouncementAsyncServiceImpl;
import sdc.taskmanagement.service.impl.SystemLogWriter;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AnnouncementAsyncServiceImplTest {

    @Mock
    private SystemLogWriter systemLogWriter;

    @InjectMocks
    private AnnouncementAsyncServiceImpl announcementAsyncService;

    @Test
    void publish_shouldSaveSystemAnnouncementForProjectStatusChange() {
        UUID projectId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.PROJECT_STATUS_CHANGED)
                .entityType(EntityType.PROJECT)
                .entityId(projectId)
                .actorId(actorId)
                .actorName("Thanh Nguyen")
                .projectName("TM Core")
                .oldStatus(ProjectStatus.NEW)
                .newStatus(ProjectStatus.IN_PROGRESS)
                .oldData(Map.of("status", "NEW"))
                .newData(Map.of("status", "IN_PROGRESS"))
                .description("Thanh Nguyen changed project status from 'NEW' to 'IN_PROGRESS' in project 'TM Core'.")
                .build();

        announcementAsyncService.publish(context);

        ArgumentCaptor<SystemLogWriteRequest> captor = ArgumentCaptor.forClass(SystemLogWriteRequest.class);
        verify(systemLogWriter).save(captor.capture());
        SystemLogWriteRequest saved = captor.getValue();

        assertThat(saved.actor()).isNotNull();
        assertThat(saved.actor().getId()).isEqualTo(actorId);
        assertThat(saved.actionType()).isEqualTo("PROJECT_STATUS_CHANGED");
        assertThat(saved.entityType()).isEqualTo("PROJECT");
        assertThat(saved.entityId()).isEqualTo(projectId);
        assertThat(saved.oldData()).containsEntry("status", "NEW");
        assertThat(saved.newData()).containsEntry("status", "IN_PROGRESS");
        assertThat(saved.description()).isEqualTo(context.description());
    }

    @Test
    void publish_shouldSaveSystemAnnouncementForTaskLabelAssignment() {
        UUID taskId = UUID.randomUUID();
        UUID labelId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();

        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.TASK_LABEL_ASSIGNED)
                .entityType(EntityType.TASK)
                .entityId(taskId)
                .actorId(actorId)
                .actorName("Thanh Nguyen")
                .projectName("TM Core")
                .taskTitle("Implement API")
                .labelName("Backend")
                .newData(Map.of("labelId", labelId.toString(), "labelName", "Backend"))
                .description("Thanh Nguyen assigned label 'Backend' on task 'Implement API' in project 'TM Core'.")
                .build();

        announcementAsyncService.publish(context);

        ArgumentCaptor<SystemLogWriteRequest> captor = ArgumentCaptor.forClass(SystemLogWriteRequest.class);
        verify(systemLogWriter).save(captor.capture());
        SystemLogWriteRequest saved = captor.getValue();

        assertThat(saved.actor()).isNotNull();
        assertThat(saved.actor().getId()).isEqualTo(actorId);
        assertThat(saved.actionType()).isEqualTo("TASK_LABEL_ASSIGNED");
        assertThat(saved.entityType()).isEqualTo("TASK");
        assertThat(saved.entityId()).isEqualTo(taskId);
        assertThat(saved.oldData()).isNull();
        assertThat(saved.newData()).containsEntry("labelId", labelId.toString());
        assertThat(saved.description()).isEqualTo(context.description());
    }

    @Test
    void publish_shouldSkipWhenContextIsNull() {
        announcementAsyncService.publish(null);

        verify(systemLogWriter, never()).save(any(SystemLogWriteRequest.class));
    }

    @Test
    void publish_shouldSkipWhenActionTypeIsNull() {
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(null)
                .entityType(EntityType.PROJECT)
                .entityId(UUID.randomUUID())
                .build();

        announcementAsyncService.publish(context);

        verify(systemLogWriter, never()).save(any(SystemLogWriteRequest.class));
    }

    @Test
    void publish_shouldSkipWhenEntityTypeIsNull() {
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.PROJECT_STATUS_CHANGED)
                .entityType(null)
                .entityId(UUID.randomUUID())
                .build();

        announcementAsyncService.publish(context);

        verify(systemLogWriter, never()).save(any(SystemLogWriteRequest.class));
    }

    @Test
    void publish_shouldSkipWhenEntityIdIsNull() {
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.PROJECT_STATUS_CHANGED)
                .entityType(EntityType.PROJECT)
                .entityId(null)
                .build();

        announcementAsyncService.publish(context);

        verify(systemLogWriter, never()).save(any(SystemLogWriteRequest.class));
    }

    @Test
    void publish_shouldSwallowExceptionWhenSystemLogWriteFails() {
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.PROJECT_STATUS_CHANGED)
                .entityType(EntityType.PROJECT)
                .entityId(UUID.randomUUID())
                .actorId(UUID.randomUUID())
                .description("Update project")
                .build();
        doThrow(new RuntimeException("db down")).when(systemLogWriter).save(any(SystemLogWriteRequest.class));

        assertThatCode(() -> announcementAsyncService.publish(context)).doesNotThrowAnyException();

        verify(systemLogWriter).save(any(SystemLogWriteRequest.class));
    }

    @Test
    void publish_shouldPersistNullActorWhenActorIdIsNull() {
        UUID projectId = UUID.randomUUID();
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.PROJECT_STATUS_CHANGED)
                .entityType(EntityType.PROJECT)
                .entityId(projectId)
                .actorId(null)
                .description("Project status changed")
                .build();

        announcementAsyncService.publish(context);

        ArgumentCaptor<SystemLogWriteRequest> captor = ArgumentCaptor.forClass(SystemLogWriteRequest.class);
        verify(systemLogWriter).save(captor.capture());
        SystemLogWriteRequest saved = captor.getValue();
        assertThat(saved.actor()).isNull();
        assertThat(saved.entityId()).isEqualTo(projectId);
    }
}

