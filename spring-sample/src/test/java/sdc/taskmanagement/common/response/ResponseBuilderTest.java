package sdc.taskmanagement.common.response;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseBuilderTest {

    @Test
    void success_shouldBuildApiResponse() {
        String data = "test-data";
        ApiResponse<String> response = ResponseBuilder.success(data, "Operation successful");

        assertThat(response.getMessage()).isEqualTo("Operation successful");
        assertThat(response.getData()).isEqualTo("test-data");
    }

    @Test
    void success_withNullData_shouldBuildResponse() {
        ApiResponse<String> response = ResponseBuilder.success(null, "No data");

        assertThat(response.getMessage()).isEqualTo("No data");
        assertThat(response.getData()).isNull();
    }

    @Test
    void success_withIntegerData_shouldBuildTypedResponse() {
        ApiResponse<Integer> response = ResponseBuilder.success(100, "Count");

        assertThat(response.getMessage()).isEqualTo("Count");
        assertThat(response.getData()).isEqualTo(100);
    }

    @Test
    void success_withGenericListData_shouldPreserveType() {
        java.util.List<String> items = java.util.List.of("a", "b", "c");
        ApiResponse<java.util.List<String>> response = ResponseBuilder.success(items, "Items retrieved");

        assertThat(response.getData()).hasSize(3);
        assertThat(response.getData()).containsExactly("a", "b", "c");
    }

    @Test
    void success_withEmptyStringMessage_shouldBuildResponse() {
        ApiResponse<String> response = ResponseBuilder.success("data", "");

        assertThat(response.getMessage()).isEmpty();
        assertThat(response.getData()).isEqualTo("data");
    }
}
