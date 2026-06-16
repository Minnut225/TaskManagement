package sdc.taskmanagement.dto.systemlog;

import java.util.Map;
import java.util.UUID;

import sdc.taskmanagement.entity.User;

/**
 * Request model for persisting system logs through shared AOP logging support.
 * @version 1.0
 * @author Thanh
 */
public record SystemLogWriteRequest(
        User actor,
        String actionType,
        String entityType,
        UUID entityId,
        Map<String, Object> oldData,
        Map<String, Object> newData,
        String description,
        boolean nullWhenSnapshotEmpty,
        boolean strictSerialization
) {
}

