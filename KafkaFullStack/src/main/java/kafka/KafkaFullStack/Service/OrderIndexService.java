package kafka.KafkaFullStack.Service;

import kafka.KafkaFullStack.Kafka.OrderCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.core.IndexResponse;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.opensearch.client.opensearch._types.FieldValue;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.SearchResponse;

import java.io.IOException;
import java.util.*;


@Component
@RequiredArgsConstructor
@Slf4j
public class OrderIndexService implements CommandLineRunner {

    private final OpenSearchClient openSearchClient;

    @Override
    public void run(String... args) throws Exception {

        boolean exists = openSearchClient.indices()
                .exists(e -> e.index("orders"))
                .value();

        if (!exists) {

            openSearchClient.indices().create(c -> c
                    .index("orders")
                    .mappings(m -> m
                            .properties("eventId", p -> p.keyword(k -> k))
                            .properties("orderId", p -> p.keyword(k -> k))
                            .properties("status", p -> p.keyword(k -> k))
                            .properties("truckId", p -> p.keyword(k -> k))
                            .properties("creationDate", p -> p
                                    .date(d -> d.format("epoch_millis")))
                            .properties("items", p -> p.keyword(k -> k))
                            .properties("srcLat", p -> p.double_(d -> d))
                            .properties("srcLon", p -> p.double_(d -> d))
                            .properties("desLat", p -> p.double_(d -> d))
                            .properties("desLon", p -> p.double_(d -> d))
                    )
            );

            log.info("Created OpenSearch index: orders");

        } else {
            log.info("OpenSearch index already exists: orders");
        }
    }


    public void indexOrder(OrderCreatedEvent event) throws IOException {

        Map<String, Object> document = new HashMap<>();

        document.put("eventId", event.eventId());
        document.put("orderId", event.orderId());
        document.put("status", event.status());
        document.put("truckId", event.truckId());
        document.put("creationDate", event.creationDate());
        document.put("items", event.items());

        document.put("srcLat", event.srcLat());
        document.put("srcLon", event.srcLon());
        document.put("desLat", event.desLat());
        document.put("desLon", event.desLon());

        IndexResponse response = openSearchClient.index(i -> i
                .index("orders")
                .id(event.orderId())
                .document(document)
        );

        log.info("Order indexed successfully. Order ID: "
                + event.orderId()
                + ", Result: "
                + response.result());
    }

    public List<Map<String, Object>> searchOrders(
            String orderId,
            String status,
            String truckId
    ) throws IOException {

        // Store all search conditions here
        List<Query> filters = new ArrayList<>();

        // Filter by order ID
        if (orderId != null && !orderId.isBlank()) {
            filters.add(Query.of(q -> q
                    .term(t -> t
                            .field("orderId")
                            .value(FieldValue.of(orderId))
                    )
            ));
        }

        // Filter by order status
        if (status != null && !status.isBlank()) {
            filters.add(Query.of(q -> q
                    .term(t -> t
                            .field("status")
                            .value(FieldValue.of(status))
                    )
            ));
        }

        // Filter by truck ID
        if (truckId != null && !truckId.isBlank()) {
            filters.add(Query.of(q -> q
                    .term(t -> t
                            .field("truckId")
                            .value(FieldValue.of(truckId))
                    )
            ));
        }

        // Execute search
        SearchResponse<Map> response;

        if (filters.isEmpty()) {

            // No filters provided: return all orders
            response = openSearchClient.search(s -> s
                            .index("orders")
                            .query(q -> q.matchAll(m -> m)),
                    Map.class
            );

        } else {

            // Apply all filters together (AND condition)
            response = openSearchClient.search(s -> s
                            .index("orders")
                            .query(q -> q.bool(b -> b
                                    .filter(filters)
                            )),
                    Map.class
            );
        }

        // Extract matching documents
        List<Map<String, Object>> orders = new ArrayList<>();

        response.hits().hits().forEach(hit -> {
            if (hit.source() != null) {
                orders.add(hit.source());
            }
        });

        return orders;
    }

}