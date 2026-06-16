package sdc.taskmanagement.dto.template;

import java.util.UUID;

/**
 * Render result containing template id, subject/body and template version metadata.
 * @version 1.0
 * @author Thanh
 */
public record EmailTemplateRenderResult(
        UUID templateId,
        String subject,
        String renderedContent,
        Integer templateVersion
) {
}
