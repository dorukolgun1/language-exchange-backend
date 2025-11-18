package app.languageexchange.domain.service;

import app.languageexchange.dto.request.ReportUserRequestDto;

public interface ReportService {
    
    void reportUser(Long reporterId, ReportUserRequestDto req);
}

