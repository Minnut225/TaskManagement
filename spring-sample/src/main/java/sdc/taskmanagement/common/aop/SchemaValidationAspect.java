package sdc.taskmanagement.common.aop;

import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.validation.JsonSchemaValidator;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Aspect that validates annotated controller request payloads against JSON schema.
 * Caches metadata to avoid repeated reflection scanning per API endpoint.
 * @version 2.0
 * @author Thanh
 */
@Aspect
@Component
@RequiredArgsConstructor
public class SchemaValidationAspect {

    private final JsonSchemaValidator jsonSchemaValidator;

    private final Map<Method, List<ValidationTarget>> validationCache = new ConcurrentHashMap<>();

    /**
     * Immutable model for one validation target (parameter index + annotation metadata).
     */
    private record ValidationTarget(int parameterIndex, SchemaValidated annotation) {}

    /**
     * <PRE>
     * 1.Function name:
     *    validateAnnotatedRequestPayloads
     *
     * 2.The outline:
     *         Intercept controller methods and validate parameters marked by SchemaValidated.
     *
     * 3.Function explanation:
     *         - Resolve method from join point and check metadata cache.
     *         - Cache metadata after first-time reflection scan (O(1) on subsequent calls).
     *         - Validate each @SchemaValidated argument with configured schema path.
     *         - Map schema violations to GlobalExceptionHandler for error normalization.
     *
     * 4.Remark:
     *         Caching is thread-safe via ConcurrentHashMap. Reflection scanning runs once per endpoint.
     *
     * </PRE>
     * @param joinPoint intercepted controller method context
     * @return original controller method result
     * @exception Throwable when downstream method or validation fails
     */
    @Around("execution(* sdc.taskmanagement.controller..*(..))")
    public Object validateAnnotatedRequestPayloads(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature methodSignature = (MethodSignature) joinPoint.getSignature();
        Method method = methodSignature.getMethod();

        List<ValidationTarget> targets = validationCache.computeIfAbsent(method, this::inspectMethod);

        if (!targets.isEmpty()) {
            Object[] args = joinPoint.getArgs();
            for (ValidationTarget target : targets) {
                validateParameter(args[target.parameterIndex()], target.annotation());
            }
        }

        return joinPoint.proceed();
    }

    /**
     * <PRE>
     * 1.Function name:
     *    inspectMethod
     *
     * 2.The outline:
     *         Scan method parameters and extract validation targets via reflection.
     *
     * 3.Function explanation:
     *         - Iterate method parameter annotations.
     *         - Collect indices and @SchemaValidated metadata.
     *         - Return immutable list for thread-safe caching.
     *
     * 4.Remark:
     *         Invoked once per endpoint (via computeIfAbsent). Result is cached for performance.
     *
     * </PRE>
     * @param method method to inspect
     * @return unmodifiable list of validation targets (may be empty)
     */
    private List<ValidationTarget> inspectMethod(Method method) {
        Annotation[][] parameterAnnotations = method.getParameterAnnotations();
        List<ValidationTarget> targets = new ArrayList<>();

        for (int index = 0; index < parameterAnnotations.length; index++) {
            for (Annotation annotation : parameterAnnotations[index]) {
                if (annotation instanceof SchemaValidated schemaValidated) {
                    targets.add(new ValidationTarget(index, schemaValidated));
                }
            }
        }

        return targets.isEmpty() ? Collections.emptyList() : Collections.unmodifiableList(targets);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    validateParameter
     *
     * 2.The outline:
     *         Validate one parameter payload against configured JSON schema.
     *
     * 3.Function explanation:
     *         - Normalize null payloads when treatNullAsEmptyObject is true.
     *         - Delegate to JsonSchemaValidator for schema validation.
     *         - Propagate ValidationException to GlobalExceptionHandler.
     *
     * 4.Remark:
     *         Exceptions are intentionally not caught here; GlobalExceptionHandler converts them to error responses.
     *
     * </PRE>
     * @param argument payload value from invocation
     * @param schemaValidated annotation metadata
     * @exception org.everit.json.schema.ValidationException when schema validation fails
     */
    private void validateParameter(Object argument, SchemaValidated schemaValidated) {
        Object payload = argument;
        if (payload == null && schemaValidated.treatNullAsEmptyObject()) {
            payload = Collections.emptyMap();
        }
        jsonSchemaValidator.validate(schemaValidated.schemaPath(), payload);
    }
}