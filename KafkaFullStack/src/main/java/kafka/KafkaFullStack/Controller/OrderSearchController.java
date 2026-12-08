package kafka.KafkaFullStack.Controller;

import kafka.KafkaFullStack.Service.OrderIndexService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderSearchController {

    private final OrderIndexService orderIndexService;

    @GetMapping("/search")
    public ResponseEntity<List<Map<String, Object>>> searchOrders(
            @RequestParam(required = false) String orderId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String truckId
    ) {
        try {
            if ((orderId == null || orderId.isBlank())
                    && (status == null || status.isBlank())
                    && (truckId == null || truckId.isBlank())) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "At least one search parameter is required"
                );
            }
            List<Map<String, Object>> orders =
                    orderIndexService.searchOrders(orderId, status, truckId);

            return ResponseEntity.ok(orders);

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to search orders in OpenSearch",
                    e
            );
        }
    }
}