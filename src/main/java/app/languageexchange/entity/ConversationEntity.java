package app.languageexchange.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "conversations")
@Getter @Setter
public class ConversationEntity {
    
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_a_id")
    private Long userAId;
    
    @Column(name = "user_b_id")
    private Long userBId;

    @Column(name = "created_at")
    private Instant createdAt = Instant.now();

    @Transient
    public Long otherOf(Long myId) {
        if (myId == null) return null;
        return myId.equals(userAId) ? userBId : userAId;
    }
}
