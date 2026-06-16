package sdc.taskmanagement.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.service.EmailTemplateService;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class EmailTemplateCacheWarmupListenerTest {

    @Mock
    private EmailTemplateService emailTemplateService;

    @InjectMocks
    private EmailTemplateCacheWarmupListener emailTemplateCacheWarmupListener;

    @Test
    void warmUpEmailTemplateCache_shouldPreloadEveryEmailType() {
        emailTemplateCacheWarmupListener.warmUpEmailTemplateCache();

        for (EmailType emailType : EmailType.values()) {
            verify(emailTemplateService, times(1)).getTemplateWithCache(emailType.name());
        }
        verifyNoMoreInteractions(emailTemplateService);
    }

    @Test
    void warmUpEmailTemplateCache_shouldPropagateFailure() {
        doThrow(new IllegalStateException("cache warmup failed")).when(emailTemplateService).getTemplateWithCache(anyString());

        assertThatThrownBy(() -> emailTemplateCacheWarmupListener.warmUpEmailTemplateCache())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("cache warmup failed");

        verify(emailTemplateService, times(1)).getTemplateWithCache(EmailType.PROJECT_INVITE.name());
        verifyNoMoreInteractions(emailTemplateService);
    }
}