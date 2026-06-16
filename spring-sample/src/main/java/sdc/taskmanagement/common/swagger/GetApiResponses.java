package sdc.taskmanagement.common.swagger;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Reusable Swagger response marker for get/list APIs.
 * @version 1.0
 * @author Thanh
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@DefaultApiResponses
public @interface GetApiResponses {
}

