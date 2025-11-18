package app.languageexchange.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Entity
@Getter @Setter
@Table(name = "messages")
public class MessageEntity {
    
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conversation_id")
    private Long conversationId;
    
    @Column(name = "sender_id")
    private Long senderId;

    @Column(name = "content", length = 4000)
    private String text;

    @Column(name = "sent_at")
    private Instant createdAt = Instant.now();
}
