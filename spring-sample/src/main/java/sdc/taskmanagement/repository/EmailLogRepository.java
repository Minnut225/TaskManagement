package sdc.taskmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import sdc.taskmanagement.entity.EmailLog;
import sdc.taskmanagement.enums.EmailStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Repository for email log persistence and searching operations.
 * @version 1.0
 * @author Thanh
 */
@Repository
public interface EmailLogRepository extends JpaRepository<EmailLog, UUID>, JpaSpecificationExecutor<EmailLog> {

	/**
	 * <PRE>
	 * 1.Function name:
	 *    findByStatusAndNextRetryAtLessThanEqual
	 *
	 * 2.The outline:
	 *         Fetch retry-eligible email logs in a bounded page.
	 *
	 * 3.Function explanation:
	 *         Return logs whose status matches the supplied state and whose retry time is due.
	 *
	 * 4.Remark:
	 *         Sorting and page size are driven by the caller.
	 *
	 * </PRE>
	 * @param status email status to match
	 * @param nextRetryAt upper bound for retry time
	 * @param pageable batch size and ordering
	 * @return retry-eligible email logs
	 */
	Page<EmailLog> findByStatusAndNextRetryAtLessThanEqual(
			EmailStatus status,
			OffsetDateTime nextRetryAt,
			Pageable pageable
	);
}

