package pokeucsal.dto;

import java.util.List;

/**
 * Retrato imutável do estado atual de um Pokémon para exibição/API.
 */
public record PokemonStatusDto(
        String nome,
        String tipo,
        int hp,
        int maxHp,
        int atk,
        int def,
        int spd,
        String status,
        List<String> golpes
) {
    public PokemonStatusDto {
        golpes = golpes == null ? List.of() : List.copyOf(golpes);
    }
}
