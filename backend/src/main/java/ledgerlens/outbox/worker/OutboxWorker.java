
package ledgerlens.outbox.worker;

import ledgerlens.outbox.entity.OutboxEvent;
import ledgerlens.outbox.service.OutboxService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OutboxWorker {

    private static final Logger log =
            LoggerFactory.getLogger(OutboxWorker.class);

    private final OutboxService outboxService;
    private final ObjectProvider<OutboxEventProcessor> processorProvider;

    public OutboxWorker(
            OutboxService outboxService,
            ObjectProvider<OutboxEventProcessor> processorProvider
    ) {
        this.outboxService = outboxService;
        this.processorProvider = processorProvider;
    }

    // Runs periodically.
    @Scheduled(fixedDelayString =
            "${outbox.worker.fixed-delay-ms:5000}")
    public void processPendingEvents() {

        List<OutboxEvent> events =
                outboxService.claimReadyEvents();

        for (OutboxEvent event : events) {
            processSingleEvent(event);
        }
    }

    private void processSingleEvent(OutboxEvent event) {

        try {

            OutboxEventProcessor processor =
                    processorProvider.getIfAvailable();

            if (processor == null) {
                throw new IllegalStateException(
                        "No OutboxEventProcessor implementation configured"
                );
            }

            processor.process(event);

            outboxService.markProcessed(event.getId());

            log.info(
                    "Outbox event {} processed successfully",
                    event.getId()
            );

        } catch (Exception exception) {

            log.error(
                    "Failed to process outbox event {}",
                    event.getId(),
                    exception
            );

            outboxService.markFailed(
                    event.getId(),
                    exception
            );
        }
    }
}
