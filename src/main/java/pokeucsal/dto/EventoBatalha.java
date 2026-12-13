package pokeucsal.dto;

/**
 * Evento estruturado emitido durante uma batalha ou ação de domínio,
 * substituindo impressões diretas no console.
 */
public record EventoBatalha(String tipo, String mensagem) {
}
