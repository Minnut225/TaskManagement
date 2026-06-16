package sdc.taskmanagement.common.aop;

import org.junit.jupiter.api.Test;

import java.lang.annotation.Annotation;

import static org.assertj.core.api.Assertions.assertThat;

class EmailDispatchTraceTest {

    @Test
    void annotation_shouldBePresentOnMethod() throws NoSuchMethodException {
        Annotation annotation = AnnotatedClass.class
                .getMethod("annotatedMethod")
                .getAnnotation(EmailDispatchTrace.class);

        assertThat(annotation).isNotNull();
    }

    @Test
    void annotation_retentionPolicy_shouldBeRuntime() throws NoSuchMethodException {
        EmailDispatchTrace trace = AnnotatedClass.class
                .getMethod("annotatedMethod")
                .getAnnotation(EmailDispatchTrace.class);

        assertThat(trace).isNotNull();
    }

    private static class AnnotatedClass {
        @EmailDispatchTrace
        public void annotatedMethod() {
            // Intentionally empty: this method only carries the annotation for reflection-based assertions.
        }
    }
}
