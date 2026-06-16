package sdc.taskmanagement.common.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailDispatchTraceAspectTest {

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private Signature signature;

    @InjectMocks
    private EmailDispatchTraceAspect aspect;

    @BeforeEach
    void setUp() {
        lenient().when(joinPoint.getSignature()).thenReturn(signature);
        lenient().when(signature.toShortString()).thenReturn("EmailService.send()");
    }

    @Test
    void traceEmailDispatch_shouldLogAndReturnResult() throws Throwable {
        Object expected = "email-sent";
        when(joinPoint.proceed()).thenReturn(expected);

        Object result = aspect.traceEmailDispatch(joinPoint);

        assertThat(result).isEqualTo(expected);
        verify(joinPoint).proceed();
    }

    @Test
    void traceEmailDispatch_whenException_shouldRethrow() throws Throwable {
        RuntimeException exception = new RuntimeException("SMTP failure");
        when(joinPoint.proceed()).thenThrow(exception);

        RuntimeException thrown = assertThrows(RuntimeException.class,
                () -> aspect.traceEmailDispatch(joinPoint));

        assertThat(thrown).isSameAs(exception);
    }
}
