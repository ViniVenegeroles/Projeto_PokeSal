package pokeucsal.service;

import pokeucsal.model.Bag;

/**
 * Representa a ação escolhida por um treinador para um turno de batalha.
 */
public record AcaoTurno(
        TipoAcao tipo,
        Integer indiceGolpe,
        Bag.ItemTipo item,
        Integer indicePokemon
) {
    public enum TipoAcao {
        GOLPE,
        ITEM,
        TROCAR_POKEMON
    }

    public static AcaoTurno golpe(int indiceGolpe) {
        return new AcaoTurno(TipoAcao.GOLPE, indiceGolpe, null, null);
    }

    public static AcaoTurno item(Bag.ItemTipo item) {
        if (item == null) {
            throw new IllegalArgumentException("Tipo de item não pode ser nulo.");
        }
        return new AcaoTurno(TipoAcao.ITEM, null, item, null);
    }

    public static AcaoTurno trocarPokemon(int indicePokemon) {
        return new AcaoTurno(TipoAcao.TROCAR_POKEMON, null, null, indicePokemon);
    }
}
