package sdc.taskmanagement.service.impl;

import com.github.benmanes.caffeine.cache.Cache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.template.EmailTemplateRenderResult;
import sdc.taskmanagement.entity.EmailTemplate;
import sdc.taskmanagement.enums.EmailErrorCode;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.model.EmailTemplateIdSupport;
import sdc.taskmanagement.repository.EmailTemplateRepository;
import sdc.taskmanagement.service.EmailRenderer;
import sdc.taskmanagement.service.EmailTemplateService;

import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

/**
 * Default email template resolver with DB-first then local-file fallback strategy.
 *
 * @author Thanh
 * @version 1.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailTemplateServiceImpl implements EmailTemplateService {

    private static final Map<EmailType, String> DEFAULT_SUBJECTS = buildDefaultSubjects();
    private static final String RESOURCE_TEMPLATE_PREFIX = "classpath:templates/email/";
    private static final String RESOURCE_TEMPLATE_SUFFIX = ".html";

    private final EmailTemplateRepository emailTemplateRepository;
    private final EmailRenderer emailRenderer;
    private final Cache<String, EmailTemplate> emailTemplateCache;
    private final ResourceLoader resourceLoader;

    /**
     * <PRE>
     * 1.Function name:
     * resolveAndRender
     * <p>
     * 2.The outline:
     * Resolve active template from DB first and fallback to local file template.
     * <p>
     * 3.Function explanation:
     * - Load newest active DB template by type.
     * - Render DB content inline when available.
     * - Otherwise render file template under templates/email.
     * <p>
     * 4.Remark:
     * None
     *
     * </PRE>
     *
     * @param emailType    email type
     * @param templateName template name
     * @param variables    render variables
     * @return render result with subject/content/version
     */
    @Override
    public EmailTemplateRenderResult resolveAndRender(EmailType emailType, String templateName, Map<String, Object> variables) {
        EmailTemplate template = emailTemplateRepository
                .findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType)
                .orElse(null);

        if (template != null && StringUtils.hasText(template.getContent())) {
            String rendered = emailRenderer.renderInlineTemplate(template.getContent(), variables);
            String subject = StringUtils.hasText(template.getSubject())
                    ? template.getSubject().trim()
                    : getDefaultSubject(emailType);
            return new EmailTemplateRenderResult(template.getTemplateId(), subject, rendered, template.getVersion());
        }

        String rendered = emailRenderer.renderFileTemplate("email/" + templateName, variables);
        return new EmailTemplateRenderResult(
                EmailTemplateIdSupport.resolveDeterministicId(emailType),
                getDefaultSubject(emailType),
                rendered,
                1
        );
    }

    /**
     * <PRE>
     * 1.Function name:
     * getTemplateOld
     * <p>
     * 2.The outline:
     * Resolve the legacy email template snapshot without caching.
     * <p>
     * 3.Function explanation:
     * - Query the active database template by email type.
     * - Fallback to the classpath template when the database template is missing or empty.
     * - Return the resolved template snapshot without rendering it.
     * <p>
     * 4.Remark:
     * This keeps the existing DB plus resource fallback flow available as a separate mode.
     *
     * </PRE>
     *
     * @param emailType    email type
     * @param templateName template name
     * @return resolved template snapshot
     */
    @Override
    public EmailTemplate getTemplateOld(EmailType emailType, String templateName) {
        return copyTemplate(resolveTemplateSnapshot(emailType, templateName));
    }

    /**
     * <PRE>
     * 1.Function name:
     * getTemplateWithCache
     * <p>
     * 2.The outline:
     * Resolve an email template snapshot using the in-memory cache.
     * <p>
     * 3.Function explanation:
     * - Check the cache by email type.
     * - On cache miss, resolve the active database template.
     * - Fallback to the classpath template when the database template is missing or empty.
     * - Return the resolved template snapshot.
     * <p>
     * 4.Remark:
     * The cache entry is keyed by the logical email type name.
     *
     * </PRE>
     *
     * @param emailType email type name
     * @return resolved template snapshot
     * @throws BusinessException when the email type is invalid or the template cannot be resolved
     */
    @Override
    public EmailTemplate getTemplateWithCache(String emailType) {
        EmailType resolvedEmailType = resolveEmailType(emailType);
        String cacheKey = resolvedEmailType.name();

        EmailTemplate cachedTemplate = emailTemplateCache.getIfPresent(cacheKey);
        if (cachedTemplate != null) {
            log.debug("Email template cache hit: emailType={}", resolvedEmailType);
            return copyTemplate(cachedTemplate);
        }

        log.debug("Email template cache miss: emailType={}", resolvedEmailType);
        EmailTemplate loadedTemplate = emailTemplateCache.get(
                cacheKey,
                key -> resolveTemplateSnapshot(resolvedEmailType, resolveTemplateName(resolvedEmailType))
        );
        return copyTemplate(loadedTemplate);
    }

    /**
     * <PRE>
     * 1.Function name:
     * invalidateTemplateCache
     * <p>
     * 2.The outline:
     * Remove one cached template snapshot.
     * <p>
     * 3.Function explanation:
     * Evict the entry by email type so the next lookup reloads the latest value.
     * <p>
     * 4.Remark:
     * Intended for future template update flows.
     *
     * </PRE>
     *
     * @param emailType email type to evict
     */
    @Override
    public void invalidateTemplateCache(EmailType emailType) {
        if (emailType == null) {
            throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
        }
        emailTemplateCache.invalidate(emailType.name());
        log.debug("Email template cache invalidated: emailType={}", emailType);
    }

    /**
     * <PRE>
     * 1.Function name:
     * resolveTemplateSnapshot
     * <p>
     * 2.The outline:
     * Load the active template snapshot from the database or classpath.
     * <p>
     * 3.Function explanation:
     * - Validate the incoming template identity.
     * - Prefer the newest active database template when it has content.
     * - Fallback to the classpath template when the database template is missing or blank.
     * <p>
     * 4.Remark:
     * Shared by both legacy and cache-backed resolution paths.
     *
     * </PRE>
     *
     * @param emailType    email type
     * @param templateName template name
     * @return resolved template snapshot
     */
    private EmailTemplate resolveTemplateSnapshot(EmailType emailType, String templateName) {
        if (emailType == null || !StringUtils.hasText(templateName)) {
            throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        return emailTemplateRepository
                .findFirstByEmailTypeAndIsActiveTrueOrderByIdVersionDesc(emailType)
                .filter(template -> StringUtils.hasText(template.getContent()))
                .map(template -> prepareDatabaseTemplate(template, emailType))
                .orElseGet(() -> loadTemplateFromResource(emailType, templateName));
    }

    /**
     * <PRE>
     * 1.Function name:
     * prepareDatabaseTemplate
     * <p>
     * 2.The outline:
     * Normalize a database template before returning it to callers.
     * <p>
     * 3.Function explanation:
     * - Copy the database entity to avoid mutating the cached or managed instance.
     * - Trim the subject or fall back to the default subject for the email type.
     * <p>
     * 4.Remark:
     * The returned snapshot keeps the original template content unchanged.
     *
     * </PRE>
     *
     * @param template          database template
     * @param fallbackEmailType fallback email type when the entity does not carry one
     * @return normalized template snapshot
     */
    private EmailTemplate prepareDatabaseTemplate(EmailTemplate template, EmailType fallbackEmailType) {
        EmailTemplate snapshot = copyTemplate(template);
        EmailType resolvedEmailType = snapshot.getEmailType() != null ? snapshot.getEmailType() : fallbackEmailType;
        snapshot.setEmailType(resolvedEmailType);
        snapshot.setSubject(StringUtils.hasText(snapshot.getSubject())
                ? snapshot.getSubject().trim()
                : getDefaultSubject(resolvedEmailType));
        return snapshot;
    }

    /**
     * <PRE>
     * 1.Function name:
     * loadTemplateFromResource
     * <p>
     * 2.The outline:
     * Load a fallback template snapshot from the classpath.
     * <p>
     * 3.Function explanation:
     * - Read the raw HTML template from resources.
     * - Build a synthetic template snapshot with deterministic identity metadata.
     * <p>
     * 4.Remark:
     * This method is used when the database has no usable template content.
     *
     * </PRE>
     *
     * @param emailType    email type
     * @param templateName template name
     * @return fallback template snapshot
     * @throws BusinessException when the classpath resource cannot be read
     */
    private EmailTemplate loadTemplateFromResource(EmailType emailType, String templateName) {
        Resource resource = resourceLoader.getResource(buildTemplateResourcePath(templateName));

        if (!resource.exists()) {
            throw new BusinessException(EmailErrorCode.EMAIL_TEMPLATE_NOT_CONFIGURED);
        }

        try (InputStream inputStream = resource.getInputStream()) {
            String content = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            if (!StringUtils.hasText(content)) {
                throw new BusinessException(EmailErrorCode.EMAIL_TEMPLATE_NOT_CONFIGURED);
            }

            EmailTemplate template = new EmailTemplate();
            template.setEmailType(emailType);
            template.setTemplateId(EmailTemplateIdSupport.resolveDeterministicId(emailType));
            template.setVersion(1);
            template.setSubject(getDefaultSubject(emailType));
            template.setContent(content);
            template.setIsActive(Boolean.TRUE);
            return template;
        } catch (IOException ex) {
            throw new BusinessException(EmailErrorCode.EMAIL_TEMPLATE_NOT_CONFIGURED, ex);
        }
    }

    /**
     * <PRE>
     * 1.Function name:
     * buildTemplateResourcePath
     * <p>
     * 2.The outline:
     * Build the classpath resource location for an email template.
     * <p>
     * 3.Function explanation:
     * Normalize the template name and point it to the templates/email directory.
     * <p>
     * 4.Remark:
     * The existing HTML template files use the .html extension.
     *
     * </PRE>
     *
     * @param templateName template name
     * @return classpath resource location
     */
    private String buildTemplateResourcePath(String templateName) {
        String normalizedTemplateName = StringUtils.hasText(templateName) && templateName.endsWith(RESOURCE_TEMPLATE_SUFFIX)
                ? templateName
                : templateName + RESOURCE_TEMPLATE_SUFFIX;
        return RESOURCE_TEMPLATE_PREFIX + normalizedTemplateName;
    }

    /**
     * <PRE>
     * 1.Function name:
     * copyTemplate
     * <p>
     * 2.The outline:
     * Create a detached copy of a template snapshot.
     * <p>
     * 3.Function explanation:
     * - Copy the composite id fields when present.
     * - Copy all mutable template attributes into a new entity instance.
     * <p>
     * 4.Remark:
     * Returning copies avoids accidental mutation of cached instances.
     *
     * </PRE>
     *
     * @param template source template
     * @return detached copy
     */
    private EmailTemplate copyTemplate(EmailTemplate template) {
        EmailTemplate copy = new EmailTemplate();
        if (template.getTemplateId() != null) {
            copy.setTemplateId(template.getTemplateId());
        }
        if (template.getVersion() != null) {
            copy.setVersion(template.getVersion());
        }
        copy.setEmailType(template.getEmailType());
        copy.setSubject(template.getSubject());
        copy.setContent(template.getContent());
        copy.setIsActive(template.getIsActive());
        copy.setCreatedAt(template.getCreatedAt());
        copy.setUpdatedAt(template.getUpdatedAt());
        return copy;
    }

    /**
     * <PRE>
     * 1.Function name:
     * resolveEmailType
     * <p>
     * 2.The outline:
     * Convert a string email type into the enum value used by the service.
     * <p>
     * 3.Function explanation:
     * - Reject blank values.
     * - Parse the enum name and wrap failures in a domain exception.
     * <p>
     * 4.Remark:
     * The cache-backed path uses the enum name as the cache key.
     *
     * </PRE>
     *
     * @param emailType email type name
     * @return resolved email type
     * @throws BusinessException when the email type string is invalid
     */
    private EmailType resolveEmailType(String emailType) {
        if (!StringUtils.hasText(emailType)) {
            throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT);
        }

        try {
            return EmailType.valueOf(emailType.trim());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(EmailErrorCode.EMAIL_INVALID_INPUT, ex);
        }
    }

    /**
     * <PRE>
     * 1.Function name:
     * resolveTemplateName
     * <p>
     * 2.The outline:
     * Map an email type to its classpath template name.
     * <p>
     * 3.Function explanation:
     * Provide the canonical HTML template file name used for classpath fallback loading.
     * <p>
     * 4.Remark:
     * The mapping mirrors the current email delivery definitions.
     *
     * </PRE>
     *
     * @param emailType email type
     * @return template name
     */
    private String resolveTemplateName(EmailType emailType) {
        return switch (emailType) {
            case PROJECT_INVITE -> "project-invite";
            case SYSTEM_ANNOUNCEMENT -> "system-announcement";
            case REGISTRATION -> "registration";
            case TASK_STATUS_UPDATE -> "update-task-status";
            case TASK_ASSIGNMENT -> "task-assignment";
        };
    }

    /**
     * <PRE>
     * 1.Function name:
     * getDefaultSubject
     * <p>
     * 2.The outline:
     * Resolve fallback email subject by type.
     * <p>
     * 3.Function explanation:
     * Look up predefined subject map and use generic fallback when type is missing.
     * <p>
     * 4.Remark:
     * None
     *
     * </PRE>
     *
     * @param emailType email type
     * @return default subject
     */
    private String getDefaultSubject(EmailType emailType) {
        return DEFAULT_SUBJECTS.getOrDefault(emailType, "Notification");
    }

    /**
     * <PRE>
     * 1.Function name:
     * buildDefaultSubjects
     * <p>
     * 2.The outline:
     * Build default subject map.
     * <p>
     * 3.Function explanation:
     * Initialize subject mapping for all email types to support file-template fallback mode.
     * <p>
     * 4.Remark:
     * None
     *
     * </PRE>
     *
     * @return default subject map
     */
    private static Map<EmailType, String> buildDefaultSubjects() {
        Map<EmailType, String> subjects = new EnumMap<>(EmailType.class);
        subjects.put(EmailType.REGISTRATION, "Welcome to Task Management");
        subjects.put(EmailType.PROJECT_INVITE, "You have been added to a project");
        subjects.put(EmailType.SYSTEM_ANNOUNCEMENT, "System announcement");
        subjects.put(EmailType.TASK_ASSIGNMENT, "Task assignment notification");
        subjects.put(EmailType.TASK_STATUS_UPDATE, "Task status updated");
        return subjects;
    }
}

