package pokeucsal.service;

import pokeucsal.dto.EventoBatalha;
import pokeucsal.model.RegistroBatalha;

import java.util.ArrayList;
import java.util.List;

/**
 * Implementação de {@link RegistroBatalha} sem saída em console, acumulando eventos estruturados.
 */
public class RegistroBatalhaEventos implements RegistroBatalha {
    private final List<EventoBatalha> eventos = new ArrayList<>();

    @Override
    public void registrarAtaque(String atacante, String golpe) {
        eventos.add(new EventoBatalha("ATAQUE", atacante + " usou " + golpe + "."));
    }

    @Override
    public void registrarDano(String defensor, int dano) {
        eventos.add(new EventoBatalha("DANO", defensor + " sofreu " + dano + " de dano."));
    }

    @Override
    public void registrarEfeitoStatus(String alvo, String status) {
        eventos.add(new EventoBatalha("STATUS", alvo + ": " + status + "."));
    }

    @Override
    public void registrarEfeitoTerreno(String pokemon, String efeito) {
        eventos.add(new EventoBatalha("TERRENO", pokemon + ": " + efeito + "."));
    }

    @Override
    public void registrarUsoItem(String treinador, String item) {
        eventos.add(new EventoBatalha("ITEM", treinador + " usou " + item + "."));
    }

    public List<EventoBatalha> drenarEventos() {
        List<EventoBatalha> copia = List.copyOf(eventos);
        eventos.clear();
        return copia;
    }
}
