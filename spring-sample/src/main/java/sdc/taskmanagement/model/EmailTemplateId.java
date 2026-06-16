package sdc.taskmanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

/**
 * Composite key for email template rows.
 * @version 1.0
 * @author Thanh
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Embeddable
public class EmailTemplateId implements Serializable {

    @Serial
    private static final long serialVersionUID = -5954595618427645891L;

    @Column(name = "id", nullable = false)
    private UUID templateId;

    @Column(name = "version", nullable = false)
    private Integer version;
}

