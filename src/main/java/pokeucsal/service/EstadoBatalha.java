package pokeucsal.service;

import pokeucsal.dto.BagResumoDto;
import pokeucsal.dto.EventoBatalha;
import pokeucsal.dto.PokemonStatusDto;
import pokeucsal.dto.ResultadoAcaoTurno;
import pokeucsal.model.Pokemon;
import pokeucsal.model.ResultadoBatalha;
import pokeucsal.model.Treinador;

import java.util.List;

/**
 * Retrato imutável do estado atual de uma sessão de batalha.
 */
public record EstadoBatalha(
        String sessaoId,
        String terrenoAtual,
        String efeitoTerreno,
        int turnoAtual,
        boolean finalizada,
        boolean aguardandoTrocaT1,
        boolean aguardandoTrocaT2,
        TreinadorEstado treinador1,
        TreinadorEstado treinador2,
        ResultadoAcaoTurno ultimoResultadoAcao,
        ResultadoBatalha resultadoFinal,
        List<EventoBatalha> eventos
) {
    public EstadoBatalha {
        eventos = eventos == null ? List.of() : List.copyOf(eventos);
    }

    public record TreinadorEstado(
            String nome,
            boolean cpu,
            PokemonStatusDto pokemonAtivo,
            int indicePokemonAtivo,
            BagResumoDto bag,
            List<PokemonStatusDto> equipe
    ) {
        public TreinadorEstado {
            equipe = equipe == null ? List.of() : List.copyOf(equipe);
        }

        public static TreinadorEstado de(Treinador treinador) {
            List<Pokemon> listaEquipe = treinador.getEquipe();
            Pokemon ativo = treinador.getPokemon();
            int indiceAtivo = listaEquipe.indexOf(ativo);
            List<PokemonStatusDto> equipeDto = listaEquipe.stream().map(Pokemon::toDto).toList();
            return new TreinadorEstado(
                    treinador.getNome(),
                    treinador.isCpu(),
                    ativo.toDto(),
                    indiceAtivo,
                    treinador.getBag().toDto(),
                    equipeDto
            );
        }
    }
}
