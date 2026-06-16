package sdc.taskmanagement.common.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessExceptionTest {

    private static final BaseErrorCode TEST_ERROR = new BaseErrorCode() {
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
            return "Test error";
        }
    };

    @Test
    void constructor_withErrorCode_shouldSetMessageFromErrorCode() {
        BusinessException ex = new BusinessException(TEST_ERROR);

        assertThat(ex.getMessage()).isEqualTo("Test error");
        assertThat(ex.getErrorCode()).isSameAs(TEST_ERROR);
        assertThat(ex.getCause()).isNull();
    }

    @Test
    void constructor_withErrorCodeAndCause_shouldSetMessageAndCause() {
        RuntimeException cause = new RuntimeException("Root cause");
        BusinessException ex = new BusinessException(TEST_ERROR, cause);

        assertThat(ex.getMessage()).isEqualTo("Test error");
        assertThat(ex.getErrorCode()).isSameAs(TEST_ERROR);
        assertThat(ex.getCause()).isSameAs(cause);
    }

    @Test
    void getErrorCode_shouldReturnProvidedErrorCode() {
        BusinessException ex = new BusinessException(TEST_ERROR);

        assertThat(ex.getErrorCode()).isEqualTo(TEST_ERROR);
    }

    @Test
    void exception_shouldBeInstanceOfRuntimeException() {
        BusinessException ex = new BusinessException(TEST_ERROR);

        assertThat(ex).isInstanceOf(RuntimeException.class);
    }
}
