package sdc.taskmanagement.common.utils;

import org.slf4j.Logger;
import org.springframework.util.StringUtils;

import java.util.Arrays;
import java.util.List;

/**
 * Shared helper for concise exception logging with root-cause extraction and project-only traces.
 * @version 1.0
 * @author Thanh
 */
public final class ExceptionLogHelper {

    private static final int ROOT_CAUSE_MAX_LENGTH = 400;
    private static final String PROJECT_PACKAGE_PREFIX = "tma.taskmanagement.";

    private ExceptionLogHelper() {
    }

    /**
     * <PRE>
     * 1.Function name:
     *    warnRootCause
     *
     * 2.The outline:
     *         Write warning log with compact root-cause message and project-only trace.
     *
     * 3.Function explanation:
     *         Step 1: Resolve root cause from throwable chain.
     *         Step 2: Build short root-cause text with truncation.
     *         Step 3: Format project-only stack trace frames for diagnosis.
     *         Step 4: Log warning without framework stack trace noise.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param log logger instance
     * @param throwable caught throwable
     * @param shortMessage concise operational message
     */
    public static void warnRootCause(Logger log, Throwable throwable, String shortMessage) {
          if (!log.isWarnEnabled()) {
              return;
          }

        String rootCauseMessage = buildRootCauseMessage(throwable);
        String projectTrace = buildProjectTrace(throwable);
        log.warn("{} | rootCause={} | projectTrace=\n - {}", shortMessage, rootCauseMessage, projectTrace);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    errorRootCause
     *
     * 2.The outline:
     *         Write error log with root-cause text and project-only trace.
     *
     * 3.Function explanation:
     *         Step 1: Resolve root cause from throwable chain.
     *         Step 2: Format project-only stack trace frames for diagnosis.
     *         Step 3: Log concise message without framework/library stack trace noise.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param log logger instance
     * @param throwable caught throwable
     * @param shortMessage concise operational message
     */
    public static void errorRootCause(Logger log, Throwable throwable, String shortMessage) {
          if (!log.isErrorEnabled()) {
              return;
          }

        String rootCauseMessage = buildRootCauseMessage(throwable);
        String projectTrace = buildProjectTrace(throwable);
        log.error("{} | rootCause={} | projectTrace=\n - {}", shortMessage, rootCauseMessage, projectTrace);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildRootCauseMessage
     *
     * 2.The outline:
     *         Build readable root-cause summary text.
     *
     * 3.Function explanation:
     *         Step 1: Resolve deepest throwable.
     *         Step 2: Derive message fallback from exception class.
     *         Step 3: Apply configured max length.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param throwable caught throwable
     * @return truncated root-cause summary
     */
    public static String buildRootCauseMessage(Throwable throwable) {
        Throwable rootCause = resolveRootCause(throwable);
        String rawMessage = rootCause.getMessage();
        String safeMessage = StringUtils.hasText(rawMessage)
                ? rawMessage.trim()
                : rootCause.getClass().getSimpleName();

        if (safeMessage.length() <= ROOT_CAUSE_MAX_LENGTH) {
            return safeMessage;
        }

        return safeMessage.substring(0, ROOT_CAUSE_MAX_LENGTH);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    buildProjectTrace
     *
     * 2.The outline:
     *         Build a compact stack trace that keeps only project package frames.
     *
     * 3.Function explanation:
     *         Step 1: Resolve the deepest throwable.
     *         Step 2: Collect frames that belong to the project package prefix.
     *         Step 3: Fall back to the outer throwable when the root cause has no project frames.
     *         Step 4: Return a readable trace string or a fallback marker.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param throwable caught throwable
     * @return compact trace containing project frames only
     */
    private static String buildProjectTrace(Throwable throwable) {
        if (throwable == null) {
            return "project-trace-unavailable";
        }

        Throwable rootCause = resolveRootCause(throwable);
        List<String> frames = extractProjectFrames(rootCause.getStackTrace());

        if (frames.isEmpty() && throwable != rootCause) {
            frames = extractProjectFrames(throwable.getStackTrace());
        }

        if (frames.isEmpty()) {
            return "project-trace-unavailable";
        }

        return String.join("\n - ", frames);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    extractProjectFrames
     *
     * 2.The outline:
     *         Filter stack trace elements to project package frames only.
     *
     * 3.Function explanation:
     *         Step 1: Read the full stack trace array.
     *         Step 2: Keep elements that start with the project package prefix.
     *         Step 3: Convert matching frames to readable text.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param stackTrace full stack trace array
     * @return project frame strings
     */
    private static List<String> extractProjectFrames(StackTraceElement[] stackTrace) {
        return Arrays.stream(stackTrace)
                .filter(stackTraceElement -> stackTraceElement.getClassName().startsWith(PROJECT_PACKAGE_PREFIX))
                .map(StackTraceElement::toString)
                .toList();
    }

    /**
     * <PRE>
     * 1.Function name:
     *    resolveRootCause
     *
     * 2.The outline:
     *         Resolve deepest throwable in cause chain.
     *
     * 3.Function explanation:
     *         Step 1: Start from current throwable.
     *         Step 2: Traverse cause chain until last node.
     *         Step 3: Return deepest throwable.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param throwable throwable entry point
     * @return root cause throwable
     */
    private static Throwable resolveRootCause(Throwable throwable) {
        if (throwable == null) {
            return new RuntimeException("Unknown error");
        }

        Throwable root = throwable;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root;
    }
}