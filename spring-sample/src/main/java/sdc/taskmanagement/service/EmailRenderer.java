package sdc.taskmanagement.service;

import java.util.Map;

/**
 * Rendering contract for email templates.
 * @version 1.0
 * @author Thanh
 */
public interface EmailRenderer {

    /**
     * <PRE>
     * 1.Function name:
     *    renderFileTemplate
     *
     * 2.The outline:
     *         Render a classpath Thymeleaf template by name.
     *
     * 3.Function explanation:
     *         Resolve file template under resources/templates and render with provided variables.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param templateName template name
     * @param variables render variables
     * @return rendered html content
     */
    String renderFileTemplate(String templateName, Map<String, Object> variables);

    /**
     * <PRE>
     * 1.Function name:
     *    renderInlineTemplate
     *
     * 2.The outline:
     *         Render template content string with Thymeleaf.
     *
     * 3.Function explanation:
     *         Use string-template resolver to process DB template content with dynamic variables.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param templateContent raw template content
     * @param variables render variables
     * @return rendered html content
     */
    String renderInlineTemplate(String templateContent, Map<String, Object> variables);
}

