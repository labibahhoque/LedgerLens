
package ledgerlens.outbox.worker;

import ledgerlens.outbox.entity.OutboxEvent;

public interface OutboxEventProcessor {

    void process(OutboxEvent event);
}
