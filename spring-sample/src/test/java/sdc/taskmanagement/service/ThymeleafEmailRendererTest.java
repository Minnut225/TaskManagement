package sdc.taskmanagement.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import sdc.taskmanagement.service.impl.ThymeleafEmailRenderer;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ThymeleafEmailRendererTest {

    @Mock
    private SpringTemplateEngine springTemplateEngine;

    private ThymeleafEmailRenderer renderer;

    @BeforeEach
    void setUp() {
        renderer = new ThymeleafEmailRenderer(springTemplateEngine);
    }

    @Test
    void renderFileTemplate_shouldRenderWithoutVariables_whenVariablesAreNull() {
        when(springTemplateEngine.process(eq("email/project-invite"), any(Context.class)))
                .thenReturn("<html>ok</html>");

        String rendered = renderer.renderFileTemplate("email/project-invite", null);

        assertThat(rendered).isEqualTo("<html>ok</html>");
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);
        verify(springTemplateEngine).process(eq("email/project-invite"), contextCaptor.capture());
        assertThat(contextCaptor.getValue().getVariableNames()).isEmpty();
    }

    @Test
    void renderFileTemplate_shouldRenderWithoutVariables_whenVariablesAreEmpty() {
        when(springTemplateEngine.process(eq("email/registration"), any(Context.class)))
                .thenReturn("<html>registration</html>");

        String rendered = renderer.renderFileTemplate("email/registration", Map.of());

        assertThat(rendered).isEqualTo("<html>registration</html>");
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);
        verify(springTemplateEngine).process(eq("email/registration"), contextCaptor.capture());
        assertThat(contextCaptor.getValue().getVariableNames()).isEmpty();
    }

    @Test
    void renderFileTemplate_shouldSetVariables_whenVariablesAreProvided() {
        Map<String, Object> variables = Map.of("name", "Alice", "project", "Portal");
        when(springTemplateEngine.process(eq("email/system-announcement"), any(Context.class)))
                .thenReturn("<html>system</html>");

        String rendered = renderer.renderFileTemplate("email/system-announcement", variables);

        assertThat(rendered).isEqualTo("<html>system</html>");
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);
        verify(springTemplateEngine).process(eq("email/system-announcement"), contextCaptor.capture());
        Context context = contextCaptor.getValue();
        assertThat(context.getVariable("name")).isEqualTo("Alice");
        assertThat(context.getVariable("project")).isEqualTo("Portal");
    }

    @Test
    void renderInlineTemplate_shouldReturnEmptyString_whenTemplateContentIsBlank() {
        String rendered = renderer.renderInlineTemplate("   ", Map.of("name", "Alice"));

        assertThat(rendered).isEmpty();
    }

    @Test
    void renderInlineTemplate_shouldRenderWithoutVariables_whenVariablesAreNull() {
        String rendered = renderer.renderInlineTemplate("<p>Hello world</p>", null);

        assertThat(rendered).contains("Hello world");
    }

    @Test
    void renderInlineTemplate_shouldRenderWithoutVariables_whenVariablesAreEmpty() {
        String rendered = renderer.renderInlineTemplate("<p>Static body</p>", Map.of());

        assertThat(rendered).contains("Static body");
    }

    @Test
    void renderInlineTemplate_shouldRenderWithVariables_whenVariablesAreProvided() {
        String rendered = renderer.renderInlineTemplate("<p>Hello [[${name}]]</p>", Map.of("name", "Alice"));

        assertThat(rendered).contains("Hello Alice");
    }
}
