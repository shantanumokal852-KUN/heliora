package com.solarsaas.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.locationtech.jts.geom.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class JacksonConfig {

    @Bean
    public SimpleModule jtsModule() {
        SimpleModule module = new SimpleModule("JtsModule");
        module.addSerializer(Polygon.class, new PolygonSerializer());
        module.addDeserializer(Polygon.class, new PolygonDeserializer());
        return module;
    }

    public static class PolygonSerializer extends JsonSerializer<Polygon> {
        @Override
        public void serialize(Polygon value, JsonGenerator gen, SerializerProvider serializers) throws IOException {
            if (value == null) {
                gen.writeNull();
                return;
            }
            gen.writeStartObject();
            gen.writeStringField("type", "Polygon");
            gen.writeFieldName("coordinates");
            gen.writeStartArray();
            
            // Exterior Ring (Shell)
            gen.writeStartArray();
            for (Coordinate coord : value.getExteriorRing().getCoordinates()) {
                gen.writeStartArray();
                gen.writeNumber(coord.x);
                gen.writeNumber(coord.y);
                gen.writeEndArray();
            }
            gen.writeEndArray();
            
            // Interior Rings (Holes)
            int numHoles = value.getNumInteriorRing();
            for (int i = 0; i < numHoles; i++) {
                gen.writeStartArray();
                for (Coordinate coord : value.getInteriorRingN(i).getCoordinates()) {
                    gen.writeStartArray();
                    gen.writeNumber(coord.x);
                    gen.writeNumber(coord.y);
                    gen.writeEndArray();
                }
                gen.writeEndArray();
            }
            
            gen.writeEndArray();
            gen.writeEndObject();
        }
    }

    public static class PolygonDeserializer extends JsonDeserializer<Polygon> {
        private static final GeometryFactory gf = new GeometryFactory(new PrecisionModel(), 4326);

        @Override
        public Polygon deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
            JsonNode node = p.getCodec().readTree(p);
            JsonNode coordinatesNode = node.get("coordinates");
            if (coordinatesNode == null || !coordinatesNode.isArray() || coordinatesNode.isEmpty()) {
                return null;
            }

            // Exterior Ring
            JsonNode shellNode = coordinatesNode.get(0);
            Coordinate[] shellCoords = parseCoordinates(shellNode);
            LinearRing shell = gf.createLinearRing(shellCoords);

            // Interior Rings (Holes)
            List<LinearRing> holes = new ArrayList<>();
            for (int i = 1; i < coordinatesNode.size(); i++) {
                JsonNode holeNode = coordinatesNode.get(i);
                Coordinate[] holeCoords = parseCoordinates(holeNode);
                holes.add(gf.createLinearRing(holeCoords));
            }

            return gf.createPolygon(shell, holes.toArray(new LinearRing[0]));
        }

        private Coordinate[] parseCoordinates(JsonNode ringNode) {
            if (ringNode == null || !ringNode.isArray()) {
                return new Coordinate[0];
            }
            Coordinate[] coords = new Coordinate[ringNode.size()];
            for (int i = 0; i < ringNode.size(); i++) {
                JsonNode pointNode = ringNode.get(i);
                double x = pointNode.get(0).asDouble();
                double y = pointNode.get(1).asDouble();
                coords[i] = new Coordinate(x, y);
            }
            return coords;
        }
    }
}
