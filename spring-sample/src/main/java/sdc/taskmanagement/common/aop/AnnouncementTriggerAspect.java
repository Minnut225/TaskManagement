package sdc.taskmanagement.common.aop;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.utils.ExceptionLogHelper;
import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.service.AnnouncementAsyncService;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * Aspect for publishing asynchronous announcements after successful business updates.
 * @version 1.0
 * @author Thanh
 */
@Aspect
@Component
@RequiredArgsConstructor
@Slf4j
public class AnnouncementTriggerAspect {

    private final AnnouncementContextHolder announcementContextHolder;
    private final AnnouncementAsyncService announcementAsyncService;

    /**
     * <PRE>
     * 1.Function name:
     *    announceAfterSuccess
     *
     * 2.The outline:
     *         Intercept annotated service methods and dispatch announcement asynchronously.
     *
     * 3.Function explanation:
     *         - Execute original business method.
    *         - Read prepared announcement context from the thread-local holder.
    *         - Dispatch the context to the async service and clear the holder.
     *
     * 4.Remark:
     *         Announcement errors are logged and must not break business flow.
     *
     * </PRE>
     * @param joinPoint intercepted method context
     * @param trigger trigger metadata
     * @return original method return value
     * @exception Throwable when original method throws
     */
    @Around("@annotation(trigger)")
    public Object announceAfterSuccess(ProceedingJoinPoint joinPoint, AnnouncementTrigger trigger) throws Throwable {
        try {
            Object result = joinPoint.proceed();
            AnnouncementContext context = announcementContextHolder.consume();

            if (context == null) {
                log.warn("Skipping async announcement because no context was prepared for actionType={}", trigger.value());
                return result;
            }

            if (context.actionType() != null && context.actionType() != trigger.value()) {
                log.warn("Announcement context actionType={} does not match trigger actionType={}", context.actionType(), trigger.value());
            }

            try {
                announcementAsyncService.publish(context);
            } catch (RuntimeException ex) {
                ExceptionLogHelper.warnRootCause(
                        log,
                        ex,
                        "Failed to trigger async announcement for actionType=" + context.actionType()
                                + ", entityType=" + context.entityType()
                                + ", entityId=" + context.entityId()
                );
            }

            return result;
        } finally {
            announcementContextHolder.clear();
        }
    }
}

