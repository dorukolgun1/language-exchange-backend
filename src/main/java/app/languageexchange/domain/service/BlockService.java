package app.languageexchange.domain.service;

public interface BlockService {
    
    void blockUser(Long blockerId, Long blockedId);
    
    void unblockUser(Long blockerId, Long blockedId);
    
    boolean isBlocked(Long blockerId, Long blockedId);
}

