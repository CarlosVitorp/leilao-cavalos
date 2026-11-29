package frontend.model;

import com.fasterxml.jackson.databind.JsonNode;

public record Horse(int id, String name, String breed, int age, String sex,
                    double currentBid, boolean auctionActive, boolean auctionClosed) {
    public static Horse fromJson(JsonNode node) {
        return new Horse(
                node.get("id").asInt(),
                node.get("nome").asText(),
                node.get("raca").asText(),
                node.get("idade").asInt(),
                node.get("sexo").asText(),
                node.get("lanceAtual").asDouble(),
                node.get("leilaoAtivo").asBoolean(),
                node.get("leilaoEncerrado").asBoolean()
        );
    }

    public String details() {
        return breed + " · " + age + " anos · " + sex;
    }
}
