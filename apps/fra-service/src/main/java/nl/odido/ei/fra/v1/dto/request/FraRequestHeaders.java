package nl.odido.ei.fra.v1.dto.request;

import java.util.List;

public record FraRequestHeaders(
    String correlationId,
    String requestId,
    String transactionId,
    String timestamp,
    String orgTimestamp,
    String businessComponent,
    String userId,
    String channel,
    String serviceProvider,
    List<String> searchKeys) {}
