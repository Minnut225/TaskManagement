package sdc.taskmanagement.common.aop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation for applying JSON schema validation to a controller method parameter.
 * @version 1.0
 * @author Thanh
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface SchemaValidated {

    /**
     * <PRE>
     * 1.Function name:
     *    schemaPath
     *
     * 2.The outline:
     *         Provide classpath-relative JSON schema path.
     *
     * 3.Function explanation:
     *         - Aspect reads this path from annotation metadata.
     *         - JsonSchemaValidator loads/caches corresponding schema.
     *         - Request payload is validated against that schema.
     *
     * 4.Remark:
     *         Example: schemas/project/project-create-request.schema.json
     *
     * </PRE>
     * @return schema path used by JsonSchemaValidator
     */
    String schemaPath();

    /**
     * <PRE>
     * 1.Function name:
     *    objectName
     *
     * 2.The outline:
     *         Provide object name used in binding errors.
     *
     * 3.Function explanation:
     *         - Aspect uses this name when mapping schema violations.
     *         - GlobalExceptionHandler receives stable field-error object name.
     *         - Empty value falls back to parameter type name.
     *
     * 4.Remark:
     *         Keep it consistent with existing validator naming.
     *
     * </PRE>
     * @return binding object name for validation errors
     */
    String objectName() default "";

    /**
     * <PRE>
     * 1.Function name:
     *    treatNullAsEmptyObject
     *
     * 2.The outline:
     *         Control null request normalization before schema validation.
     *
     * 3.Function explanation:
     *         - If true and payload is null, aspect validates an empty object {}.
     *         - This keeps current behavior for optional request bodies.
     *         - If false, raw null payload is validated as-is.
     *
     * 4.Remark:
     *         Default true for backward compatibility with current validators.
     *
     * </PRE>
     * @return true to normalize null payload into {}
     */
    boolean treatNullAsEmptyObject() default true;
}


