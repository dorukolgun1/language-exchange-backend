package app.languageexchange.service.mapping;

import app.languageexchange.domain.enums.ReportCategory;
import app.languageexchange.entity.ReportEntity;
import org.springframework.stereotype.Component;

@Component
public class ReportMapper {
    public ReportEntity toEntity(Long reporterId, Long reportedUserId, ReportCategory category, String reason) {
        return ReportEntity.builder()
                .reporterId(reporterId)
                .reportedUserId(reportedUserId)
                .category(category)
                .reason(reason)
                .build();
    }
}

