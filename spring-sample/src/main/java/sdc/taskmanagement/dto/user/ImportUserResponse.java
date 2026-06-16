package sdc.taskmanagement.dto.user;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Setter;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ImportUserResponse {

    private int total;
    private int success;
    private int failed;
    private List<ErrorItem> errors;

    @Getter
    @Setter
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ErrorItem {
        private int row;
        private String error;
    }
}
