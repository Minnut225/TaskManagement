package tma.sample.dto.comment;

import lombok.Data;

import java.util.UUID;

@Data
public class CommentRequest {

    private UUID taskId;
    private String content;
}
