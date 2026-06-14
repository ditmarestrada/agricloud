package es.upv.ditmar.agricloud.farm.util;

import es.upv.ditmar.agricloud.farm.dto.GeoJsonPolygon;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.LinearRing;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.stereotype.Component;

@Component
public class GeoJsonConverter {

    private static final GeometryFactory GEOMETRY_FACTORY =
            new GeometryFactory(new PrecisionModel(), 4326);

    public Polygon toPolygon(GeoJsonPolygon geoJson) {
        if (geoJson == null || geoJson.getCoordinates() == null) {
            return null;
        }

        double[][] ring = geoJson.getCoordinates()[0];
        Coordinate[] coordinates = new Coordinate[ring.length];

        for (int i = 0; i < ring.length; i++) {
            coordinates[i] = new Coordinate(ring[i][0], ring[i][1]); // [lng, lat]
        }

        LinearRing linearRing = GEOMETRY_FACTORY.createLinearRing(coordinates);
        return GEOMETRY_FACTORY.createPolygon(linearRing);
    }

    public GeoJsonPolygon toGeoJson(Polygon polygon) {
        if (polygon == null) {
            return null;
        }

        Coordinate[] coordinates = polygon.getExteriorRing().getCoordinates();
        double[][] ring = new double[coordinates.length][2];

        for (int i = 0; i < coordinates.length; i++) {
            ring[i][0] = coordinates[i].x; // lng
            ring[i][1] = coordinates[i].y; // lat
        }

        return GeoJsonPolygon.builder()
                .type("Polygon")
                .coordinates(new double[][][]{ring})
                .build();
    }
}