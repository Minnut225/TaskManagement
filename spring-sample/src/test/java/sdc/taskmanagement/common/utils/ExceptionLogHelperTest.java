package sdc.taskmanagement.common.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ExceptionLogHelperTest {

    private static final String LOG_FORMAT = "{} | rootCause={} | projectTrace=\n - {}";

    @Mock
    private Logger logger;

    @Test
    void errorRootCause_shouldUseUnknownErrorAndUnavailableTraceWhenThrowableIsNull() {
        when(logger.isErrorEnabled()).thenReturn(true);

        ExceptionLogHelper.errorRootCause(logger, null, "Failed to persist");

        verify(logger).error(
                LOG_FORMAT,
                "Failed to persist",
                "Unknown error",
                "project-trace-unavailable"
        );
    }

    @Test
    void warnRootCause_shouldReturnImmediatelyWhenWarnLoggingIsDisabled() {
        when(logger.isWarnEnabled()).thenReturn(false);

        ExceptionLogHelper.warnRootCause(logger, new RuntimeException("outer"), "Processing failed");

        verify(logger).isWarnEnabled();
        verify(logger, never()).warn(
                LOG_FORMAT,
                "Processing failed",
                "outer",
                "project-trace-unavailable"
        );
    }

    @Test
    void errorRootCause_shouldReturnImmediatelyWhenErrorLoggingIsDisabled() {
        when(logger.isErrorEnabled()).thenReturn(false);

        ExceptionLogHelper.errorRootCause(logger, new RuntimeException("outer"), "Processing failed");

        verify(logger).isErrorEnabled();
        verify(logger, never()).error(
                LOG_FORMAT,
                "Processing failed",
                "outer",
                "project-trace-unavailable"
        );
    }

    @Test
    void warnRootCause_shouldUseDeepRootCauseAndProjectTrace() {
        when(logger.isWarnEnabled()).thenReturn(true);

        StackTraceElement projectFrame = new StackTraceElement(
                "tma.taskmanagement.service.SampleService",
                "handle",
                "SampleService.java",
                42
        );
        Throwable rootCause = new IllegalStateException("  Root cause message  ");
        rootCause.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("java.lang.String", "valueOf", "String.java", 1),
                projectFrame
        });
        Throwable throwable = new RuntimeException("outer", rootCause);
        throwable.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("java.lang.Thread", "run", "Thread.java", 1)
        });
        String expectedTrace = projectFrame.toString();

        ExceptionLogHelper.warnRootCause(logger, throwable, "Processing failed");

        verify(logger).warn(
                LOG_FORMAT,
                "Processing failed",
                "Root cause message",
                expectedTrace
        );
    }

    @Test
    void errorRootCause_shouldFallbackToOuterTraceWhenRootCauseHasNoProjectFrames() {
        when(logger.isErrorEnabled()).thenReturn(true);

        StackTraceElement outerFrame = new StackTraceElement(
                "tma.taskmanagement.common.utils.ExceptionLogHelperTest",
                "runScenario",
                "ExceptionLogHelperTest.java",
                88
        );
        Throwable rootCause = new IllegalStateException("root");
        rootCause.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("java.lang.String", "valueOf", "String.java", 1)
        });
        Throwable throwable = new RuntimeException("outer", rootCause);
        throwable.setStackTrace(new StackTraceElement[]{outerFrame});
        String expectedTrace = outerFrame.toString();

        ExceptionLogHelper.errorRootCause(logger, throwable, "Processing failed");

        verify(logger).error(
                LOG_FORMAT,
                "Processing failed",
                "root",
                expectedTrace
        );
    }

    @Test
    void warnRootCause_shouldReturnUnavailableTraceWhenNoProjectFramesExist() {
        when(logger.isWarnEnabled()).thenReturn(true);

        Throwable rootCause = new IllegalStateException("root");
        rootCause.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("java.lang.String", "valueOf", "String.java", 1)
        });
        Throwable throwable = new RuntimeException("outer", rootCause);
        throwable.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("java.lang.Thread", "run", "Thread.java", 1)
        });

        ExceptionLogHelper.warnRootCause(logger, throwable, "Processing failed");

        verify(logger).warn(
                LOG_FORMAT,
                "Processing failed",
                "root",
                "project-trace-unavailable"
        );
    }

    @Test
    void errorRootCause_shouldReturnUnavailableTraceWhenThrowableIsItsOwnCause() {
        when(logger.isErrorEnabled()).thenReturn(true);

        Throwable throwable = new SelfCauseThrowable("self");
        throwable.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("java.lang.Thread", "run", "Thread.java", 1)
        });

        ExceptionLogHelper.errorRootCause(logger, throwable, "Processing failed");

        verify(logger).error(
                LOG_FORMAT,
                "Processing failed",
                "self",
                "project-trace-unavailable"
        );
    }

    @Test
    void buildRootCauseMessage_shouldReturnClassNameWhenRootCauseMessageIsBlank() {
        Throwable throwable = new RuntimeException("outer", new IllegalStateException("   "));

        assertThat(ExceptionLogHelper.buildRootCauseMessage(throwable)).isEqualTo("IllegalStateException");
    }

    @Test
    void buildRootCauseMessage_shouldTrimAndTruncateLongMessage() {
        String longMessage = "x".repeat(450);
        Throwable throwable = new RuntimeException("outer", new IllegalStateException("  " + longMessage + "  "));

        assertThat(ExceptionLogHelper.buildRootCauseMessage(throwable)).isEqualTo("x".repeat(400));
    }

    @Test
    void buildRootCauseMessage_shouldHandleSelfCauseWithoutLooping() {
        Throwable throwable = new SelfCauseThrowable("self");

        assertThat(ExceptionLogHelper.buildRootCauseMessage(throwable)).isEqualTo("self");
    }

    private static final class SelfCauseThrowable extends RuntimeException {

        private SelfCauseThrowable(String message) {
            super(message);
        }

        @Override
        public synchronized Throwable getCause() {
            return this;
        }
    }
}