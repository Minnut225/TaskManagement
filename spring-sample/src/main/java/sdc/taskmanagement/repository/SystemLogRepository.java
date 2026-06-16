package sdc.taskmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import sdc.taskmanagement.entity.SystemLog;

import java.util.UUID;

/**
 * Repository for system log persistence and searching operations.
 * @version 1.0
 * @author Thanh
 */
@Repository
public interface SystemLogRepository extends JpaRepository<SystemLog, UUID>, JpaSpecificationExecutor<SystemLog> {
}

