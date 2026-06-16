package sdc.taskmanagement.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.template.EmailTemplateRenderResult;
import sdc.taskmanagement.entity.EmailTemplate;
import sdc.taskmanagement.enums.EmailErrorCode;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.model.EmailTemplateIdSupport;
import sdc.taskmanagement.repository.EmailTemplateRepository;
import sdc.taskmanagement.service.impl.EmailTemplateServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailTemplateServiceImplTest {

    @Mock
    private EmailTemplateRepository emailTemplateRepository;

    @Mock
    private EmailRenderer emailRenderer;

        @Mock
        private ResourceLoader mockResourceLoader;

        @Mock
        private Resource mockResource;

    private EmailTemplateServiceImpl emailTemplateService;

    private Cache<String, EmailTemplate> emailTemplateCache;

    private ResourceLoader resourceLoader;

    @BeforeEach
    void setUp() {
        emailTemplateCache = Caffeine.newBuilder()
                .maximumSize(100)
                .expireAfterWrite(10, TimeUnit.MINUTES)
                .recordStats()
                .build();
        resourceLoader = new DefaultResourceLoader();
                emailTemplateService = createService(resourceLoader);
        }

        @Test
        void invalidateTemplateCache_shouldThrowBusinessException_whenEmailTypeIsNull() {
                BusinessException exception = assertThrows(BusinessException.class, () -> emailTemplateService.invalidateTemplateCache(null));

                assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        @Test
        void getTemplateOld_shouldThrowBusinessException_whenEmailTypeIsNull() {
                BusinessException exception = assertThrows(BusinessException.class, () -> emailTemplateService.getTemplateOld(null, "registration"));

                assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        @Test
        void getTemplateOld_shouldThrowBusinessException_whenTemplateNameIsBlank() {
                BusinessException exception = assertThrows(BusinessException.class, () -> emailTemplateService.getTemplateOld(EmailType.REGISTRATION, "   "));

                assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        @Test
        void getTemplateOld_shouldNormalizeDatabaseTemplate_whenEmailTypeAndMetadataNeedFallback() {
                EmailType emailType = EmailType.REGISTRATION;
                EmailTemplate template = buildTemplate(null, "   ", "<p>Content</p>", null, null);

                when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                                .thenReturn(Optional.of(template));

                EmailTemplate result = emailTemplateService.getTemplateOld(emailType, "registration");

                assertThat(result.getEmailType()).isEqualTo(emailType);
                assertThat(result.getTemplateId()).isNull();
                assertThat(result.getSubject()).isEqualTo("Welcome to Task Management");
                assertThat(result.getContent()).isEqualTo("<p>Content</p>");
                assertThat(result.getVersion()).isNull();
                verify(emailTemplateRepository).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
        }

        @Test
        void getTemplateOld_shouldThrowBusinessException_whenTemplateResourceIsMissingWithHtmlSuffix() {
                EmailType emailType = EmailType.REGISTRATION;

                when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                                .thenReturn(Optional.empty());

                BusinessException exception = assertThrows(BusinessException.class, () -> emailTemplateService.getTemplateOld(emailType, "missing-template.html"));

                assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_TEMPLATE_NOT_CONFIGURED);
                verify(emailTemplateRepository).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
        }

        @Test
        void getTemplateOld_shouldThrowBusinessException_whenTemplateResourceContentIsBlank() throws IOException {
                EmailType emailType = EmailType.REGISTRATION;
                EmailTemplateServiceImpl service = createService(mockResourceLoader);

                when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                                .thenReturn(Optional.empty());
                when(mockResourceLoader.getResource(anyString())).thenReturn(mockResource);
                when(mockResource.exists()).thenReturn(Boolean.TRUE);
                doReturn(new ByteArrayInputStream(new byte[0])).when(mockResource).getInputStream();

                BusinessException exception = assertThrows(BusinessException.class, () -> service.getTemplateOld(emailType, "registration"));

                assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_TEMPLATE_NOT_CONFIGURED);
                verify(emailTemplateRepository).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
        }

        @Test
        void getTemplateOld_shouldThrowBusinessException_whenTemplateResourceCannotBeRead() throws IOException {
                EmailType emailType = EmailType.REGISTRATION;
                EmailTemplateServiceImpl service = createService(mockResourceLoader);

                when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                                .thenReturn(Optional.empty());
                when(mockResourceLoader.getResource(anyString())).thenReturn(mockResource);
                when(mockResource.exists()).thenReturn(Boolean.TRUE);
                doThrow(new IOException("boom")).when(mockResource).getInputStream();

                BusinessException exception = assertThrows(BusinessException.class, () -> service.getTemplateOld(emailType, "registration"));

                assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_TEMPLATE_NOT_CONFIGURED);
                verify(emailTemplateRepository).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
        }

        @Test
        void buildTemplateResourcePath_shouldHandleNullTemplateName() throws Exception {
                Method method = EmailTemplateServiceImpl.class.getDeclaredMethod("buildTemplateResourcePath", String.class);
                method.setAccessible(true);

                String result = (String) method.invoke(emailTemplateService, new Object[]{null});

                assertThat(result).isEqualTo("classpath:templates/email/null.html");
        }

        @Test
        void getTemplateWithCache_shouldThrowBusinessException_whenEmailTypeIsBlank() {
                BusinessException exception = assertThrows(BusinessException.class, () -> emailTemplateService.getTemplateWithCache("   "));

                assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        @Test
        void getTemplateWithCache_shouldThrowBusinessException_whenEmailTypeIsInvalid() {
                BusinessException exception = assertThrows(BusinessException.class, () -> emailTemplateService.getTemplateWithCache("NOT_A_REAL_TYPE"));

                assertThat(exception.getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        @Test
        void getTemplateWithCache_shouldFallbackToProjectInviteTemplate_whenDatabaseTemplateMissing() {
                EmailType emailType = EmailType.PROJECT_INVITE;

                when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                                .thenReturn(Optional.empty());

                EmailTemplate result = emailTemplateService.getTemplateWithCache(emailType.name());

                assertThat(result.getTemplateId()).isEqualTo(EmailTemplateIdSupport.resolveDeterministicId(emailType));
                assertThat(result.getSubject()).isEqualTo("You have been added to a project");
                assertThat(result.getContent()).contains("You have been added to project");
                assertThat(result.getVersion()).isEqualTo(1);
                verify(emailTemplateRepository).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
        }

        @Test
        void getTemplateWithCache_shouldFallbackToTaskStatusUpdateTemplate_whenDatabaseTemplateMissing() {
                EmailType emailType = EmailType.TASK_STATUS_UPDATE;

                when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                                .thenReturn(Optional.empty());

                EmailTemplate result = emailTemplateService.getTemplateWithCache(emailType.name());

                assertThat(result.getTemplateId()).isEqualTo(EmailTemplateIdSupport.resolveDeterministicId(emailType));
                assertThat(result.getSubject()).isEqualTo("Task status updated");
                assertThat(result.getContent()).contains("updated task");
                assertThat(result.getVersion()).isEqualTo(1);
                verify(emailTemplateRepository).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
    }

    @Test
    void resolveAndRender_shouldUseInlineTemplateAndTrimSubject_whenDbTemplateHasContentAndSubject() {
        EmailType emailType = EmailType.PROJECT_INVITE;
        UUID templateId = UUID.randomUUID();
        EmailTemplate template = buildTemplate(emailType, "  Project invitation  ", "<p>Hello [[${name}]]</p>", templateId, 5);
        Map<String, Object> variables = Map.of("name", "Alice");

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                .thenReturn(Optional.of(template));
        when(emailRenderer.renderInlineTemplate(template.getContent(), variables))
                .thenReturn("<p>Hello Alice</p>");

        EmailTemplateRenderResult result = emailTemplateService.resolveAndRender(emailType, "project-invite", variables);

        assertThat(result.templateId()).isEqualTo(templateId);
        assertThat(result.subject()).isEqualTo("Project invitation");
        assertThat(result.renderedContent()).isEqualTo("<p>Hello Alice</p>");
        assertThat(result.templateVersion()).isEqualTo(5);
        verify(emailRenderer).renderInlineTemplate(template.getContent(), variables);
        verify(emailRenderer, never()).renderFileTemplate("email/project-invite", variables);
    }

    @Test
    void getTemplateOld_shouldReturnDatabaseSnapshot_whenDatabaseTemplateHasContent() {
        EmailType emailType = EmailType.PROJECT_INVITE;
        UUID templateId = UUID.randomUUID();
        EmailTemplate template = buildTemplate(emailType, "  Project invitation  ", "<p>Hello [[${name}]]</p>", templateId, 5);

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                .thenReturn(Optional.of(template));

        EmailTemplate result = emailTemplateService.getTemplateOld(emailType, "project-invite");

        assertThat(result.getTemplateId()).isEqualTo(templateId);
        assertThat(result.getSubject()).isEqualTo("Project invitation");
        assertThat(result.getContent()).isEqualTo(template.getContent());
        assertThat(result.getVersion()).isEqualTo(5);
        verify(emailTemplateRepository).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
    }

    @Test
    void getTemplateOld_shouldFallbackToResourceTemplate_whenDatabaseTemplateMissing() {
        EmailType emailType = EmailType.REGISTRATION;

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                .thenReturn(Optional.empty());

        EmailTemplate result = emailTemplateService.getTemplateOld(emailType, "registration");

        assertThat(result.getTemplateId()).isEqualTo(EmailTemplateIdSupport.resolveDeterministicId(emailType));
        assertThat(result.getSubject()).isEqualTo("Welcome to Task Management");
        assertThat(result.getVersion()).isEqualTo(1);
        assertThat(result.getContent()).contains("Your account has been created successfully.");
        verify(emailTemplateRepository).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
    }

    @Test
    void getTemplateWithCache_shouldCacheDatabaseTemplateAfterFirstLoad() {
        EmailType emailType = EmailType.TASK_ASSIGNMENT;
        UUID templateId = UUID.randomUUID();
        EmailTemplate template = buildTemplate(emailType, "Task assignment notification", "<p>Assigned</p>", templateId, 2);

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                .thenReturn(Optional.of(template));

        EmailTemplate first = emailTemplateService.getTemplateWithCache(emailType.name());
        EmailTemplate second = emailTemplateService.getTemplateWithCache(emailType.name());

        assertThat(first.getTemplateId()).isEqualTo(templateId);
        assertThat(first.getSubject()).isEqualTo("Task assignment notification");
        assertThat(second.getTemplateId()).isEqualTo(templateId);
        assertThat(second.getContent()).isEqualTo(template.getContent());
        verify(emailTemplateRepository, times(1)).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
    }

    @Test
    void getTemplateWithCache_shouldFallbackToResourceTemplate_whenDatabaseTemplateMissing() {
        EmailType emailType = EmailType.SYSTEM_ANNOUNCEMENT;

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                .thenReturn(Optional.empty());

        EmailTemplate result = emailTemplateService.getTemplateWithCache(emailType.name());

        assertThat(result.getTemplateId()).isEqualTo(EmailTemplateIdSupport.resolveDeterministicId(emailType));
        assertThat(result.getSubject()).isEqualTo("System announcement");
        assertThat(result.getVersion()).isEqualTo(1);
        assertThat(result.getContent()).contains("This is an automated system announcement.");
        verify(emailTemplateRepository).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
    }

    @Test
    void invalidateTemplateCache_shouldReloadTemplateAfterEviction() {
        EmailType emailType = EmailType.REGISTRATION;
        EmailTemplate firstTemplate = buildTemplate(emailType, "First subject", "<p>First</p>", UUID.randomUUID(), 1);
        EmailTemplate secondTemplate = buildTemplate(emailType, "Second subject", "<p>Second</p>", UUID.randomUUID(), 2);

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                .thenReturn(Optional.of(firstTemplate), Optional.of(secondTemplate));

        EmailTemplate first = emailTemplateService.getTemplateWithCache(emailType.name());
        emailTemplateService.invalidateTemplateCache(emailType);
        EmailTemplate second = emailTemplateService.getTemplateWithCache(emailType.name());

        assertThat(first.getTemplateId()).isEqualTo(firstTemplate.getTemplateId());
        assertThat(second.getTemplateId()).isEqualTo(secondTemplate.getTemplateId());
        assertThat(second.getSubject()).isEqualTo("Second subject");
        verify(emailTemplateRepository, times(2)).findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType);
    }

    @Test
    void resolveAndRender_shouldUseMappedDefaultSubject_whenDbTemplateSubjectIsBlank() {
        EmailType emailType = EmailType.TASK_ASSIGNMENT;
        UUID templateId = UUID.randomUUID();
        EmailTemplate template = buildTemplate(emailType, "   ", "<p>Assigned</p>", templateId, 2);
        Map<String, Object> variables = Map.of("taskName", "Task A");

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                .thenReturn(Optional.of(template));
        when(emailRenderer.renderInlineTemplate(template.getContent(), variables))
                .thenReturn("<p>Assigned</p>");

        EmailTemplateRenderResult result = emailTemplateService.resolveAndRender(emailType, "task-assignment", variables);

        assertThat(result.templateId()).isEqualTo(templateId);
        assertThat(result.subject()).isEqualTo("Task assignment notification");
        assertThat(result.renderedContent()).isEqualTo("<p>Assigned</p>");
        assertThat(result.templateVersion()).isEqualTo(2);
        verify(emailRenderer).renderInlineTemplate(template.getContent(), variables);
        verify(emailRenderer, never()).renderFileTemplate("email/task-assignment", variables);
    }

    @Test
    void resolveAndRender_shouldReturnGenericDefaultSubject_whenDbTemplateSubjectIsNullAndEmailTypeIsNull() {
        UUID templateId = UUID.randomUUID();
        EmailTemplate template = buildTemplate(null, null, "<p>Body</p>", templateId, 3);
        Map<String, Object> variables = Map.of("value", "x");

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(null))
                .thenReturn(Optional.of(template));
        when(emailRenderer.renderInlineTemplate(template.getContent(), variables))
                .thenReturn("<p>Body</p>");

        EmailTemplateRenderResult result = emailTemplateService.resolveAndRender(null, "ignored", variables);

        assertThat(result.templateId()).isEqualTo(templateId);
        assertThat(result.subject()).isEqualTo("Notification");
        assertThat(result.renderedContent()).isEqualTo("<p>Body</p>");
        assertThat(result.templateVersion()).isEqualTo(3);
        verify(emailRenderer).renderInlineTemplate(template.getContent(), variables);
        verify(emailRenderer, never()).renderFileTemplate("email/ignored", variables);
    }

    @Test
    void resolveAndRender_shouldFallbackToFileTemplate_whenDbTemplateExistsButContentIsBlank() {
        EmailType emailType = EmailType.REGISTRATION;
        UUID templateId = UUID.randomUUID();
        EmailTemplate template = buildTemplate(emailType, "Ignored", "   ", templateId, 9);
        Map<String, Object> variables = Map.of("fullName", "Alice");

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                .thenReturn(Optional.of(template));
        when(emailRenderer.renderFileTemplate("email/registration", variables))
                .thenReturn("<html>Fallback registration</html>");

        EmailTemplateRenderResult result = emailTemplateService.resolveAndRender(emailType, "registration", variables);

        assertThat(result.templateId()).isEqualTo(EmailTemplateIdSupport.resolveDeterministicId(emailType));
        assertThat(result.subject()).isEqualTo("Welcome to Task Management");
        assertThat(result.renderedContent()).isEqualTo("<html>Fallback registration</html>");
        assertThat(result.templateVersion()).isEqualTo(1);
        verify(emailRenderer, never()).renderInlineTemplate(template.getContent(), variables);
        verify(emailRenderer).renderFileTemplate("email/registration", variables);
    }

    @Test
    void resolveAndRender_shouldFallbackToFileTemplate_whenDbTemplateMissing() {
        EmailType emailType = EmailType.SYSTEM_ANNOUNCEMENT;
        Map<String, Object> variables = Map.of("message", "Maintenance");

        when(emailTemplateRepository.findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType))
                .thenReturn(Optional.empty());
        when(emailRenderer.renderFileTemplate("email/system-announcement", variables))
                .thenReturn("<html>System fallback</html>");

        EmailTemplateRenderResult result = emailTemplateService.resolveAndRender(emailType, "system-announcement", variables);

        assertThat(result.templateId()).isEqualTo(EmailTemplateIdSupport.resolveDeterministicId(emailType));
        assertThat(result.subject()).isEqualTo("System announcement");
        assertThat(result.renderedContent()).isEqualTo("<html>System fallback</html>");
        assertThat(result.templateVersion()).isEqualTo(1);
        verify(emailRenderer).renderFileTemplate("email/system-announcement", variables);
    }

    private static EmailTemplate buildTemplate(
            EmailType emailType,
            String subject,
            String content,
            UUID templateId,
            Integer version
    ) {
        EmailTemplate template = new EmailTemplate();
        template.setEmailType(emailType);
        template.setSubject(subject);
        template.setContent(content);
        template.setTemplateId(templateId);
        template.setVersion(version);
        template.setIsActive(Boolean.TRUE);
        return template;
    }

        private EmailTemplateServiceImpl createService(ResourceLoader loader) {
                return new EmailTemplateServiceImpl(
                                emailTemplateRepository,
                                emailRenderer,
                                emailTemplateCache,
                                loader
                );
        }
}
