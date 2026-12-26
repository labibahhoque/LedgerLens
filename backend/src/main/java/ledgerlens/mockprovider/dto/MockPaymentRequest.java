package ledgerlens.mockprovider.dto;

import ledgerlens.mockprovider.Scenario;


public record MockPaymentRequest(
        Long paymentId,
        Scenario scenario
) {}