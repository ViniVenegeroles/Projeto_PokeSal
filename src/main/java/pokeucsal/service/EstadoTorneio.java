package pokeucsal.service;

import pokeucsal.dto.EventoBatalha;
import pokeucsal.dto.PokemonStatusDto;

import java.util.List;

/**
 * Retrato imutável do estado atual de uma sessão de torneio.
 */
public record EstadoTorneio(
        String sessaoId,
        String faseAtual,
        int confrontoAtualIndex,
        int totalConfrontosNaFase,
        boolean finalizado,
        String campeao,
        String batalhaAtualId,
        boolean podeTentarCaptura,
        List<ParticipanteEstado> participantes,
        List<ConfrontoResumo> confrontosNaFase,
        List<EventoBatalha> eventos
) {
    public EstadoTorneio {
        participantes = participantes == null ? List.of() : List.copyOf(participantes);
        confrontosNaFase = confrontosNaFase == null ? List.of() : List.copyOf(confrontosNaFase);
        eventos = eventos == null ? List.of() : List.copyOf(eventos);
    }

    public record ParticipanteEstado(
            String nome,
            boolean cpu,
            int vitorias,
            String situacao,
            PokemonStatusDto pokemonAtivo,
            List<PokemonStatusDto> equipe
    ) {
        public ParticipanteEstado {
            equipe = equipe == null ? List.of() : List.copyOf(equipe);
        }
    }

    public record ConfrontoResumo(
            int indice,
            String treinador1,
            String treinador2,
            boolean concluido
    ) {
    }
}
