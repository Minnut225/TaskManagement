package tma.sample.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;
import tma.sample.common.enums.EmailStatus;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Email log entity.
 * @version 1.0
 * @author Thanh
 */
@Getter
@Setter
@Entity
@Table(name = "email_logs")
public class EmailLog implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "project_id")
    private Project project;

    @Size(max = 255)
    @NotNull
    @Column(name = "recipient_email", nullable = false)
    private String recipientEmail;

    @Size(max = 255)
    @Column(name = "subject")
    private String subject;

    @Size(max = 100)
    @Column(name = "sendgrid_template_id", length = 100)
    private String sendgridTemplateId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "dynamic_template_data")
    private Map<String, Object> dynamicTemplateData;

    @Size(max = 20)
    @NotNull
    @Enumerated(EnumType.STRING)
    @ColumnDefault("'PENDING'")
    @Column(name = "status", nullable = false, length = 20)
    private EmailStatus status;

    @Size(max = 255)
    @Column(name = "sendgrid_message_id")
    private String sendgridMessageId;

    @Column(name = "error_message", length = Integer.MAX_VALUE)
    private String errorMessage;

    @ColumnDefault("CURRENT_TIMESTAMP")
    @Column(name = "created_at")
    private OffsetDateTime createdAt;

    @Column(name = "sent_at")
    private OffsetDateTime sentAt;


}