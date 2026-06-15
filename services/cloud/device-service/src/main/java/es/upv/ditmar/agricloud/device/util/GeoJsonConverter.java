package es.upv.ditmar.agricloud.device.util;

import es.upv.ditmar.agricloud.device.dto.GeoJsonPoint;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.stereotype.Component;

@Component
public class GeoJsonConverter {

    private static final GeometryFactory GEOMETRY_FACTORY =
            new GeometryFactory(new PrecisionModel(), 4326);

    public Point toPoint(GeoJsonPoint geoJson) {
        if (geoJson == null || geoJson.getCoordinates() == null) {
            return null;
        }
        double lng = geoJson.getCoordinates()[0];
        double lat = geoJson.getCoordinates()[1];
        return GEOMETRY_FACTORY.createPoint(new Coordinate(lng, lat));
    }

    public GeoJsonPoint toGeoJson(Point point) {
        if (point == null) {
            return null;
        }
        return GeoJsonPoint.builder()
                .type("Point")
                .coordinates(new double[]{point.getX(), point.getY()}) // [lng, lat]
                .build();
    }
}