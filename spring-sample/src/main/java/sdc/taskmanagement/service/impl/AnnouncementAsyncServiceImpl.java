package sdc.taskmanagement.service.impl;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.utils.ExceptionLogHelper;
import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.dto.systemlog.SystemLogWriteRequest;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.service.AnnouncementAsyncService;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Asynchronous implementation for announcement context processing.
 * @version 1.0
 * @author Thanh
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AnnouncementAsyncServiceImpl implements AnnouncementAsyncService {

    private final SystemLogWriter systemLogWriter;

    /**
     * <PRE>
     * 1.Function name:
     *    publish
     *
     * 2.The outline:
     *         Persist a prepared announcement as a system log.
     *
     * 3.Function explanation:
     *         - Validate the prepared context is usable.
     *         - Translate it into a system log write request.
     *         - Keep repository access inside the log writer only.
     *
     * 4.Remark:
     *         Failures are logged and swallowed to avoid affecting request flow.
     *
     * </PRE>
     * @param context announcement context prepared by the service layer
     */
    @Override
    @Async("announcementTaskExecutor")
    public void publish(AnnouncementContext context) {
        if (context == null) {
            log.warn("Skipping announcement processing because context is null");
            return;
        }

        if (context.actionType() == null || context.entityType() == null || context.entityId() == null) {
            log.warn("Skipping announcement processing because context is incomplete: {}", context);
            return;
        }

        try {
            systemLogWriter.save(new SystemLogWriteRequest(
                    createActorReference(context.actorId()),
                    context.actionType().name(),
                    context.entityType().name(),
                    context.entityId(),
                    context.oldData(),
                    context.newData(),
                    context.description(),
                    false,
                    false
            ));
        } catch (RuntimeException ex) {
            ExceptionLogHelper.warnRootCause(
                    log,
                    ex,
                    "Async announcement processing failed for actionType=" + context.actionType()
                            + ", entityType=" + context.entityType()
                            + ", entityId=" + context.entityId()
            );
        }
    }

    private User createActorReference(UUID actorId) {
        if (actorId == null) {
            return null;
        }

        User actor = new User();
        actor.setId(actorId);
        return actor;
    }
}

