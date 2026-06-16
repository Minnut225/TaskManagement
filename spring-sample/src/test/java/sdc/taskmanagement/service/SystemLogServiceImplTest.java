package sdc.taskmanagement.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.common.response.metadata.RequestPagination;
import sdc.taskmanagement.common.response.metadata.Sort;
import sdc.taskmanagement.dto.systemlog.SearchSystemLogsData;
import sdc.taskmanagement.dto.systemlog.SearchSystemLogsRequest;
import sdc.taskmanagement.entity.SystemLog;
import sdc.taskmanagement.entity.User;
import sdc.taskmanagement.enums.EntityType;
import sdc.taskmanagement.enums.SystemLogErrorCode;
import sdc.taskmanagement.repository.SystemLogRepository;
import sdc.taskmanagement.service.impl.SystemLogServiceImpl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemLogServiceImplTest {

    @Mock
    private SystemLogRepository systemLogRepository;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private SystemLogServiceImpl systemLogService;

    @Captor
    private ArgumentCaptor<Specification<SystemLog>> specificationCaptor;

    @Captor
    private ArgumentCaptor<Pageable> pageableCaptor;

    @Test
    void getSystemLogs_shouldMapDataAndPagination() {
        User actor = new User();
        actor.setId(UUID.randomUUID());

        SystemLog log = new SystemLog();
        log.setId(UUID.randomUUID());
        log.setActor(actor);
        log.setActionType("UPDATE");
        log.setEntityType("TASK");
        log.setEntityId(UUID.randomUUID());
        log.setOldData("{\"status\":\"NEW\"}");
        log.setNewData("{\"status\":\"DONE\"}");
        log.setDescription("Task status updated");
        log.setCreatedAt(OffsetDateTime.parse("2026-04-10T10:00:00Z"));

        SearchSystemLogsRequest request = new SearchSystemLogsRequest(
                "task",
                null,
                new RequestPagination(1, 5),
                new Sort("createdAt", "DESC")
        );

        Page<SystemLog> page = new PageImpl<>(List.of(log), PageRequest.of(0, 5), 1);
        when(systemLogRepository.findAll(org.mockito.ArgumentMatchers.<Specification<SystemLog>>any(), eq(PageRequest.of(0, 5, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")))))
                .thenReturn(page);

        SearchSystemLogsData result = systemLogService.getSystemLogs(request);

        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).actorId()).isEqualTo(actor.getId());
        assertThat(result.items().get(0).oldValue()).containsEntry("status", "NEW");
        assertThat(result.items().get(0).newValue()).containsEntry("status", "DONE");
        assertThat(result.pagination().page()).isEqualTo(1);
        assertThat(result.pagination().pageSize()).isEqualTo(5);
        assertThat(result.pagination().total()).isEqualTo(1);
    }

    @Test
    void getSystemLogs_shouldNormalizeNullRequestAndMapFallbackValues() {
        SystemLog log = new SystemLog();
        log.setId(UUID.randomUUID());
        log.setActionType("CREATE");
        log.setEntityType("PROJECT");
        log.setEntityId(UUID.randomUUID());
        log.setOldData(" ");
        log.setNewData("{invalid-json");
        log.setDescription("Project created");
        log.setCreatedAt(OffsetDateTime.parse("2026-04-10T10:00:00Z"));

        Page<SystemLog> page = new PageImpl<>(
                List.of(log),
                PageRequest.of(0, 10, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")),
                1
        );

        when(systemLogRepository.findAll(org.mockito.ArgumentMatchers.<Specification<SystemLog>>any(), any(Pageable.class)))
                .thenReturn(page);

        SearchSystemLogsData result = systemLogService.getSystemLogs(null);

        verify(systemLogRepository).findAll(specificationCaptor.capture(), pageableCaptor.capture());

        CriteriaFixtures fixtures = new CriteriaFixtures();
        assertThatCode(() -> specificationCaptor.getValue().toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort()).isEqualTo(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));

        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).actorId()).isNull();
        assertThat(result.items().get(0).oldValue()).isEmpty();
        assertThat(result.items().get(0).newValue()).isEmpty();
        assertThat(result.pagination().page()).isEqualTo(1);
        assertThat(result.pagination().pageSize()).isEqualTo(10);
        assertThat(result.pagination().total()).isEqualTo(1);
    }

    @Test
    void getSystemLogs_shouldUseDefaultSortWhenSortByIsBlank() {
        SearchSystemLogsRequest request = new SearchSystemLogsRequest(
                null,
                new SearchSystemLogsRequest.Filter(
                        null,
                        null,
                        null
                ),
                new RequestPagination(3, 4),
                new Sort("   ", "ASC")
        );

        Page<SystemLog> page = new PageImpl<>(
                List.<SystemLog>of(),
                PageRequest.of(2, 4, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt")),
                0
        );

        when(systemLogRepository.findAll(org.mockito.ArgumentMatchers.<Specification<SystemLog>>any(), any(Pageable.class)))
                .thenReturn(page);

        SearchSystemLogsData result = systemLogService.getSystemLogs(request);

        verify(systemLogRepository).findAll(specificationCaptor.capture(), pageableCaptor.capture());

        CriteriaFixtures fixtures = new CriteriaFixtures();
        assertThatCode(() -> specificationCaptor.getValue().toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(4);
        assertThat(pageable.getSort()).isEqualTo(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        assertThat(result.items()).isEmpty();
        assertThat(result.pagination().page()).isEqualTo(3);
        assertThat(result.pagination().pageSize()).isEqualTo(4);
        assertThat(result.pagination().total()).isZero();
    }

    @Test
    void getSystemLogs_shouldApplyKeywordEntityTypeAndDateRangeFilters() {
        OffsetDateTime createdFrom = OffsetDateTime.parse("2026-04-09T08:00:00Z");
        OffsetDateTime createdTo = OffsetDateTime.parse("2026-04-10T08:00:00Z");
        SearchSystemLogsRequest request = new SearchSystemLogsRequest(
                "  TASK  ",
                new SearchSystemLogsRequest.Filter(
                        EntityType.PROJECT,
                        createdFrom,
                        createdTo
                ),
                new RequestPagination(2, 3),
                new Sort("actionType", "ASC")
        );

        Page<SystemLog> page = new PageImpl<>(
                List.<SystemLog>of(),
                PageRequest.of(1, 3, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "actionType")),
                0
        );

        when(systemLogRepository.findAll(org.mockito.ArgumentMatchers.<Specification<SystemLog>>any(), any(Pageable.class)))
                .thenReturn(page);

        SearchSystemLogsData result = systemLogService.getSystemLogs(request);

        verify(systemLogRepository).findAll(specificationCaptor.capture(), pageableCaptor.capture());

        Specification<SystemLog> specification = specificationCaptor.getValue();
        CriteriaFixtures fixtures = new CriteriaFixtures();

        assertThatCode(() -> specification.toPredicate(fixtures.root, fixtures.query, fixtures.criteriaBuilder))
                .doesNotThrowAnyException();

        verify(fixtures.root).get("actionType");
        verify(fixtures.root, times(2)).get("entityType");
        verify(fixtures.root).get("description");
        verify(fixtures.root, times(2)).get("createdAt");

        Pageable pageable = pageableCaptor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(3);
        assertThat(pageable.getSort()).isEqualTo(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.ASC, "actionType"));
        assertThat(result.items()).isEmpty();
        assertThat(result.pagination().page()).isEqualTo(2);
        assertThat(result.pagination().pageSize()).isEqualTo(3);
        assertThat(result.pagination().total()).isZero();
    }

    @Test
    void getSystemLogs_shouldThrowWhenDateRangeInvalid() {
        SearchSystemLogsRequest request = new SearchSystemLogsRequest(
                null,
                new SearchSystemLogsRequest.Filter(
                        EntityType.PROJECT,
                        OffsetDateTime.parse("2026-04-11T00:00:00Z"),
                        OffsetDateTime.parse("2026-04-10T00:00:00Z")
                ),
                null,
                null
        );

        assertThatThrownBy(() -> systemLogService.getSystemLogs(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(SystemLogErrorCode.SYSTEM_LOG_INVALID_DATE_RANGE);
                });
    }

    @Test
    void getSystemLogs_shouldThrowWhenSortByInvalid() {
        SearchSystemLogsRequest request = new SearchSystemLogsRequest(
                null,
                null,
                null,
                new Sort("unsupported", "DESC")
        );

        assertThatThrownBy(() -> systemLogService.getSystemLogs(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(SystemLogErrorCode.SYSTEM_LOG_INVALID_INPUT);
                });
    }

        private static final class CriteriaFixtures {
                private final CriteriaBuilder criteriaBuilder = mockCriteriaBuilder();
                private final CriteriaQuery<SystemLog> query = mockCriteriaQuery();
                private final Root<SystemLog> root = mockRoot();
        }

        @SuppressWarnings("unchecked")
        private static CriteriaBuilder mockCriteriaBuilder() {
                return org.mockito.Mockito.mock(CriteriaBuilder.class);
        }

        @SuppressWarnings("unchecked")
        private static CriteriaQuery<SystemLog> mockCriteriaQuery() {
                return org.mockito.Mockito.mock(CriteriaQuery.class);
        }

        @SuppressWarnings("unchecked")
        private static Root<SystemLog> mockRoot() {
                return org.mockito.Mockito.mock(Root.class);
        }
}

