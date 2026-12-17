package pokeucsal.service;

import pokeucsal.model.Batalha;
import pokeucsal.model.Treinador;

/**
 * Strategy para resolução da ação de turno de um treinador (humano vs. máquina).
 */
public interface DecisaoTurnoStrategy {
    AcaoTurno decidirAcao(Treinador treinador, Treinador oponente, Batalha batalha, AcaoTurno acaoInformada);
}
