package tma.sample.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
public class ImportUserResponse {

    private int total;
    private int success;
    private int failed;
    private List<ErrorItem> errors;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ErrorItem {
        private int row;
        private String error;
    }
}
