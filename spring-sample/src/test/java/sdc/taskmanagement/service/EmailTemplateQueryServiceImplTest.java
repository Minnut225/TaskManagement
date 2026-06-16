package sdc.taskmanagement.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.ResponsePagination;
import sdc.taskmanagement.dto.template.EmailTemplateSearchData;
import sdc.taskmanagement.dto.template.EmailTemplateSearchRequest;
import sdc.taskmanagement.entity.EmailTemplate;
import sdc.taskmanagement.enums.EmailErrorCode;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.model.EmailTemplateMapper;
import sdc.taskmanagement.model.EmailTemplateSpecificationBuilder;
import sdc.taskmanagement.model.EmailTemplateValidator;
import sdc.taskmanagement.repository.EmailTemplateRepository;
import sdc.taskmanagement.service.impl.EmailTemplateQueryServiceImpl;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmailTemplateQueryServiceImplTest {

    @Mock
    private EmailTemplateRepository emailTemplateRepository;

    @Mock
    private EmailTemplateMapper emailTemplateMapper;

    @Mock
    private EmailTemplateSpecificationBuilder specificationBuilder;

    @Mock
    private EmailTemplateValidator emailTemplateValidator;

    @InjectMocks
    private EmailTemplateQueryServiceImpl emailTemplateQueryService;

    @Test
    void searchEmailTemplates_shouldUseDefaultPaginationAndSortWhenRequestIsNull() {
        EmailTemplate template = buildTemplate(UUID.fromString("11111111-1111-1111-1111-111111111111"), 1, EmailType.REGISTRATION);
        EmailTemplateSearchData.Item item = new EmailTemplateSearchData.Item(
                template.getTemplateId(),
                template.getVersion(),
                template.getEmailType(),
                template.getSubject(),
                template.getContent(),
                template.getIsActive(),
                template.getCreatedAt(),
                template.getUpdatedAt()
        );
        Page<EmailTemplate> page = new PageImpl<>(List.of(template), PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")), 1);
        Specification<EmailTemplate> specification = mockSpecification();

        when(specificationBuilder.buildSpecification(any(EmailTemplateSearchRequest.class))).thenReturn(specification);
        when(emailTemplateRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(emailTemplateMapper.mapSearchItem(template)).thenReturn(item);

        EmailTemplateSearchData result = emailTemplateQueryService.searchEmailTemplates(null);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(emailTemplateRepository).findAll(any(Specification.class), pageableCaptor.capture());
        verify(emailTemplateValidator).validateSearchRequest(new EmailTemplateSearchRequest(null, null, null, null));

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isZero();
        assertThat(captured.getPageSize()).isEqualTo(10);
        assertThat(captured.getSort().getOrderFor("createdAt")).isNotNull();
        assertThat(captured.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(result.items()).containsExactly(item);
        assertThat(result.pagination()).usingRecursiveComparison().isEqualTo(new ResponsePagination(1, 10, 1, 1, false));
    }

    @Test
    void searchEmailTemplates_shouldUseDefaultSortWhenSortByIsBlank() {
        EmailTemplate template = buildTemplate(UUID.fromString("33333333-3333-3333-3333-333333333333"), 3, EmailType.PROJECT_INVITE);
        EmailTemplateSearchData.Item item = new EmailTemplateSearchData.Item(
                template.getTemplateId(),
                template.getVersion(),
                template.getEmailType(),
                template.getSubject(),
                template.getContent(),
                template.getIsActive(),
                template.getCreatedAt(),
                template.getUpdatedAt()
        );
        EmailTemplateSearchRequest request = new EmailTemplateSearchRequest(
                null,
                null,
                new RequestPagination(1, 10),
                new sdc.taskmanagement.common.response.metadata.Sort("   ", "ASC")
        );
        Page<EmailTemplate> page = new PageImpl<>(List.of(template), PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt")), 1);
        Specification<EmailTemplate> specification = mockSpecification();

        when(specificationBuilder.buildSpecification(request)).thenReturn(specification);
        when(emailTemplateRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(emailTemplateMapper.mapSearchItem(template)).thenReturn(item);

        EmailTemplateSearchData result = emailTemplateQueryService.searchEmailTemplates(request);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(emailTemplateRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isZero();
        assertThat(captured.getPageSize()).isEqualTo(10);
        assertThat(captured.getSort().getOrderFor("createdAt")).isNotNull();
        assertThat(captured.getSort().getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(result.items()).containsExactly(item);
        assertThat(result.pagination()).usingRecursiveComparison().isEqualTo(new ResponsePagination(1, 10, 1, 1, false));
    }

    @Test
    void searchEmailTemplates_shouldMapVersionSortToEmbeddedIdPath() {
        EmailTemplate template = buildTemplate(UUID.fromString("22222222-2222-2222-2222-222222222222"), 2, EmailType.SYSTEM_ANNOUNCEMENT);
        EmailTemplateSearchData.Item item = new EmailTemplateSearchData.Item(
                template.getTemplateId(),
                template.getVersion(),
                template.getEmailType(),
                template.getSubject(),
                template.getContent(),
                template.getIsActive(),
                template.getCreatedAt(),
                template.getUpdatedAt()
        );
        EmailTemplateSearchRequest request = new EmailTemplateSearchRequest(
                null,
                null,
                new RequestPagination(1, 25),
                new sdc.taskmanagement.common.response.metadata.Sort("version", "ASC")
        );
        Page<EmailTemplate> page = new PageImpl<>(List.of(template), PageRequest.of(0, 25, Sort.by(Sort.Direction.ASC, "id.version")), 1);
        Specification<EmailTemplate> specification = mockSpecification();

        when(specificationBuilder.buildSpecification(request)).thenReturn(specification);
        when(emailTemplateRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(emailTemplateMapper.mapSearchItem(template)).thenReturn(item);

        EmailTemplateSearchData result = emailTemplateQueryService.searchEmailTemplates(request);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(emailTemplateRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getSort().getOrderFor("id.version")).isNotNull();
        assertThat(captured.getSort().getOrderFor("id.version").getDirection()).isEqualTo(Sort.Direction.ASC);
        assertThat(result.items()).containsExactly(item);
    }

    @Test
    void searchEmailTemplates_shouldMapNonVersionSortToSameField() {
        EmailTemplate template = buildTemplate(UUID.fromString("44444444-4444-4444-4444-444444444444"), 4, EmailType.SYSTEM_ANNOUNCEMENT);
        EmailTemplateSearchData.Item item = new EmailTemplateSearchData.Item(
                template.getTemplateId(),
                template.getVersion(),
                template.getEmailType(),
                template.getSubject(),
                template.getContent(),
                template.getIsActive(),
                template.getCreatedAt(),
                template.getUpdatedAt()
        );
        EmailTemplateSearchRequest request = new EmailTemplateSearchRequest(
                null,
                null,
                new RequestPagination(1, 25),
                new sdc.taskmanagement.common.response.metadata.Sort("emailType", "DESC")
        );
        Page<EmailTemplate> page = new PageImpl<>(List.of(template), PageRequest.of(0, 25, Sort.by(Sort.Direction.DESC, "emailType")), 1);
        Specification<EmailTemplate> specification = mockSpecification();

        when(specificationBuilder.buildSpecification(request)).thenReturn(specification);
        when(emailTemplateRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(page);
        when(emailTemplateMapper.mapSearchItem(template)).thenReturn(item);

        EmailTemplateSearchData result = emailTemplateQueryService.searchEmailTemplates(request);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(emailTemplateRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getSort().getOrderFor("emailType")).isNotNull();
        assertThat(captured.getSort().getOrderFor("emailType").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(result.items()).containsExactly(item);
    }

    @Test
    void searchEmailTemplates_shouldThrowWhenSortByIsInvalid() {
        EmailTemplateSearchRequest request = new EmailTemplateSearchRequest(
                null,
                null,
                new RequestPagination(1, 10),
                new sdc.taskmanagement.common.response.metadata.Sort("invalidField", "DESC")
        );

        assertThatThrownBy(() -> emailTemplateQueryService.searchEmailTemplates(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(EmailErrorCode.EMAIL_INVALID_INPUT));

        verifyNoInteractions(emailTemplateRepository);
    }

    private EmailTemplate buildTemplate(UUID templateId, int version, EmailType emailType) {
        EmailTemplate template = new EmailTemplate();
        template.setTemplateId(templateId);
        template.setVersion(version);
        template.setEmailType(emailType);
        template.setSubject("Template subject");
        template.setContent("<p>Template content</p>");
        template.setIsActive(Boolean.TRUE);
        template.setCreatedAt(OffsetDateTime.parse("2026-04-21T08:00:00Z"));
        template.setUpdatedAt(OffsetDateTime.parse("2026-04-22T09:00:00Z"));
        return template;
    }

    @SuppressWarnings("unchecked")
    private static Specification<EmailTemplate> mockSpecification() {
        return org.mockito.Mockito.mock(Specification.class);
    }
}