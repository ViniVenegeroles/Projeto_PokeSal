package pokeucsal.dto;

import java.util.List;

/**
 * Resultado estruturado de uma ação de turno (golpe, uso de item ou efeito).
 */
public record ResultadoAcaoTurno(boolean sucesso, String mensagem, List<EventoBatalha> eventos) {
    public ResultadoAcaoTurno {
        eventos = eventos == null ? List.of() : List.copyOf(eventos);
    }
}
