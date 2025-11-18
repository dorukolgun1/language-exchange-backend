package app.languageexchange.service;

import app.languageexchange.domain.enums.ReportCategory;
import app.languageexchange.dto.request.ReportUserRequestDto;
import app.languageexchange.entity.ReportEntity;
import app.languageexchange.repository.jpa.ReportRepository;
import app.languageexchange.service.impl.ReportServiceImpl;
import app.languageexchange.service.mapping.ReportMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private ReportMapper reportMapper;

    @InjectMocks
    private ReportServiceImpl reportService;

    private ReportUserRequestDto validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new ReportUserRequestDto(
                2L,
                ReportCategory.HARASSMENT,
                "Harassment during chat"
        );
    }

    @Test
    void reportUser_WithSelf_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> reportService.reportUser(1L, new ReportUserRequestDto(
                1L,
                ReportCategory.SPAM,
                "Self report"
        )));
        verify(reportRepository, never()).save(any());
    }

    @Test
    void reportUser_PersistsMappedEntity() {
        ReportEntity mappedEntity = ReportEntity.builder()
                .reporterId(1L)
                .reportedUserId(2L)
                .category(ReportCategory.HARASSMENT)
                .reason("Harassment during chat")
                .build();

        when(reportMapper.toEntity(1L, 2L, ReportCategory.HARASSMENT, "Harassment during chat"))
                .thenReturn(mappedEntity);

        reportService.reportUser(1L, validRequest);

        verify(reportMapper).toEntity(1L, 2L, ReportCategory.HARASSMENT, "Harassment during chat");
        verify(reportRepository).save(argThat(entity ->
                entity.getReporterId().equals(1L) &&
                entity.getReportedUserId().equals(2L) &&
                entity.getCategory() == ReportCategory.HARASSMENT &&
                "Harassment during chat".equals(entity.getReason())));
    }
}


