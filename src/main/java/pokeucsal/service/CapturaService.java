package pokeucsal.service;

import pokeucsal.dto.PokemonStatusDto;
import pokeucsal.model.NotificadorCaptura;
import pokeucsal.model.Pokemon;
import pokeucsal.model.RegraDeCaptura;
import pokeucsal.model.Torneio;
import pokeucsal.model.Treinador;
import pokeucsal.repository.RepositorioCapturas;
import pokeucsal.repository.RepositorioCapturasMemoria;

import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Serviço responsável por orquestrar tentativas de captura e consulta de capturas registradas.
 */
public class CapturaService {
    private static final Logger LOG = Logger.getLogger(CapturaService.class.getName());

    private final RegraDeCaptura regraDeCaptura;
    private final RepositorioCapturas repositorioCapturas;
    private final NotificadorCaptura notificadorCaptura;

    public CapturaService(RegraDeCaptura regraDeCaptura, RepositorioCapturas repositorioCapturas) {
        this(regraDeCaptura, repositorioCapturas, null);
    }

    public CapturaService(
            RegraDeCaptura regraDeCaptura,
            RepositorioCapturas repositorioCapturas,
            NotificadorCaptura notificadorCaptura
    ) {
        this.regraDeCaptura = Objects.requireNonNull(regraDeCaptura, "RegraDeCaptura é obrigatória.");
        this.repositorioCapturas = Objects.requireNonNull(repositorioCapturas, "RepositorioCapturas é obrigatório.");
        this.notificadorCaptura = notificadorCaptura;
    }

    public ResultadoCaptura tentarCaptura(Treinador treinador, Pokemon alvo) {
        if (treinador == null || alvo == null) {
            throw new IllegalArgumentException("Treinador e Pokémon alvo são obrigatórios.");
        }
        if (treinador.isCpu()) {
            return new ResultadoCaptura(
                    false,
                    treinador.getNome(),
                    alvo.getNome(),
                    "Treinadores controlados pela máquina não realizam capturas.",
                    equipeDto(treinador)
            );
        }
        if (treinador.getEquipe().contains(alvo)) {
            return new ResultadoCaptura(
                    false,
                    treinador.getNome(),
                    alvo.getNome(),
                    alvo.getNome() + " já pertence à equipe de " + treinador.getNome() + ".",
                    equipeDto(treinador)
            );
        }

        boolean sucesso = regraDeCaptura.capturaTemSucesso(alvo);
        if (!sucesso) {
            return new ResultadoCaptura(
                    false,
                    treinador.getNome(),
                    alvo.getNome(),
                    alvo.getNome() + " escapou da tentativa de captura.",
                    equipeDto(treinador)
            );
        }

        treinador.capturar(alvo);
        registrarPersistenciaENotificacao(treinador.getNome(), alvo.getNome());
        return new ResultadoCaptura(
                true,
                treinador.getNome(),
                alvo.getNome(),
                alvo.getNome() + " foi capturado e restaurado na equipe de " + treinador.getNome() + "!",
                equipeDto(treinador)
        );
    }

    public ResultadoCaptura tentarCapturaNoTorneio(Torneio torneio, Treinador vencedor, Treinador derrotado) {
        if (torneio == null || vencedor == null || derrotado == null) {
            throw new IllegalArgumentException("Torneio, vencedor e derrotado são obrigatórios.");
        }
        String nomeAlvo = derrotado.getPokemon().getNome();
        if (vencedor.isCpu()) {
            return new ResultadoCaptura(
                    false,
                    vencedor.getNome(),
                    nomeAlvo,
                    "Treinadores controlados pela máquina não realizam capturas.",
                    equipeDto(vencedor)
            );
        }

        boolean sucesso = torneio.tentarCaptura(vencedor, derrotado);
        String msg = sucesso
                ? nomeAlvo + " foi capturado e restaurado na equipe de " + vencedor.getNome() + "!"
                : nomeAlvo + " escapou da tentativa de captura.";
        return new ResultadoCaptura(sucesso, vencedor.getNome(), nomeAlvo, msg, equipeDto(vencedor));
    }

    public List<String> listarCapturasPorTreinador(String nomeTreinador) {
        if (nomeTreinador == null || nomeTreinador.isBlank()) {
            return List.of();
        }
        if (repositorioCapturas instanceof RepositorioCapturasMemoria memoria) {
            return memoria.listarPorTreinador(nomeTreinador);
        }
        return List.of();
    }

    private void registrarPersistenciaENotificacao(String treinador, String pokemon) {
        try {
            repositorioCapturas.salvarCaptura(treinador, pokemon);
        } catch (Exception e) {
            LOG.warning("Falha ao registrar captura: " + e.getMessage());
        }
        if (notificadorCaptura != null) {
            try {
                notificadorCaptura.notificarCaptura(treinador, pokemon);
            } catch (Exception e) {
                LOG.warning("Falha ao notificar captura: " + e.getMessage());
            }
        }
    }

    private static List<PokemonStatusDto> equipeDto(Treinador treinador) {
        return treinador.getEquipe().stream().map(Pokemon::toDto).toList();
    }
}
