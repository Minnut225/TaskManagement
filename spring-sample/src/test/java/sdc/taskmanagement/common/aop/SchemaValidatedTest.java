package sdc.taskmanagement.common.aop;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaValidatedTest {

    @Test
    void annotation_shouldBePresentOnParameter() throws NoSuchMethodException {
        java.lang.reflect.Parameter param = AnnotatedClass.class
                .getMethod("annotatedMethod", Object.class)
                .getParameters()[0];
        SchemaValidated sv = param.getAnnotation(SchemaValidated.class);

        assertThat(sv).isNotNull();
    }

    @Test
    void schemaPath_shouldReturnConfiguredValue() throws NoSuchMethodException {
        java.lang.reflect.Parameter param = AnnotatedClass.class
                .getMethod("annotatedMethod", Object.class)
                .getParameters()[0];
        SchemaValidated sv = param.getAnnotation(SchemaValidated.class);

        assertThat(sv.schemaPath()).isEqualTo("schemas/test.json");
    }

    @Test
    void objectName_shouldReturnConfiguredValue() throws NoSuchMethodException {
        java.lang.reflect.Parameter param = AnnotatedClass.class
                .getMethod("annotatedMethodWithObjectName", Object.class)
                .getParameters()[0];
        SchemaValidated sv = param.getAnnotation(SchemaValidated.class);

        assertThat(sv.objectName()).isEqualTo("testRequest");
    }

    @Test
    void objectName_defaultShouldBeEmpty() throws NoSuchMethodException {
        java.lang.reflect.Parameter param = AnnotatedClass.class
                .getMethod("annotatedMethod", Object.class)
                .getParameters()[0];
        SchemaValidated sv = param.getAnnotation(SchemaValidated.class);

        assertThat(sv.objectName()).isEmpty();
    }

    @Test
    void treatNullAsEmptyObject_defaultShouldBeTrue() throws NoSuchMethodException {
        java.lang.reflect.Parameter param = AnnotatedClass.class
                .getMethod("annotatedMethod", Object.class)
                .getParameters()[0];
        SchemaValidated sv = param.getAnnotation(SchemaValidated.class);

        assertThat(sv.treatNullAsEmptyObject()).isTrue();
    }

    @Test
    void treatNullAsEmptyObject_shouldBeFalseWhenConfigured() throws NoSuchMethodException {
        java.lang.reflect.Parameter param = AnnotatedClass.class
                .getMethod("annotatedMethodTreatNullFalse", Object.class)
                .getParameters()[0];
        SchemaValidated sv = param.getAnnotation(SchemaValidated.class);

        assertThat(sv.treatNullAsEmptyObject()).isFalse();
    }

    private static class AnnotatedClass {
        public void annotatedMethod(
                @SchemaValidated(schemaPath = "schemas/test.json") Object payload) {
            // Intentionally empty: this method only carries the annotated parameter for reflection-based assertions.
        }

        public void annotatedMethodWithObjectName(
                @SchemaValidated(schemaPath = "schemas/test.json", objectName = "testRequest") Object payload) {
            // Intentionally empty: this method only carries the annotated parameter for reflection-based assertions.
        }

        public void annotatedMethodTreatNullFalse(
                @SchemaValidated(schemaPath = "schemas/test.json", treatNullAsEmptyObject = false) Object payload) {
            // Intentionally empty: this method only carries the annotated parameter for reflection-based assertions.
        }
    }
}
