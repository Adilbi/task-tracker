package tasktracker.epic;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "epics")
@Getter
@Setter
@NoArgsConstructor
public class Epic {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Setter(lombok.AccessLevel.NONE)
    private Long id;
    private Long ownerId;
    private String title;
    private String description;
    @Enumerated(EnumType.STRING)
    private EpicColor color;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = createdAt;
}
