package pokeucsal.service;

import pokeucsal.dto.EventoBatalha;
import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.NotificadorCaptura;
import pokeucsal.model.Pokemon;
import pokeucsal.model.RegraDeCaptura;
import pokeucsal.model.ResultadoBatalha;
import pokeucsal.model.Torneio;
import pokeucsal.model.Treinador;
import pokeucsal.repository.RepositorioCapturas;
import pokeucsal.repository.RepositorioSessoesMemoria;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Serviço de orquestração de torneios (4 ou 8 participantes, mistura configurável de humanos e CPUs),
 * coordenando chaves, confrontos via {@link BatalhaService} e capturas via {@link CapturaService}.
 */
public class TorneioService {
    private final RepositorioSessoesMemoria repositorioSessoes;
    private final BatalhaService batalhaService;
    private final CapturaService capturaService;
    private final RegraDeCaptura regraDeCaptura;
    private final RepositorioCapturas repositorioCapturas;
    private final NotificadorCaptura notificadorCaptura;
    private final PokemonFactory pokemonFactory;
    private final SessaoFactory sessaoFactory;
    private final GeradorAleatorio gerador;

    private final Map<String, SessaoTorneio> sessoes = new ConcurrentHashMap<>();

    public TorneioService(
            RepositorioSessoesMemoria repositorioSessoes,
            BatalhaService batalhaService,
            CapturaService capturaService,
            RegraDeCaptura regraDeCaptura,
            RepositorioCapturas repositorioCapturas,
            NotificadorCaptura notificadorCaptura,
            GeradorAleatorio gerador
    ) {
        this(
                repositorioSessoes,
                batalhaService,
                capturaService,
                regraDeCaptura,
                repositorioCapturas,
                notificadorCaptura,
                new PokemonFactory(),
                new SessaoFactory(),
                gerador
        );
    }

    public TorneioService(
            RepositorioSessoesMemoria repositorioSessoes,
            BatalhaService batalhaService,
            CapturaService capturaService,
            RegraDeCaptura regraDeCaptura,
            RepositorioCapturas repositorioCapturas,
            NotificadorCaptura notificadorCaptura,
            PokemonFactory pokemonFactory,
            SessaoFactory sessaoFactory,
            GeradorAleatorio gerador
    ) {
        this.repositorioSessoes = Objects.requireNonNull(repositorioSessoes, "RepositorioSessoesMemoria é obrigatório.");
        this.batalhaService = Objects.requireNonNull(batalhaService, "BatalhaService é obrigatório.");
        this.capturaService = Objects.requireNonNull(capturaService, "CapturaService é obrigatório.");
        this.regraDeCaptura = Objects.requireNonNull(regraDeCaptura, "RegraDeCaptura é obrigatória.");
        this.repositorioCapturas = Objects.requireNonNull(repositorioCapturas, "RepositorioCapturas é obrigatório.");
        this.notificadorCaptura = notificadorCaptura;
        this.pokemonFactory = Objects.requireNonNull(pokemonFactory, "PokemonFactory é obrigatório.");
        this.sessaoFactory = Objects.requireNonNull(sessaoFactory, "SessaoFactory é obrigatório.");
        this.gerador = Objects.requireNonNull(gerador, "GeradorAleatorio é obrigatório.");
    }

    public EstadoTorneio criarTorneio(List<ConfiguracaoTreinador> configuracoes) {
        if (configuracoes == null || (configuracoes.size() != 4 && configuracoes.size() != 8)) {
            throw new IllegalArgumentException("O torneio exige 4 ou 8 participantes.");
        }
        List<Treinador> participantes = configuracoes.stream()
                .map(pokemonFactory::criarTreinador)
                .toList();
        return criarTorneioComTreinadores(participantes);
    }

    public EstadoTorneio criarTorneioComPreenchimentoCpu(
            List<ConfiguracaoTreinador> configuracoesIniciais,
            int totalParticipantes
    ) {
        if (totalParticipantes != 4 && totalParticipantes != 8) {
            throw new IllegalArgumentException("O torneio exige 4 ou 8 participantes.");
        }
        List<ConfiguracaoTreinador> iniciais = configuracoesIniciais == null ? List.of() : configuracoesIniciais;
        if (iniciais.size() > totalParticipantes) {
            throw new IllegalArgumentException("Quantidade de jogadores excede o limite de " + totalParticipantes + ".");
        }
        List<Treinador> participantes = new ArrayList<>(totalParticipantes);
        for (ConfiguracaoTreinador cfg : iniciais) {
            participantes.add(pokemonFactory.criarTreinador(cfg));
        }
        int indiceCpu = 1;
        while (participantes.size() < totalParticipantes) {
            participantes.add(pokemonFactory.criarTreinadorAleatorio("Bot " + indiceCpu++, true, gerador));
        }
        return criarTorneioComTreinadores(participantes);
    }

    public EstadoTorneio criarTorneioComTreinadores(List<Treinador> participantes) {
        Torneio torneio = sessaoFactory.criarTorneio(
                participantes, regraDeCaptura, repositorioCapturas, notificadorCaptura
        );
        String id = sessaoFactory.gerarSessaoId();
        SessaoTorneio sessao = new SessaoTorneio(id, torneio);
        sessoes.put(id, sessao);
        repositorioSessoes.salvarTorneio(id, torneio);

        List<EventoBatalha> eventos = List.of(
                new EventoBatalha("TORNEIO", "Torneio criado com " + torneio.getParticipantes().size()
                        + " participantes (" + Torneio.nomeDaFase(sessao.chaveAtual.size()) + ").")
        );
        return construirEstado(sessao, eventos);
    }

    public EstadoTorneio consultarEstado(String torneioId) {
        SessaoTorneio sessao = buscarSessao(torneioId);
        return construirEstado(sessao, List.of());
    }

    public EstadoTorneio iniciarProximoConfronto(String torneioId) {
        SessaoTorneio sessao = buscarSessao(torneioId);
        if (sessao.finalizado) {
            throw new IllegalStateException("O torneio já foi finalizado.");
        }
        if (sessao.batalhaAtualId != null) {
            EstadoBatalha estadoAtual = batalhaService.consultarEstado(sessao.batalhaAtualId);
            if (!estadoAtual.finalizada()) {
                throw new IllegalStateException("Já existe um confronto em andamento nesta rodada.");
            }
        }

        Treinador t1 = sessao.chaveAtual.get(sessao.indiceConfrontoAtual * 2);
        Treinador t2 = sessao.chaveAtual.get(sessao.indiceConfrontoAtual * 2 + 1);
        sessao.torneio.revitalizar(t1);
        sessao.torneio.revitalizar(t2);

        sessao.ultimoVencedor = null;
        sessao.ultimoDerrotado = null;
        sessao.capturaTentadaNoUltimoConfronto = false;

        EstadoBatalha batalhaIniciada = batalhaService.iniciarBatalha(t1, t2);
        sessao.batalhaAtualId = batalhaIniciada.sessaoId();

        List<EventoBatalha> eventos = new ArrayList<>();
        eventos.add(new EventoBatalha("CONFRONTO",
                Torneio.nomeDaFase(sessao.chaveAtual.size()) + ": " + t1.getNome() + " vs " + t2.getNome() + "."));
        eventos.addAll(batalhaIniciada.eventos());
        return construirEstado(sessao, eventos);
    }

    public EstadoBatalha executarTurnoConfronto(String torneioId, AcaoTurno acaoT1, AcaoTurno acaoT2) {
        SessaoTorneio sessao = buscarSessao(torneioId);
        String batalhaId = exigirBatalhaAtiva(sessao);
        EstadoBatalha estadoBatalha = batalhaService.executarTurno(batalhaId, acaoT1, acaoT2);
        if (estadoBatalha.finalizada()) {
            concluirConfronto(sessao, estadoBatalha.resultadoFinal());
        }
        return estadoBatalha;
    }

    public EstadoBatalha substituirPokemonConfronto(String torneioId, int numeroTreinador, int indicePokemon) {
        SessaoTorneio sessao = buscarSessao(torneioId);
        String batalhaId = exigirBatalhaAtiva(sessao);
        return batalhaService.substituirPokemonDesmaiado(batalhaId, numeroTreinador, indicePokemon);
    }

    public EstadoTorneio simularConfrontoAtual(String torneioId) {
        SessaoTorneio sessao = buscarSessao(torneioId);
        String batalhaId = exigirBatalhaAtiva(sessao);
        EstadoBatalha estadoAtual = batalhaService.consultarEstado(batalhaId);
        if (estadoAtual.finalizada()) {
            throw new IllegalStateException("O confronto atual já foi concluído.");
        }
        EstadoBatalha estadoFinal = batalhaService.simularBatalhaCompleta(batalhaId);
        List<EventoBatalha> eventos = new ArrayList<>(estadoFinal.eventos());
        concluirConfronto(sessao, estadoFinal.resultadoFinal());
        if (sessao.finalizado && sessao.campeao != null) {
            eventos.add(new EventoBatalha("CAMPEAO", sessao.campeao.getNome() + " venceu o torneio!"));
        }
        return construirEstado(sessao, eventos);
    }

    public ResultadoCaptura tentarCapturaPosConfronto(String torneioId) {
        SessaoTorneio sessao = buscarSessao(torneioId);
        if (!podeTentarCaptura(sessao)) {
            throw new IllegalStateException("Não há captura disponível no momento.");
        }
        sessao.capturaTentadaNoUltimoConfronto = true;
        return capturaService.tentarCapturaNoTorneio(sessao.torneio, sessao.ultimoVencedor, sessao.ultimoDerrotado);
    }

    public EstadoTorneio trocarPokemonAtivoParticipante(String torneioId, String nomeTreinador, int indiceEquipe) {
        SessaoTorneio sessao = buscarSessao(torneioId);
        if (sessao.batalhaAtualId != null && !batalhaService.consultarEstado(sessao.batalhaAtualId).finalizada()) {
            throw new IllegalStateException("Use a troca de batalha enquanto o confronto estiver em andamento.");
        }
        Treinador treinador = sessao.torneio.getParticipantes().stream()
                .filter(p -> p.getNome().equalsIgnoreCase(nomeTreinador))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Participante não encontrado: " + nomeTreinador));

        List<Pokemon> equipe = treinador.getEquipe();
        if (indiceEquipe < 0 || indiceEquipe >= equipe.size()) {
            throw new IllegalArgumentException("Índice de Pokémon inválido na equipe.");
        }
        Pokemon escolhido = equipe.get(indiceEquipe);
        treinador.trocarPokemon(escolhido);
        return construirEstado(sessao, List.of(
                new EventoBatalha("TROCA", treinador.getNome() + " definiu " + escolhido.getNome() + " como titular.")
        ));
    }

    public void encerrarSessao(String torneioId) {
        SessaoTorneio removed = sessoes.remove(torneioId);
        if (removed != null && removed.batalhaAtualId != null) {
            batalhaService.encerrarSessao(removed.batalhaAtualId);
        }
        repositorioSessoes.removerTorneio(torneioId);
    }

    private void concluirConfronto(SessaoTorneio sessao, ResultadoBatalha resultado) {
        Treinador t1 = sessao.chaveAtual.get(sessao.indiceConfrontoAtual * 2);
        Treinador t2 = sessao.chaveAtual.get(sessao.indiceConfrontoAtual * 2 + 1);
        Treinador vencedor = resultado.getVencedor().equals(t1.getNome()) ? t1 : t2;
        Treinador derrotado = (vencedor == t1) ? t2 : t1;

        int tamanhoRodada = sessao.chaveAtual.size();
        sessao.torneio.registrarResultadoConfronto(vencedor, derrotado, tamanhoRodada);
        sessao.torneio.revitalizar(vencedor);

        sessao.ultimoVencedor = vencedor;
        sessao.ultimoDerrotado = derrotado;
        sessao.capturaTentadaNoUltimoConfronto = false;

        sessao.vencedoresDaRodada.add(vencedor);
        sessao.indiceConfrontoAtual++;

        if (sessao.indiceConfrontoAtual >= tamanhoRodada / 2) {
            if (sessao.vencedoresDaRodada.size() == 1) {
                sessao.finalizado = true;
                sessao.campeao = sessao.vencedoresDaRodada.get(0);
            } else {
                sessao.chaveAtual = List.copyOf(sessao.vencedoresDaRodada);
                sessao.vencedoresDaRodada.clear();
                sessao.indiceConfrontoAtual = 0;
            }
        }
    }

    private String exigirBatalhaAtiva(SessaoTorneio sessao) {
        if (sessao.finalizado) {
            throw new IllegalStateException("O torneio já foi finalizado.");
        }
        if (sessao.batalhaAtualId == null) {
            throw new IllegalStateException("Nenhum confronto foi iniciado ainda.");
        }
        return sessao.batalhaAtualId;
    }

    private boolean podeTentarCaptura(SessaoTorneio sessao) {
        return sessao.ultimoVencedor != null
                && sessao.ultimoDerrotado != null
                && !sessao.ultimoVencedor.isCpu()
                && !sessao.capturaTentadaNoUltimoConfronto;
    }

    private SessaoTorneio buscarSessao(String torneioId) {
        if (torneioId == null || torneioId.isBlank()) {
            throw new IllegalArgumentException("ID da sessão do torneio é obrigatório.");
        }
        SessaoTorneio sessao = sessoes.get(torneioId);
        if (sessao == null) {
            throw new NoSuchElementException("Torneio não encontrado: " + torneioId);
        }
        return sessao;
    }

    private EstadoTorneio construirEstado(SessaoTorneio sessao, List<EventoBatalha> eventos) {
        Torneio torneio = sessao.torneio;
        Map<Treinador, Integer> vitorias = torneio.getVitorias();
        Map<Treinador, String> situacoes = torneio.getSituacao();

        List<EstadoTorneio.ParticipanteEstado> participantesEstado = torneio.getParticipantes().stream()
                .map(t -> new EstadoTorneio.ParticipanteEstado(
                        t.getNome(),
                        t.isCpu(),
                        vitorias.getOrDefault(t, 0),
                        situacoes.getOrDefault(t, ""),
                        t.getPokemon().toDto(),
                        t.getEquipe().stream().map(Pokemon::toDto).toList()
                ))
                .toList();

        int totalConfrontos = sessao.finalizado ? 0 : sessao.chaveAtual.size() / 2;
        List<EstadoTorneio.ConfrontoResumo> confrontos = new ArrayList<>();
        if (!sessao.finalizado) {
            for (int i = 0; i < totalConfrontos; i++) {
                Treinador a = sessao.chaveAtual.get(i * 2);
                Treinador b = sessao.chaveAtual.get(i * 2 + 1);
                boolean concluido = i < sessao.indiceConfrontoAtual;
                confrontos.add(new EstadoTorneio.ConfrontoResumo(i, a.getNome(), b.getNome(), concluido));
            }
        }

        String faseAtual = sessao.finalizado
                ? "Encerrado"
                : Torneio.nomeDaFase(sessao.chaveAtual.size());

        return new EstadoTorneio(
                sessao.id,
                faseAtual,
                sessao.indiceConfrontoAtual,
                totalConfrontos,
                sessao.finalizado,
                sessao.campeao == null ? null : sessao.campeao.getNome(),
                sessao.batalhaAtualId,
                podeTentarCaptura(sessao),
                participantesEstado,
                confrontos,
                eventos
        );
    }

    private static final class SessaoTorneio {
        private final String id;
        private final Torneio torneio;
        private List<Treinador> chaveAtual;
        private int indiceConfrontoAtual;
        private final List<Treinador> vencedoresDaRodada = new ArrayList<>();
        private String batalhaAtualId;
        private boolean finalizado;
        private Treinador campeao;
        private Treinador ultimoVencedor;
        private Treinador ultimoDerrotado;
        private boolean capturaTentadaNoUltimoConfronto;

        private SessaoTorneio(String id, Torneio torneio) {
            this.id = id;
            this.torneio = torneio;
            this.chaveAtual = new ArrayList<>(torneio.getParticipantes());
        }
    }
}
