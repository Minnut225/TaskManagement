package sdc.taskmanagement.common.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.service.AnnouncementAsyncService;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnnouncementTriggerAspectTest {

    @Mock
    private AnnouncementContextHolder announcementContextHolder;

    @Mock
    private AnnouncementAsyncService announcementAsyncService;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @InjectMocks
    private AnnouncementTriggerAspect aspect;

    private AnnouncementTrigger trigger;

    @BeforeEach
    void setUp() throws NoSuchMethodException {
        trigger = DummyClass.class
                .getMethod("dummyMethod")
                .getAnnotation(AnnouncementTrigger.class);
    }

    @Test
    void announceAfterSuccess_shouldDispatchContext() throws Throwable {
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.TASK_CREATED)
                .entityType(EntityType.TASK)
                .entityId(UUID.randomUUID())
                .build();

        when(joinPoint.proceed()).thenReturn("result");
        when(announcementContextHolder.consume()).thenReturn(context);

        Object result = aspect.announceAfterSuccess(joinPoint, trigger);

        assertThat(result).isEqualTo("result");
        verify(announcementAsyncService).publish(context);
        verify(announcementContextHolder).clear();
    }

    @Test
    void announceAfterSuccess_whenContextNull_shouldSkipDispatch() throws Throwable {
        when(joinPoint.proceed()).thenReturn("result");
        when(announcementContextHolder.consume()).thenReturn(null);

        Object result = aspect.announceAfterSuccess(joinPoint, trigger);

        assertThat(result).isEqualTo("result");
        verifyNoInteractions(announcementAsyncService);
        verify(announcementContextHolder).clear();
    }

    @Test
    void announceAfterSuccess_whenContextActionTypeMismatch_shouldStillDispatch() throws Throwable {
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.TASK_UPDATED)
                .build();

        when(joinPoint.proceed()).thenReturn("result");
        when(announcementContextHolder.consume()).thenReturn(context);

        Object result = aspect.announceAfterSuccess(joinPoint, trigger);

        assertThat(result).isEqualTo("result");
        verify(announcementAsyncService).publish(context);
        verify(announcementContextHolder).clear();
    }

    @Test
    void announceAfterSuccess_whenAsyncServiceThrows_shouldNotPropagate() throws Throwable {
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.TASK_CREATED)
                .build();

        when(joinPoint.proceed()).thenReturn("result");
        when(announcementContextHolder.consume()).thenReturn(context);
        doThrow(new RuntimeException("Async failure"))
                .when(announcementAsyncService).publish(context);

        Object result = aspect.announceAfterSuccess(joinPoint, trigger);

        assertThat(result).isEqualTo("result");
        verify(announcementContextHolder).clear();
    }

    @Test
    void announceAfterSuccess_whenProceedThrows_shouldClearContext() throws Throwable {
        when(joinPoint.proceed()).thenThrow(new RuntimeException("Business error"));

        assertThrows(RuntimeException.class,
                () -> aspect.announceAfterSuccess(joinPoint, trigger));

        verify(announcementContextHolder).clear();
        verifyNoInteractions(announcementAsyncService);
    }

    private static class DummyClass {
        @AnnouncementTrigger(ActionType.TASK_CREATED)
        public void dummyMethod() {
            // Intentionally empty: this method only carries the annotation for reflection-based test setup.
        }
    }
}
