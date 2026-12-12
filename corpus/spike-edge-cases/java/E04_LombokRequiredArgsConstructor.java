// E04: Lombok @RequiredArgsConstructor generates the constructor; only final fields become injection points.
package edgecases.e04;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class CustomsDeclarationService {

    private final DeclarationRepository declarationRepository;
    private final ExchangeRateClient exchangeRateClient;

    private int retries = 3;
    private static final String DEFAULT_OFFICE = "PL-WAW";
}

interface DeclarationRepository {
}

interface ExchangeRateClient {
}
