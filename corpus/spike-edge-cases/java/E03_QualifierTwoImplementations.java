// E03: two beans implement the same interface; the consumer picks one with @Qualifier on a constructor parameter.
package edgecases.e03;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

interface LabelPrinter {
    void print(String label);
}

@Component("thermalPrinter")
class ThermalLabelPrinter implements LabelPrinter {
    public void print(String label) {
    }
}

@Component("laserPrinter")
class LaserLabelPrinter implements LabelPrinter {
    public void print(String label) {
    }
}

@Service
class ParcelLabelService {

    private final LabelPrinter labelPrinter;

    public ParcelLabelService(@Qualifier("thermalPrinter") LabelPrinter labelPrinter) {
        this.labelPrinter = labelPrinter;
    }
}
