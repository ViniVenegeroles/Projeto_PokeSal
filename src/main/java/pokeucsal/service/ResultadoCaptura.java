package pokeucsal.service;

import pokeucsal.dto.PokemonStatusDto;

import java.util.List;

/**
 * Retrato imutável do resultado de uma tentativa de captura.
 */
public record ResultadoCaptura(
        boolean sucesso,
        String treinador,
        String pokemon,
        String mensagem,
        List<PokemonStatusDto> equipeAtual
) {
    public ResultadoCaptura {
        equipeAtual = equipeAtual == null ? List.of() : List.copyOf(equipeAtual);
    }
}
