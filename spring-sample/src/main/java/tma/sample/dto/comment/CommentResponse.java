package tma.sample.dto.comment;

import lombok.Data;

import java.util.UUID;

@Data
public class CommentResponse {

    private UUID id;
    private UUID taskId;
    private String content;
}
