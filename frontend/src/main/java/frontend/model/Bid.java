package frontend.model;

import com.fasterxml.jackson.databind.JsonNode;

public record Bid(String participant, double value) {
    public static Bid fromJson(JsonNode node) {
        return new Bid(node.get("participante").asText(), node.get("valor").asDouble());
    }
}
