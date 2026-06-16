package sdc.taskmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import sdc.taskmanagement.entity.EmailTemplate;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.model.EmailTemplateId;

import java.util.Optional;

/**
 * Repository for email template persistence and active-template resolution.
 * @version 1.0
 * @author Thanh
 */
@Repository
public interface EmailTemplateRepository extends JpaRepository<EmailTemplate, EmailTemplateId>, JpaSpecificationExecutor<EmailTemplate> {

    /**
     * <PRE>
     * 1.Function name:
     *    findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc
     *
     * 2.The outline:
     *         Resolve newest active template by email type.
     *
     * 3.Function explanation:
     *         - Filter templates by email type and active flag.
     *         - Sort by version descending.
     *         - Return first matching record.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param emailType email template type
     * @return newest active template if present
     */
    Optional<EmailTemplate> findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(EmailType emailType);
}
