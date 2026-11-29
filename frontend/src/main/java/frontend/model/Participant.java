package frontend.model;

import com.fasterxml.jackson.databind.JsonNode;

public record Participant(int id, String name) {
    public static Participant fromJson(JsonNode node) {
        return new Participant(node.get("id").asInt(), node.get("nome").asText());
    }

    @Override
    public String toString() {
        return id + " · " + name;
    }
}
