package sdc.taskmanagement.common.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BaseErrorCodeTest {

    @Test
    void interface_shouldDefineAllMethods() {
        BaseErrorCode errorCode = new BaseErrorCode() {
            @Override
            public String getCode() {
                return "TEST_400_ERROR";
            }

            @Override
            public int getStatus() {
                return 400;
            }

            @Override
            public String getMessage() {
                return "Test error message";
            }
        };

        assertThat(errorCode.getCode()).isEqualTo("TEST_400_ERROR");
        assertThat(errorCode.getStatus()).isEqualTo(400);
        assertThat(errorCode.getMessage()).isEqualTo("Test error message");
    }

    @Test
    void interface_shouldImplementSerializable() {
        assertThat(java.io.Serializable.class).isAssignableFrom(BaseErrorCode.class);
    }
}
