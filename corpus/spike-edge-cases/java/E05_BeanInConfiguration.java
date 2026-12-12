// E05: beans declared by @Bean methods inside a @Configuration class (no stereotype on the bean types).
package edgecases.e05;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class WarehouseConfiguration {

    @Bean
    public Clock warehouseClock() {
        return Clock.systemUTC();
    }

    @Bean
    public StockLevelPolicy stockLevelPolicy(Clock warehouseClock) {
        return new StockLevelPolicy(warehouseClock, 25);
    }

    private int helperNotABean() {
        return 1;
    }
}

class StockLevelPolicy {
    StockLevelPolicy(Clock clock, int minimumUnits) {
    }
}
