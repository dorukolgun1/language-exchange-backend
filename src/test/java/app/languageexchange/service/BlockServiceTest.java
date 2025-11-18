package app.languageexchange.service;

import app.languageexchange.entity.BlockEntity;
import app.languageexchange.repository.jpa.BlockRepository;
import app.languageexchange.service.impl.BlockServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BlockServiceTest {

    @Mock
    private BlockRepository blockRepository;

    @InjectMocks
    private BlockServiceImpl blockService;

    @Test
    void blockUser_WithSelf_ThrowsException() {
        assertThrows(IllegalArgumentException.class, () -> blockService.blockUser(1L, 1L));
        verify(blockRepository, never()).save(any());
    }

    @Test
    void blockUser_WhenNotBlocked_SavesEntity() {
        when(blockRepository.existsByBlockerIdAndBlockedId(1L, 2L)).thenReturn(false);

        blockService.blockUser(1L, 2L);

        verify(blockRepository).existsByBlockerIdAndBlockedId(1L, 2L);
        verify(blockRepository).save(argThat(entity ->
                entity.getBlockerId().equals(1L) && entity.getBlockedId().equals(2L)));
    }

    @Test
    void unblockUser_WhenBlockExists_RemovesEntity() {
        BlockEntity block = BlockEntity.builder()
                .id(10L)
                .blockerId(1L)
                .blockedId(2L)
                .build();
        when(blockRepository.findByBlockerIdAndBlockedId(1L, 2L)).thenReturn(Optional.of(block));

        blockService.unblockUser(1L, 2L);

        verify(blockRepository).findByBlockerIdAndBlockedId(1L, 2L);
        verify(blockRepository).delete(block);
    }

    @Test
    void unblockUser_WhenNoBlockExists_DoesNothing() {
        when(blockRepository.findByBlockerIdAndBlockedId(1L, 2L)).thenReturn(Optional.empty());

        blockService.unblockUser(1L, 2L);

        verify(blockRepository).findByBlockerIdAndBlockedId(1L, 2L);
        verify(blockRepository, never()).delete(any());
    }

    @Test
    void isBlocked_ReturnsTrue_WhenEitherDirectionBlocked() {
        when(blockRepository.existsByBlockerIdAndBlockedId(1L, 2L)).thenReturn(true);

        assertTrue(blockService.isBlocked(1L, 2L));
        verify(blockRepository).existsByBlockerIdAndBlockedId(1L, 2L);
        verify(blockRepository, never()).existsByBlockerIdAndBlockedId(2L, 1L);

        reset(blockRepository);

        when(blockRepository.existsByBlockerIdAndBlockedId(1L, 2L)).thenReturn(false);
        when(blockRepository.existsByBlockerIdAndBlockedId(2L, 1L)).thenReturn(true);

        assertTrue(blockService.isBlocked(1L, 2L));
        verify(blockRepository).existsByBlockerIdAndBlockedId(1L, 2L);
        verify(blockRepository).existsByBlockerIdAndBlockedId(2L, 1L);
    }

}


