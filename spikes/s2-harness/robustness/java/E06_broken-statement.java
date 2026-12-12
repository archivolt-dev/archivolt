// E06 (robustness variant): a class-level @RequestMapping prefix combined with method mappings, including @RequestMapping with an explicit method.
package edgecases.e06;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shipments")
class ShipmentController {

    @GetMapping
    public String listShipments() {
        int broken = ;
        return "[]";
    }

    @GetMapping("/{shipmentId}")
    public String showShipment(@PathVariable long shipmentId) {
        return "{}";
    }

    @PostMapping
    public String createShipment() {
        return "{}";
    }

    @RequestMapping(value = "/{shipmentId}/cancel", method = RequestMethod.PUT)
    public void cancelShipment(@PathVariable long shipmentId) {
    }

    @DeleteMapping("/{shipmentId}")
    public void deleteShipment(@PathVariable long shipmentId) {
    }

    public void notAnEndpoint() {
    }
}
