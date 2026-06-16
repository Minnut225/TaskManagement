package sdc.taskmanagement.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import sdc.taskmanagement.model.TaskLabelId;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.io.Serializable;

/**
 * Task label mapping entity.
 * @version 1.0
 * @author Thanh
 */
@Getter
@Setter
@Entity
@Table(name = "task_labels")
public class TaskLabel implements Serializable {
    @EmbeddedId
    private TaskLabelId id;

    @MapsId("taskId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @MapsId("labelId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "label_id", nullable = false)
    private Label label;


}