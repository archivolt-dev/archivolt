// E12: two constructors with different parameters; Spring uses the one marked @Autowired, so only its parameters are injection points.
package edgecases.e12;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
class RouteOptimizer {

    private final DistanceMatrix distanceMatrix;
    private final TrafficFeed trafficFeed;

    public RouteOptimizer(LegacyRouteMap legacyRouteMap) {
        this(legacyRouteMap.asDistanceMatrix(), null);
    }

    @Autowired
    public RouteOptimizer(DistanceMatrix distanceMatrix, TrafficFeed trafficFeed) {
        this.distanceMatrix = distanceMatrix;
        this.trafficFeed = trafficFeed;
    }
}

interface DistanceMatrix {
}

interface TrafficFeed {
}

interface LegacyRouteMap {
    DistanceMatrix asDistanceMatrix();
}
