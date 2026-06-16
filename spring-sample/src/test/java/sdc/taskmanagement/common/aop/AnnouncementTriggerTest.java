package sdc.taskmanagement.common.aop;

import org.junit.jupiter.api.Test;

import sdc.taskmanagement.enums.ActionType;

import java.lang.annotation.Annotation;

import static org.assertj.core.api.Assertions.assertThat;

class AnnouncementTriggerTest {

    @Test
    void annotation_shouldBePresentOnMethod() throws NoSuchMethodException {
        Annotation annotation = AnnotatedClass.class
                .getMethod("annotatedMethod")
                .getAnnotation(AnnouncementTrigger.class);

        assertThat(annotation).isNotNull();
    }

    @Test
    void annotation_shouldHaveCorrectActionType() throws NoSuchMethodException {
        AnnouncementTrigger trigger = AnnotatedClass.class
                .getMethod("annotatedMethod")
                .getAnnotation(AnnouncementTrigger.class);

        assertThat(trigger.value()).isEqualTo(ActionType.TASK_CREATED);
    }

    @Test
    void annotation_retentionPolicy_shouldBeRuntime() throws NoSuchMethodException {
        AnnouncementTrigger trigger = AnnotatedClass.class
                .getMethod("annotatedMethod")
                .getAnnotation(AnnouncementTrigger.class);

        assertThat(trigger).isNotNull();
    }

    private static class AnnotatedClass {
        @AnnouncementTrigger(ActionType.TASK_CREATED)
        public void annotatedMethod() {
            // Intentionally empty: this method only carries the annotation for reflection-based assertions.
        }
    }
}
