package sdc.taskmanagement.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.model.EmailTemplateId;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Email template entity for DB-managed subject/content configuration.
 * @version 1.0
 * @author Thanh
 */
@Getter
@Setter
@Entity
@Table(name = "email_templates")
public class EmailTemplate implements Serializable {

    @EmbeddedId
    private EmailTemplateId id;

    @Enumerated(EnumType.STRING)
    @Column(name = "email_type", nullable = false, length = 100)
    private EmailType emailType;

    @Column(name = "subject", nullable = false)
    private String subject;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /**
     * <PRE>
     * 1.Function name:
     *    getTemplateId
     *
     * 2.The outline:
     *         Get logical template id from composite key.
     *
     * 3.Function explanation:
     *         Return null when key is missing, otherwise return key id component.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @return template id component
     */
    public UUID getTemplateId() {
        return id == null ? null : id.getTemplateId();
    }

    /**
     * <PRE>
     * 1.Function name:
     *    getVersion
     *
     * 2.The outline:
     *         Get template version from composite key.
     *
     * 3.Function explanation:
     *         Return null when key is missing, otherwise return key version component.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @return version component
     */
    public Integer getVersion() {
        return id == null ? null : id.getVersion();
    }

    /**
     * <PRE>
     * 1.Function name:
     *    setTemplateId
     *
     * 2.The outline:
     *         Update template id in composite key.
     *
     * 3.Function explanation:
     *         Initialize key object when missing and set id component.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param templateId template id component
     */
    public void setTemplateId(UUID templateId) {
        ensureId();
        id.setTemplateId(templateId);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    setVersion
     *
     * 2.The outline:
     *         Update template version in composite key.
     *
     * 3.Function explanation:
     *         Initialize key object when missing and set version component.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param version version component
     */
    public void setVersion(Integer version) {
        ensureId();
        id.setVersion(version);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    prePersist
     *
     * 2.The outline:
     *         Initialize default values before first insert.
     *
     * 3.Function explanation:
     *         - Assign current timestamp for createdAt and updatedAt when missing.
     *         - Assign default active state and version when values are null.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     */
    @PrePersist
    public void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
        if (isActive == null) {
            isActive = Boolean.TRUE;
        }
        if (getVersion() == null) {
            setVersion(1);
        }
    }

    /**
     * <PRE>
     * 1.Function name:
     *    preUpdate
     *
     * 2.The outline:
     *         Refresh update timestamp before entity update.
     *
     * 3.Function explanation:
     *         - Set updatedAt to current timestamp for optimistic template tracking.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     */
    @PreUpdate
    public void preUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    /**
     * <PRE>
     * 1.Function name:
     *    ensureId
     *
     * 2.The outline:
     *         Ensure composite key object exists.
     *
     * 3.Function explanation:
     *         Create a new EmailTemplateId when id is null.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     */
    private void ensureId() {
        if (id == null) {
            id = new EmailTemplateId();
        }
    }
}
