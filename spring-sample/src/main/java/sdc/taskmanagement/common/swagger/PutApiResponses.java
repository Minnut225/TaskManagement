package sdc.taskmanagement.common.swagger;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import sdc.taskmanagement.common.constant.OpenApiDocConstants;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Reusable Swagger error responses for update APIs.
 * @version 1.0
 * @author Thanh
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@DefaultApiResponses
@ApiResponse(responseCode = "404", ref = OpenApiDocConstants.RESPONSE_NOT_FOUND)
@ApiResponse(responseCode = "409", ref = OpenApiDocConstants.RESPONSE_CONFLICT)
public @interface PutApiResponses {
}

