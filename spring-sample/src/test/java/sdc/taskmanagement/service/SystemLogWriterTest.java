package sdc.taskmanagement.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.dto.systemlog.SystemLogWriteRequest;
import sdc.taskmanagement.entity.SystemLog;
import sdc.taskmanagement.enums.CommonErrorCode;
import sdc.taskmanagement.repository.SystemLogRepository;
import sdc.taskmanagement.service.impl.SystemLogWriter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SystemLogWriterTest {

    @Mock
    private SystemLogRepository systemLogRepository;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private SystemLogWriter systemLogWriter;

    @Test
    void save_shouldPersistWhenPayloadIsValid() throws Exception {
        SystemLogWriteRequest request = new SystemLogWriteRequest(
                null,
                "ACTION",
                "PROJECT",
                UUID.randomUUID(),
                Map.of("a", "1"),
                Map.of("b", "2"),
                "description",
                true,
                true
        );
        when(objectMapper.writeValueAsString(Map.of("a", "1"))).thenReturn("{\"a\":\"1\"}");
        when(objectMapper.writeValueAsString(Map.of("b", "2"))).thenReturn("{\"b\":\"2\"}");

        systemLogWriter.save(request);

        ArgumentCaptor<SystemLog> captor = ArgumentCaptor.forClass(SystemLog.class);
        verify(systemLogRepository).save(captor.capture());
        SystemLog saved = captor.getValue();
        assertThat(saved.getActionType()).isEqualTo("ACTION");
        assertThat(saved.getEntityType()).isEqualTo("PROJECT");
        assertThat(saved.getOldData()).isEqualTo("{\"a\":\"1\"}");
        assertThat(saved.getNewData()).isEqualTo("{\"b\":\"2\"}");
    }

    @Test
    void save_shouldWriteNullSnapshotsWhenMapIsEmptyAndNullWhenEmptyEnabled() {
        SystemLogWriteRequest request = new SystemLogWriteRequest(
                null,
                "ACTION",
                "TASK",
                UUID.randomUUID(),
                Map.of(),
                Map.of(),
                "description",
                true,
                true
        );

        systemLogWriter.save(request);

        ArgumentCaptor<SystemLog> captor = ArgumentCaptor.forClass(SystemLog.class);
        verify(systemLogRepository).save(captor.capture());
        SystemLog saved = captor.getValue();
        assertThat(saved.getOldData()).isNull();
        assertThat(saved.getNewData()).isNull();
    }

    @Test
    void save_shouldThrowBusinessExceptionWhenSerializationFailsInStrictMode() throws Exception {
        SystemLogWriteRequest request = new SystemLogWriteRequest(
                null,
                "ACTION",
                "TASK",
                UUID.randomUUID(),
                Map.of("x", "y"),
                null,
                "description",
                false,
                true
        );
        when(objectMapper.writeValueAsString(Map.of("x", "y"))).thenThrow(new JsonProcessingException("boom") {
        });

        assertThatThrownBy(() -> systemLogWriter.save(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_ERROR);
                    assertThat(businessException.getCause()).isInstanceOf(JsonProcessingException.class);
                });
    }

    @Test
    void save_shouldUseNullSnapshotWhenSerializationFailsInLenientMode() throws Exception {
        SystemLogWriteRequest request = new SystemLogWriteRequest(
                null,
                "ACTION",
                "TASK",
                UUID.randomUUID(),
                Map.of("x", "y"),
                null,
                "description",
                false,
                false
        );
        when(objectMapper.writeValueAsString(Map.of("x", "y"))).thenThrow(new JsonProcessingException("boom") {
        });

        systemLogWriter.save(request);

        ArgumentCaptor<SystemLog> captor = ArgumentCaptor.forClass(SystemLog.class);
        verify(systemLogRepository).save(captor.capture());
        assertThat(captor.getValue().getOldData()).isNull();
    }

    @Test
    void save_shouldThrowBusinessExceptionWhenRepositoryFails() {
        SystemLogWriteRequest request = new SystemLogWriteRequest(
                null,
                "ACTION",
                "TASK",
                UUID.randomUUID(),
                null,
                null,
                "description",
                false,
                true
        );
        when(systemLogRepository.save(any(SystemLog.class))).thenThrow(new RuntimeException("db down"));

        assertThatThrownBy(() -> systemLogWriter.save(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_ERROR);
                    assertThat(businessException.getCause()).isInstanceOf(RuntimeException.class);
                });

        verify(systemLogRepository, times(3)).save(any(SystemLog.class));
        }

        @Test
        void save_shouldRetryAndEventuallyPersistWhenRepositoryRecovers() {
        SystemLogWriteRequest request = new SystemLogWriteRequest(
            null,
            "ACTION",
            "TASK",
            UUID.randomUUID(),
            null,
            null,
            "description",
            false,
            true
        );
        when(systemLogRepository.save(any(SystemLog.class)))
            .thenThrow(new RuntimeException("db down 1"))
            .thenThrow(new RuntimeException("db down 2"))
            .thenAnswer(invocation -> invocation.getArgument(0));

        systemLogWriter.save(request);

        verify(systemLogRepository, times(3)).save(any(SystemLog.class));
    }

    @Test
    void save_shouldPropagateBusinessExceptionWithoutRetry() {
        SystemLogWriteRequest request = new SystemLogWriteRequest(
                null,
                "ACTION",
                "TASK",
                UUID.randomUUID(),
                null,
                null,
                "description",
                false,
                true
        );
        BusinessException businessException = new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        when(systemLogRepository.save(any(SystemLog.class))).thenThrow(businessException);

        assertThatThrownBy(() -> systemLogWriter.save(request))
                .isSameAs(businessException);

        verify(systemLogRepository, times(1)).save(any(SystemLog.class));
    }

    @Test
    void save_shouldThrowBusinessExceptionWhenRetrySleepIsInterrupted() {
        SystemLogWriteRequest request = new SystemLogWriteRequest(
                null,
                "ACTION",
                "TASK",
                UUID.randomUUID(),
                null,
                null,
                "description",
                false,
                true
        );
        when(systemLogRepository.save(any(SystemLog.class))).thenThrow(new RuntimeException("db down"));

        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> systemLogWriter.save(request))
                    .isInstanceOf(BusinessException.class)
                    .satisfies(ex -> {
                        BusinessException businessException = (BusinessException) ex;
                        assertThat(businessException.getErrorCode()).isEqualTo(CommonErrorCode.INTERNAL_ERROR);
                        assertThat(businessException.getCause()).isInstanceOf(InterruptedException.class);
                    });

            verify(systemLogRepository, times(1)).save(any(SystemLog.class));
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }
    }
}

