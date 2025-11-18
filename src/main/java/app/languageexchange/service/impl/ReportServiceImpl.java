package app.languageexchange.service.impl;

import app.languageexchange.domain.service.ReportService;
import app.languageexchange.dto.request.ReportUserRequestDto;
import app.languageexchange.repository.jpa.ReportRepository;
import app.languageexchange.service.mapping.ReportMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportServiceImpl implements ReportService {
    private final ReportRepository reportRepository;
    private final ReportMapper reportMapper;

    @Override
    @Transactional
    public void reportUser(Long reporterId, ReportUserRequestDto req) {
        if (reporterId.equals(req.targetUserId())) {
            throw new IllegalArgumentException("Cannot report yourself");
        }
        reportRepository.save(reportMapper.toEntity(
                reporterId, req.targetUserId(), req.category(), req.reason()));
    }
}

