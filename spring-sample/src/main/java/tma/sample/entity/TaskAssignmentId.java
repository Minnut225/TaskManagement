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
 * Composite key for task assignment.
 * @version 1.0
 * @author Thanh
 */
@Getter
@Setter
@EqualsAndHashCode
@Embeddable
public class TaskAssignmentId implements Serializable {
    @Serial
    private static final long serialVersionUID = 1513571442887930990L;
    @NotNull
    @Column(name = "project_member_id", nullable = false)
    private UUID projectMemberId;

    @NotNull
    @Column(name = "task_id", nullable = false)
    private UUID taskId;


}