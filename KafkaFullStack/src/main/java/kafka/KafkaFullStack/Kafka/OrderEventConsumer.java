
package kafka.KafkaFullStack.Kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import kafka.KafkaFullStack.Service.OrderIndexService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventConsumer {

    private final ObjectMapper objectMapper;
    private final OrderIndexService orderIndexService;

    @KafkaListener(
            topics = "order-events",
            groupId = "order-events-consumer-group"
    )
    public void consume(String message) {

        try {
            OrderCreatedEvent event =
                    objectMapper.readValue(
                            message,
                            OrderCreatedEvent.class
                    );

            log.info("Received order event: {}", event.orderId());

            // Index the order in OpenSearch
            orderIndexService.indexOrder(event);

            log.info(
                    "Successfully processed order: {}",
                    event.orderId()
            );

        } catch (Exception e) {
            log.error("Failed to process order event: {}", message, e);

            // Let Spring Kafka handle the failed message
            throw new RuntimeException(
                    "Order event processing failed",
                    e
            );
        }
    }
}
