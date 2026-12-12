// E02: injection through a setter annotated with @Autowired; the plain setter below is not an injection point.
package edgecases.e02;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
class TariffCalculator {

    private RateTable rateTable;
    private String currency = "EUR";

    @Autowired
    public void setRateTable(RateTable rateTable) {
        this.rateTable = rateTable;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }
}

interface RateTable {
    long rateFor(String zone);
}
