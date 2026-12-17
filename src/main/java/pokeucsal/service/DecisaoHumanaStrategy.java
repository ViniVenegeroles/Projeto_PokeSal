package pokeucsal.service;

import pokeucsal.model.Batalha;
import pokeucsal.model.Golpe;
import pokeucsal.model.Pokemon;
import pokeucsal.model.Treinador;

import java.util.List;

/**
 * Strategy para jogador humano: valida e utiliza a ação informada pelo usuário.
 */
public class DecisaoHumanaStrategy implements DecisaoTurnoStrategy {

    @Override
    public AcaoTurno decidirAcao(Treinador treinador, Treinador oponente, Batalha batalha, AcaoTurno acaoInformada) {
        if (acaoInformada == null || acaoInformada.tipo() == null) {
            throw new IllegalArgumentException("Ação obrigatória para o treinador humano " + treinador.getNome() + ".");
        }

        switch (acaoInformada.tipo()) {
            case GOLPE -> validarGolpe(treinador.getPokemon(), acaoInformada.indiceGolpe());
            case ITEM -> {
                if (acaoInformada.item() == null) {
                    throw new IllegalArgumentException("Item deve ser informado.");
                }
            }
            case TROCAR_POKEMON -> validarTroca(treinador, acaoInformada.indicePokemon());
        }
        return acaoInformada;
    }

    private void validarGolpe(Pokemon pokemon, Integer indiceGolpe) {
        Golpe[] golpes = pokemon.getGolpes();
        if (indiceGolpe == null || golpes == null || indiceGolpe < 0 || indiceGolpe >= golpes.length) {
            throw new IllegalArgumentException("Índice de golpe inválido para " + pokemon.getNome() + ".");
        }
    }

    private void validarTroca(Treinador treinador, Integer indicePokemon) {
        List<Pokemon> equipe = treinador.getEquipe();
        if (indicePokemon == null || indicePokemon < 0 || indicePokemon >= equipe.size()) {
            throw new IllegalArgumentException("Índice de Pokémon inválido na equipe de " + treinador.getNome() + ".");
        }
    }
}
