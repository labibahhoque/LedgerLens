
package ledgerlens.outbox.repository;

import ledgerlens.outbox.entity.OutboxEvent;
import ledgerlens.outbox.entity.OutboxStatus;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.QueryHints;

import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(
        @QueryHint(
            name = "jakarta.persistence.lock.timeout",
            value = "-2"
        )
    )
    @Query("""
        SELECT e
        FROM OutboxEvent e
        WHERE e.status = :status
          AND e.nextAttemptAt <= :now
        ORDER BY e.createdAt ASC
    """)
    List<OutboxEvent> findReadyEvents(
            @Param("status") OutboxStatus status,
            @Param("now") LocalDateTime now,
            Pageable pageable
    );
}
