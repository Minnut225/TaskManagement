package sdc.taskmanagement.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.utils.ExceptionLogHelper;
import sdc.taskmanagement.dto.systemlog.SystemLogWriteRequest;
import sdc.taskmanagement.entity.SystemLog;
import sdc.taskmanagement.enums.CommonErrorCode;
import sdc.taskmanagement.repository.SystemLogRepository;

import org.springframework.stereotype.Component;

/**
 * Shared writer for persisting system logs with optional strict JSON serialization behavior.
 * @version 1.0
 * @author Thanh
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SystemLogWriter {

    private static final int MAX_SAVE_ATTEMPTS = 3;
    private static final long RETRY_DELAY_MILLIS = 25L;

    private final SystemLogRepository systemLogRepository;
    private final ObjectMapper objectMapper;

    /**
     * <PRE>
     * 1.Function name:
     *    save
     *
     * 2.The outline:
     *         Persist one system log record.
     *
     * 3.Function explanation:
     *         Step 1: Build entity payload from request.
     *         Step 2: Serialize snapshots based on request strategy.
     *         Step 3: Persist entity and map unexpected failures.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param request system log write request
     * @exception BusinessException when persistence fails
     */
    public void save(SystemLogWriteRequest request) {
        SystemLog systemLog = new SystemLog();
        systemLog.setActor(request.actor());
        systemLog.setActionType(request.actionType());
        systemLog.setEntityType(request.entityType());
        systemLog.setEntityId(request.entityId());
        systemLog.setOldData(serializeSnapshot(request.oldData(), request.nullWhenSnapshotEmpty(), request.strictSerialization()));
        systemLog.setNewData(serializeSnapshot(request.newData(), request.nullWhenSnapshotEmpty(), request.strictSerialization()));
        systemLog.setDescription(request.description());
        systemLog.setCreatedAt(OffsetDateTime.now());

        persistWithRetry(systemLog, request);
    }

    private void persistWithRetry(SystemLog systemLog, SystemLogWriteRequest request) {
        RuntimeException lastException = new RuntimeException("Unknown persistence failure");
        for (int attempt = 1; attempt <= MAX_SAVE_ATTEMPTS; attempt++) {
            try {
                systemLogRepository.save(systemLog);
                return;
            } catch (BusinessException ex) {
                throw ex;
            } catch (RuntimeException ex) {
                lastException = ex;
                if (attempt < MAX_SAVE_ATTEMPTS) {
                    ExceptionLogHelper.warnRootCause(
                            log,
                            ex,
                            "Attempt " + attempt + " failed to persist system log for entityType="
                                    + request.entityType()
                                    + ", entityId=" + request.entityId()
                                    + ", actionType=" + request.actionType()
                    );
                    sleepBeforeRetry();
                }
            }
        }

        ExceptionLogHelper.errorRootCause(
                log,
                lastException,
                "Failed to persist system log after " + MAX_SAVE_ATTEMPTS + " attempts for entityType="
                        + request.entityType()
                        + ", entityId=" + request.entityId()
                        + ", actionType=" + request.actionType()
        );
        throw new BusinessException(CommonErrorCode.INTERNAL_ERROR, lastException);
    }

    private void sleepBeforeRetry() {
        try {
            TimeUnit.MILLISECONDS.sleep(RETRY_DELAY_MILLIS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR, ex);
        }
    }

    /**
     * <PRE>
     * 1.Function name:
     *    serializeSnapshot
     *
     * 2.The outline:
     *         Convert snapshot map into JSON string.
     *
     * 3.Function explanation:
     *         Step 1: Apply null/empty strategy.
     *         Step 2: Serialize using ObjectMapper.
     *         Step 3: Handle serialization failure by strictness mode.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param data snapshot map
     * @param nullWhenEmpty whether empty map becomes null
     * @param strictSerialization whether serialization failure raises business error
     * @return serialized JSON or null by strategy
     * @exception BusinessException when strict mode is enabled and JSON serialization fails
     */
    private String serializeSnapshot(Map<String, Object> data, boolean nullWhenEmpty, boolean strictSerialization) {
        if (data == null || (nullWhenEmpty && data.isEmpty())) {
            return null;
        }

        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException ex) {
            if (!strictSerialization) {
                ExceptionLogHelper.warnRootCause(log, ex, "Failed to serialize system log snapshot");
                return null;
            }

            ExceptionLogHelper.errorRootCause(log, ex, "Failed to serialize system log snapshot");
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR, ex);
        }
    }
}

