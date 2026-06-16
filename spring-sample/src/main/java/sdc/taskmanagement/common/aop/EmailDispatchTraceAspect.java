package sdc.taskmanagement.common.aop;

import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.utils.ExceptionLogHelper;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * Aspect for tracing email dispatch lifecycle and latency.
 * @version 1.0
 * @author Thanh
 */
@Aspect
@Component
@Slf4j
public class EmailDispatchTraceAspect {

    /**
     * <PRE>
     * 1.Function name:
     *    traceEmailDispatch
     *
     * 2.The outline:
     *         Trace execution time and result for email dispatch methods.
     *
     * 3.Function explanation:
     *         - Capture start timestamp before dispatch.
     *         - Proceed target method and log elapsed time.
     *         - Log exception details for operational troubleshooting.
     *
     * 4.Remark:
     *         Keep logs free of dynamic template data to avoid sensitive output.
     *
     * </PRE>
     * @param joinPoint intercepted method context
     * @return target method result
     * @exception Throwable when intercepted method fails
     */
    @Around("@annotation(EmailDispatchTrace)")
    public Object traceEmailDispatch(ProceedingJoinPoint joinPoint) throws Throwable {
        long startedAt = System.currentTimeMillis();
        String methodName = joinPoint.getSignature().toShortString();
        try {
            Object result = joinPoint.proceed();
            log.info("Email dispatch completed: method={}, durationMs={}", methodName, System.currentTimeMillis() - startedAt);
            return result;
        } catch (Throwable ex) {
            ExceptionLogHelper.errorRootCause(
                    log,
                    ex,
                    "Email dispatch failed: method=" + methodName + ", durationMs=" + (System.currentTimeMillis() - startedAt)
            );
            throw ex;
        }
    }
}

