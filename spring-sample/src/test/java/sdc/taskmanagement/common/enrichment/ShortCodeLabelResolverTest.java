package sdc.taskmanagement.common.enrichment;

import org.junit.jupiter.api.Test;

import sdc.taskmanagement.common.utils.ShortCodeLabelResolver;

import static org.assertj.core.api.Assertions.assertThat;

class ShortCodeLabelResolverTest {

    private final ShortCodeLabelResolver resolver = new ShortCodeLabelResolver();

    @Test
    void resolveTaskStatusLabel_shouldMapKnownCodes() {
        assertThat(resolver.resolveTaskStatusLabel("TODO")).isEqualTo("To Do");
        assertThat(resolver.resolveTaskStatusLabel("IN_PROGRESS")).isEqualTo("In Progress");
        assertThat(resolver.resolveTaskStatusLabel("DONE")).isEqualTo("Done");
    }

    @Test
    void resolveLabel_shouldFallbackForUnknownCode() {
        assertThat(resolver.resolveLabel("TASK_STATUS", "BLOCKED_BY_EXTERNAL")).isEqualTo("Blocked By External");
    }

    @Test
    void resolveLabel_shouldReturnEmptyStringWhenShortCodeIsBlank() {
        assertThat(resolver.resolveLabel("TASK_STATUS", "   ")).isEmpty();
    }

    @Test
    void resolveLabel_shouldFallbackToTitleCaseWhenDictionaryKeyIsNull() {
        assertThat(resolver.resolveLabel(null, "__A__B__")).isEqualTo("A B");
    }
}

