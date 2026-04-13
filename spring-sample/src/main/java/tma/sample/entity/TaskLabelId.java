package tma.sample.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotNull;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.UUID;

/**
 * Composite key for task label mapping.
 *
 * @author Thanh
 * @version 1.0
 */
@Getter
@Setter
@EqualsAndHashCode
@Embeddable
public class TaskLabelId implements Serializable {
    @Serial
    private static final long serialVersionUID = -2055826685445367105L;
    @NotNull
    @Column(name = "task_id", nullable = false)
    private UUID taskId;

    @NotNull
    @Column(name = "label_id", nullable = false)
    private UUID labelId;


}