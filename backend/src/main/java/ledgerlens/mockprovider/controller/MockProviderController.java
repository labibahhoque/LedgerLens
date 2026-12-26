package ledgerlens.mockprovider.controller;

import ledgerlens.mockprovider.dto.MockPaymentRequest;
import ledgerlens.mockprovider.dto.MockProviderResponse;
import ledgerlens.mockprovider.service.MockProviderService;

import org.springframework.web.bind.annotation.*;

import jakarta.annotation.PostConstruct;

@RestController
@RequestMapping("/api/mock-provider")
public class MockProviderController {

    private final MockProviderService mockProviderService;

    public MockProviderController(
            MockProviderService mockProviderService) {
        this.mockProviderService = mockProviderService;
    }

    @PostConstruct
    public void init() {
        System.out.println("MOCK PROVIDER CONTROLLER LOADED!");
    }

    @PostMapping("/payments")
    public MockProviderResponse processPayment(
            @RequestBody MockPaymentRequest request) {
        return mockProviderService.processPayment(request);
    }
}