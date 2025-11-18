package app.languageexchange.service.impl;

import app.languageexchange.domain.service.BlockService;
import app.languageexchange.entity.BlockEntity;
import app.languageexchange.repository.jpa.BlockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@RequiredArgsConstructor
public class BlockServiceImpl implements BlockService {
    
    private final BlockRepository blockRepository;
    @Override
    @Transactional
    public void blockUser(Long blockerId, Long blockedId) {
        if (blockerId.equals(blockedId)) {
            throw new IllegalArgumentException("Cannot block yourself");
        }
        if (blockRepository.existsByBlockerIdAndBlockedId(blockerId, blockedId)) {
            return;
        }
        blockRepository.save(BlockEntity.builder()
                .blockerId(blockerId)
                .blockedId(blockedId)
                .build());
    }
    @Override
    @Transactional
    public void unblockUser(Long blockerId, Long blockedId) {
        blockRepository.findByBlockerIdAndBlockedId(blockerId, blockedId)
                .ifPresent(blockRepository::delete);
    }
    @Override
    public boolean isBlocked(Long blockerId, Long blockedId) {
        return blockRepository.existsByBlockerIdAndBlockedId(blockerId, blockedId) ||
               blockRepository.existsByBlockerIdAndBlockedId(blockedId, blockerId);
    }
}

