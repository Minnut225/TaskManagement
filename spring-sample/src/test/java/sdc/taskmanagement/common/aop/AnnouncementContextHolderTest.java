package sdc.taskmanagement.common.aop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import sdc.taskmanagement.dto.announcement.AnnouncementContext;
import sdc.taskmanagement.enums.ActionType;
import sdc.taskmanagement.enums.EntityType;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AnnouncementContextHolderTest {

    private AnnouncementContextHolder holder;

    @BeforeEach
    void setUp() {
        holder = new AnnouncementContextHolder();
    }

    @Test
    void set_shouldStoreContext() {
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.TASK_CREATED)
                .entityType(EntityType.TASK)
                .entityId(UUID.randomUUID())
                .build();

        holder.set(context);

        AnnouncementContext consumed = holder.consume();
        assertThat(consumed).isEqualTo(context);
    }

    @Test
    void set_withNull_shouldRemoveContext() {
        holder.set(AnnouncementContext.builder().build());
        holder.set(null);

        AnnouncementContext consumed = holder.consume();
        assertThat(consumed).isNull();
    }

    @Test
    void consume_shouldReturnAndClearContext() {
        AnnouncementContext context = AnnouncementContext.builder()
                .actionType(ActionType.TASK_UPDATED)
                .build();
        holder.set(context);

        AnnouncementContext firstConsume = holder.consume();
        AnnouncementContext secondConsume = holder.consume();

        assertThat(firstConsume).isEqualTo(context);
        assertThat(secondConsume).isNull();
    }

    @Test
    void consume_whenEmpty_shouldReturnNull() {
        AnnouncementContext consumed = holder.consume();
        assertThat(consumed).isNull();
    }

    @Test
    void clear_shouldRemoveContext() {
        holder.set(AnnouncementContext.builder().build());
        holder.clear();

        AnnouncementContext consumed = holder.consume();
        assertThat(consumed).isNull();
    }

    @Test
    void set_shouldReplacePreviousContext() {
        AnnouncementContext first = AnnouncementContext.builder()
                .actionType(ActionType.TASK_CREATED)
                .build();
        AnnouncementContext second = AnnouncementContext.builder()
                .actionType(ActionType.TASK_UPDATED)
                .build();

        holder.set(first);
        holder.set(second);

        AnnouncementContext consumed = holder.consume();
        assertThat(consumed).isEqualTo(second);
    }
}
