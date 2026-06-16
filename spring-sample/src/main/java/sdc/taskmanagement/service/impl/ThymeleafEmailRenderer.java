package sdc.taskmanagement.service.impl;

import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.StringTemplateResolver;

import sdc.taskmanagement.service.EmailRenderer;

import org.springframework.util.StringUtils;

import java.util.Map;

/**
 * Thymeleaf renderer implementation for file and inline email templates.
 * @version 1.0
 * @author Thanh
 */
@Component
public class ThymeleafEmailRenderer implements EmailRenderer {

    private final SpringTemplateEngine springTemplateEngine;
    private final TemplateEngine inlineTemplateEngine;

    public ThymeleafEmailRenderer(SpringTemplateEngine springTemplateEngine) {
        this.springTemplateEngine = springTemplateEngine;

        StringTemplateResolver resolver = new StringTemplateResolver();
        resolver.setTemplateMode("HTML");
        resolver.setCacheable(false);

        TemplateEngine engine = new TemplateEngine();
        engine.setTemplateResolver(resolver);
        this.inlineTemplateEngine = engine;
    }

    /**
     * <PRE>
     * 1.Function name:
     *    renderFileTemplate
     *
     * 2.The outline:
     *         Render classpath template file under templates/email.
     *
     * 3.Function explanation:
     *         Build Thymeleaf context from variables and process template via SpringTemplateEngine.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param templateName template name
     * @param variables render variables
     * @return rendered html content
     */
    @Override
    public String renderFileTemplate(String templateName, Map<String, Object> variables) {
        Context context = new Context();
        if (variables != null && !variables.isEmpty()) {
            context.setVariables(variables);
        }
        return springTemplateEngine.process(templateName, context);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    renderInlineTemplate
     *
     * 2.The outline:
     *         Render DB template content string using Thymeleaf.
     *
     * 3.Function explanation:
     *         Build context with variables and process raw template text via string-template engine.
     *
     * 4.Remark:
     *         Empty template content returns empty string.
     *
     * </PRE>
     * @param templateContent raw template content
     * @param variables render variables
     * @return rendered html content
     */
    @Override
    public String renderInlineTemplate(String templateContent, Map<String, Object> variables) {
        if (!StringUtils.hasText(templateContent)) {
            return "";
        }

        Context context = new Context();
        if (variables != null && !variables.isEmpty()) {
            context.setVariables(variables);
        }
        return inlineTemplateEngine.process(templateContent, context);
    }
}

