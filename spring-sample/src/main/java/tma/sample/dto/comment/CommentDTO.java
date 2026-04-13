package tma.sample.dto.comment;

import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Data
public class CommentDTO {

    private UUID id;
    private String content;
    private UUID createdBy;
    private Instant createdAt;
}
