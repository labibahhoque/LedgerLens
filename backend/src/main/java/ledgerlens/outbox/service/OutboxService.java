
package ledgerlens.outbox.service;

import com.fasterxml.jackson.databind.JsonNode;

import ledgerlens.outbox.entity.OutboxEvent;
import ledgerlens.outbox.entity.OutboxStatus;
import ledgerlens.outbox.repository.OutboxEventRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OutboxService {

    private static final int MAX_RETRIES = 5;
    private static final int BATCH_SIZE = 10;

    private final OutboxEventRepository repository;

    public OutboxService(OutboxEventRepository repository) {
        this.repository = repository;
    }

    // Create an event inside the caller's database transaction.
    @Transactional(propagation =
            org.springframework.transaction.annotation.Propagation.MANDATORY)
    public OutboxEvent createEvent(
            String eventType,
            String aggregateType,
            Long aggregateId,
            JsonNode payload
    ) {

        OutboxEvent event = new OutboxEvent();

        event.setEventType(eventType);
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setPayload(payload);

        event.setStatus(OutboxStatus.PENDING);
        event.setRetryCount(0);
        event.setNextAttemptAt(LocalDateTime.now());

        return repository.save(event);
    }

    // Claim a batch of ready events.
    @Transactional
    public List<OutboxEvent> claimReadyEvents() {

        List<OutboxEvent> events =
                repository.findReadyEvents(
                        OutboxStatus.PENDING,
                        LocalDateTime.now(),
                        PageRequest.of(0, BATCH_SIZE)
                );

        for (OutboxEvent event : events) {
            event.setStatus(OutboxStatus.PROCESSING);
        }

        return repository.saveAll(events);
    }

    // Mark an event as successfully processed.
    @Transactional
    public void markProcessed(Long eventId) {

        OutboxEvent event = repository.findById(eventId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Outbox event not found: " + eventId
                        )
                );

        if (event.getStatus() != OutboxStatus.PROCESSING) {
            throw new IllegalStateException(
                    "Event is not in PROCESSING state"
            );
        }

        event.setStatus(OutboxStatus.PROCESSED);
        event.setProcessedAt(LocalDateTime.now());
        event.setFailureReason(null);

        repository.save(event);
    }

    // Record a failure and schedule another attempt.
    @Transactional
    public void markFailed(Long eventId, Exception exception) {

        OutboxEvent event = repository.findById(eventId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Outbox event not found: " + eventId
                        )
                );

        if (event.getStatus() != OutboxStatus.PROCESSING) {
            throw new IllegalStateException(
                    "Event is not in PROCESSING state"
            );
        }

        int retryCount = event.getRetryCount() + 1;

        event.setRetryCount(retryCount);

        String reason = exception.getMessage();

        if (reason == null || reason.isBlank()) {
            reason = exception.getClass().getSimpleName();
        }

        if (reason.length() > 2000) {
            reason = reason.substring(0, 2000);
        }

        event.setFailureReason(reason);

        if (retryCount >= MAX_RETRIES) {

            event.setStatus(OutboxStatus.DEAD_LETTER);

        } else {

            event.setStatus(OutboxStatus.PENDING);

            // Exponential backoff: 2, 4, 8, 16 seconds.
            long delaySeconds = Math.min(
                    300,
                    1L << retryCount
            );

            event.setNextAttemptAt(
                    LocalDateTime.now().plusSeconds(delaySeconds)
            );
        }

        repository.save(event);
    }
}
