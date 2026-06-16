package sdc.taskmanagement.common.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FieldErrorTest {

    @Test
    void constructor_shouldSetAllFields() {
        FieldError error = new FieldError("email", "INVALID", "must be a valid email");

        assertThat(error.getField()).isEqualTo("email");
        assertThat(error.getCode()).isEqualTo("INVALID");
        assertThat(error.getMessage()).isEqualTo("must be a valid email");
    }

    @Test
    void constructor_withNullValues() {
        FieldError error = new FieldError(null, null, null);

        assertThat(error.getField()).isNull();
        assertThat(error.getCode()).isNull();
        assertThat(error.getMessage()).isNull();
    }

    @Test
    void differentFields_shouldNotBeEqual() {
        FieldError e1 = new FieldError("field1", "CODE", "msg");
        FieldError e2 = new FieldError("field2", "CODE", "msg");

        // FieldError uses default Object.equals (reference equality by @Getter only, no @EqualsAndHashCode)
        assertThat(e1).isNotEqualTo(e2);
    }
}
