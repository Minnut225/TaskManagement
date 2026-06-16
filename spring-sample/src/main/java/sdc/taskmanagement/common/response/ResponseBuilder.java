package sdc.taskmanagement.common.response;

public class ResponseBuilder {

    private ResponseBuilder() {
        /* This utility class should not be instantiated */
    }


    public static <T> ApiResponse<T> success(T data, String message) {
        return ApiResponse.<T>builder()
                .message(message)
                .data(data)
                .build();
    }
}
