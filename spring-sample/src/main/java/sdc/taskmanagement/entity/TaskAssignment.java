package sdc.taskmanagement.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import sdc.taskmanagement.model.TaskAssignmentId;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.io.Serializable;

/**
 * Task assignment entity.
 * @version 1.0
 * @author Thanh
 */
@Getter
@Setter
@Entity
@Table(name = "task_assignments")
public class TaskAssignment implements Serializable {
    @EmbeddedId
    private TaskAssignmentId id;

    @MapsId("projectMemberId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "project_member_id", nullable = false)
    private ProjectMember projectMember;

    @MapsId("taskId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;


}