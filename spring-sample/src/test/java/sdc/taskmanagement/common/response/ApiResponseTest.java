package sdc.taskmanagement.common.response;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ApiResponseTest {

    @Test
    void builder_shouldCreateResponse() {
        ApiResponse<String> response = ApiResponse.<String>builder()
                .message("Success")
                .data("some data")
                .build();

        assertThat(response.getMessage()).isEqualTo("Success");
        assertThat(response.getData()).isEqualTo("some data");
    }

    @Test
    void builder_shouldCreateResponseWithNullData() {
        ApiResponse<String> response = ApiResponse.<String>builder()
                .message("Success")
                .build();

        assertThat(response.getMessage()).isEqualTo("Success");
        assertThat(response.getData()).isNull();
    }

    @Test
    void builder_shouldCreateResponseWithNullMessage() {
        ApiResponse<Integer> response = ApiResponse.<Integer>builder()
                .data(42)
                .build();

        assertThat(response.getMessage()).isNull();
        assertThat(response.getData()).isEqualTo(42);
    }

    @Test
    void allArgsConstructor_shouldSetFields() {
        ApiResponse<String> response = new ApiResponse<>("Created", "new-item");

        assertThat(response.getMessage()).isEqualTo("Created");
        assertThat(response.getData()).isEqualTo("new-item");
    }

    @Test
    void noArgsConstructor_shouldCreateEmpty() {
        ApiResponse<String> response = new ApiResponse<>();

        assertThat(response.getMessage()).isNull();
        assertThat(response.getData()).isNull();
    }

    @Test
    void setter_shouldUpdateMessage() {
        ApiResponse<String> response = new ApiResponse<>();
        response.setMessage("Updated");

        assertThat(response.getMessage()).isEqualTo("Updated");
    }

    @Test
    void setter_shouldUpdateData() {
        ApiResponse<String> response = new ApiResponse<>();
        response.setData("new-data");

        assertThat(response.getData()).isEqualTo("new-data");
    }

}
