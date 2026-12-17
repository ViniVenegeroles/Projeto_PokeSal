package pokeucsal.service;

import pokeucsal.dto.EventoBatalha;
import pokeucsal.dto.ResultadoAcaoTurno;
import pokeucsal.model.Bag;
import pokeucsal.model.Batalha;
import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.Golpe;
import pokeucsal.model.Pokemon;
import pokeucsal.model.ResultadoBatalha;
import pokeucsal.model.Treinador;
import pokeucsal.repository.RepositorioResultados;
import pokeucsal.repository.RepositorioResultadosMemoria;
import pokeucsal.repository.RepositorioSessoesMemoria;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Serviço de orquestração de batalhas (PvP, humano vs. máquina ou máquina vs. máquina),
 * gerenciando sessões, decisões por Strategy e emissão de eventos estruturados.
 */
public class BatalhaService {
    private static final int LIMITE_TURNOS_SIMULACAO = 200;

    private final RepositorioSessoesMemoria repositorioSessoes;
    private final RepositorioResultados repositorioResultados;
    private final ClimaTerrenoService climaTerrenoService;
    private final Clock clock;
    private final GeradorAleatorio gerador;
    private final PokemonFactory pokemonFactory;
    private final SessaoFactory sessaoFactory;
    private final DecisaoTurnoStrategy estrategiaHumana;
    private final DecisaoTurnoStrategy estrategiaCpu;

    private final Map<String, SessaoBatalha> sessoes = new ConcurrentHashMap<>();

    public BatalhaService(
            RepositorioSessoesMemoria repositorioSessoes,
            RepositorioResultados repositorioResultados,
            ClimaTerrenoService climaTerrenoService,
            Clock clock,
            GeradorAleatorio gerador
    ) {
        this(
                repositorioSessoes,
                repositorioResultados,
                climaTerrenoService,
                clock,
                gerador,
                new PokemonFactory(),
                new SessaoFactory(),
                new DecisaoHumanaStrategy(),
                new DecisaoCpuStrategy()
        );
    }

    public BatalhaService(
            RepositorioSessoesMemoria repositorioSessoes,
            RepositorioResultados repositorioResultados,
            ClimaTerrenoService climaTerrenoService,
            Clock clock,
            GeradorAleatorio gerador,
            PokemonFactory pokemonFactory,
            SessaoFactory sessaoFactory,
            DecisaoTurnoStrategy estrategiaHumana,
            DecisaoTurnoStrategy estrategiaCpu
    ) {
        this.repositorioSessoes = Objects.requireNonNull(repositorioSessoes, "RepositorioSessoesMemoria é obrigatório.");
        this.repositorioResultados = Objects.requireNonNull(repositorioResultados, "RepositorioResultados é obrigatório.");
        this.climaTerrenoService = Objects.requireNonNull(climaTerrenoService, "ClimaTerrenoService é obrigatório.");
        this.clock = Objects.requireNonNull(clock, "Clock é obrigatório.");
        this.gerador = Objects.requireNonNull(gerador, "GeradorAleatorio é obrigatório.");
        this.pokemonFactory = Objects.requireNonNull(pokemonFactory, "PokemonFactory é obrigatório.");
        this.sessaoFactory = Objects.requireNonNull(sessaoFactory, "SessaoFactory é obrigatório.");
        this.estrategiaHumana = Objects.requireNonNull(estrategiaHumana, "DecisaoHumanaStrategy é obrigatória.");
        this.estrategiaCpu = Objects.requireNonNull(estrategiaCpu, "DecisaoCpuStrategy é obrigatória.");
    }

    public EstadoBatalha iniciarBatalha(ConfiguracaoTreinador config1, ConfiguracaoTreinador config2) {
        Treinador t1 = pokemonFactory.criarTreinador(config1);
        Treinador t2 = pokemonFactory.criarTreinador(config2);
        return iniciarBatalha(t1, t2);
    }

    public EstadoBatalha iniciarBatalha(Treinador t1, Treinador t2) {
        if (t1 == null || t2 == null) {
            throw new IllegalArgumentException("Os dois treinadores são obrigatórios para iniciar a batalha.");
        }
        RegistroBatalhaEventos registro = sessaoFactory.criarRegistroEventos();
        Batalha batalha = sessaoFactory.criarBatalha(
                climaTerrenoService, clock, repositorioResultados, registro, gerador
        );
        batalha.prepararBatalha(t1, t2);

        String id = sessaoFactory.gerarSessaoId();
        SessaoBatalha sessao = new SessaoBatalha(id, batalha, t1, t2, registro);
        sessoes.put(id, sessao);
        repositorioSessoes.salvarBatalha(id, batalha);

        List<EventoBatalha> iniciais = List.of(
                new EventoBatalha("INICIO", "Batalha iniciada: " + t1.getNome() + " vs " + t2.getNome()
                        + " (" + batalha.getClimaAtual() + ").")
        );
        return construirEstado(sessao, null, iniciais);
    }

    public EstadoBatalha consultarEstado(String sessaoId) {
        SessaoBatalha sessao = buscarSessao(sessaoId);
        return construirEstado(sessao, sessao.ultimoResultadoAcao, List.of());
    }

    public EstadoBatalha executarTurno(String sessaoId, AcaoTurno acaoInformadaT1, AcaoTurno acaoInformadaT2) {
        SessaoBatalha sessao = buscarSessao(sessaoId);
        if (sessao.finalizada) {
            throw new IllegalStateException("A batalha já foi finalizada.");
        }

        Treinador t1 = sessao.t1;
        Treinador t2 = sessao.t2;
        Batalha batalha = sessao.batalha;

        AcaoTurno acao1 = estrategiaPara(t1).decidirAcao(t1, t2, batalha, acaoInformadaT1);
        AcaoTurno acao2 = estrategiaPara(t2).decidirAcao(t2, t1, batalha, acaoInformadaT2);

        String erroValidacao = validarAcao(t1, acao1);
        if (erroValidacao == null) {
            erroValidacao = validarAcao(t2, acao2);
        }
        if (erroValidacao != null) {
            ResultadoAcaoTurno falha = new ResultadoAcaoTurno(false, erroValidacao, List.of());
            sessao.ultimoResultadoAcao = falha;
            return construirEstado(sessao, falha, List.of());
        }

        sessao.registro.drenarEventos();
        List<EventoBatalha> eventosTurno = new ArrayList<>();

        Golpe golpe1 = prepararAcaoPreAtaque(t1, acao1, sessao, eventosTurno);
        Golpe golpe2 = prepararAcaoPreAtaque(t2, acao2, sessao, eventosTurno);

        ResultadoAcaoTurno resultadoRodada = batalha.resolverRodadaDeAtaques(t1, golpe1, t2, golpe2);
        eventosTurno.addAll(resultadoRodada.eventos());
        adicionarEventosDetalhadosRegistro(sessao.registro.drenarEventos(), eventosTurno);

        verificarFimOuSubstituicaoAutomatica(sessao, eventosTurno);

        ResultadoAcaoTurno resultadoConsolidado = new ResultadoAcaoTurno(
                true, resultadoRodada.mensagem(), eventosTurno
        );
        sessao.ultimoResultadoAcao = resultadoConsolidado;
        return construirEstado(sessao, resultadoConsolidado, eventosTurno);
    }

    public EstadoBatalha substituirPokemonDesmaiado(String sessaoId, int numeroTreinador, int indicePokemon) {
        SessaoBatalha sessao = buscarSessao(sessaoId);
        if (sessao.finalizada) {
            throw new IllegalStateException("A batalha já foi finalizada.");
        }
        Treinador treinador = switch (numeroTreinador) {
            case 1 -> sessao.t1;
            case 2 -> sessao.t2;
            default -> throw new IllegalArgumentException("Número de treinador inválido: " + numeroTreinador + " (use 1 ou 2).");
        };

        if (treinador.getPokemon().getHp() > 0) {
            throw new IllegalStateException("O Pokémon ativo de " + treinador.getNome() + " ainda está em combate.");
        }

        List<Pokemon> equipe = treinador.getEquipe();
        if (indicePokemon < 0 || indicePokemon >= equipe.size()) {
            throw new IllegalArgumentException("Índice de Pokémon inválido na equipe.");
        }
        Pokemon substituto = equipe.get(indicePokemon);
        if (substituto.getHp() <= 0) {
            throw new IllegalArgumentException("O Pokémon escolhido já está desmaiado.");
        }

        treinador.trocarPokemon(substituto);
        String msg = treinador.getNome() + " enviou " + substituto.getNome() + " para a arena!";
        List<EventoBatalha> eventos = List.of(new EventoBatalha("TROCA", msg));
        ResultadoAcaoTurno resultado = new ResultadoAcaoTurno(true, msg, eventos);
        sessao.ultimoResultadoAcao = resultado;
        return construirEstado(sessao, resultado, eventos);
    }

    public EstadoBatalha simularBatalhaCompleta(String sessaoId) {
        EstadoBatalha estado = consultarEstado(sessaoId);
        List<EventoBatalha> acumulado = new ArrayList<>(estado.eventos());
        int iteracoes = 0;
        while (!estado.finalizada()) {
            if (iteracoes++ >= LIMITE_TURNOS_SIMULACAO) {
                throw new IllegalStateException("Simulação excedeu o limite máximo de turnos.");
            }
            if (estado.aguardandoTrocaT1()) {
                estado = substituirPokemonDesmaiado(sessaoId, 1, primeiroIndiceVivo(buscarSessao(sessaoId).t1));
                acumulado.addAll(estado.eventos());
            }
            if (estado.aguardandoTrocaT2()) {
                estado = substituirPokemonDesmaiado(sessaoId, 2, primeiroIndiceVivo(buscarSessao(sessaoId).t2));
                acumulado.addAll(estado.eventos());
            }
            estado = executarTurno(sessaoId, null, null);
            acumulado.addAll(estado.eventos());
        }
        return new EstadoBatalha(
                estado.sessaoId(),
                estado.terrenoAtual(),
                estado.efeitoTerreno(),
                estado.turnoAtual(),
                estado.finalizada(),
                estado.aguardandoTrocaT1(),
                estado.aguardandoTrocaT2(),
                estado.treinador1(),
                estado.treinador2(),
                estado.ultimoResultadoAcao(),
                estado.resultadoFinal(),
                acumulado
        );
    }

    public List<ResultadoBatalha> listarHistoricoResultados() {
        if (repositorioResultados instanceof RepositorioResultadosMemoria memoria) {
            return memoria.listarTodos();
        }
        return List.of();
    }

    public void encerrarSessao(String sessaoId) {
        sessoes.remove(sessaoId);
        repositorioSessoes.removerBatalha(sessaoId);
    }

    private DecisaoTurnoStrategy estrategiaPara(Treinador treinador) {
        return treinador.isCpu() ? estrategiaCpu : estrategiaHumana;
    }

    private String validarAcao(Treinador treinador, AcaoTurno acao) {
        Pokemon ativo = treinador.getPokemon();
        return switch (acao.tipo()) {
            case GOLPE -> validarGolpe(treinador, ativo, acao.indiceGolpe());
            case ITEM -> validarItem(treinador, ativo, acao.item());
            case TROCAR_POKEMON -> validarTroca(treinador, ativo, acao.indicePokemon());
        };
    }

    private static String validarGolpe(Treinador treinador, Pokemon ativo, Integer indiceGolpe) {
        if (ativo.getHp() <= 0) {
            return ativo.getNome() + " está desmaiado e precisa ser substituído.";
        }
        Golpe[] golpes = ativo.getGolpes();
        if (indiceGolpe == null || golpes == null || indiceGolpe < 0 || indiceGolpe >= golpes.length) {
            return "Golpe inválido para " + treinador.getNome() + ".";
        }
        return null;
    }

    private static String validarItem(Treinador treinador, Pokemon ativo, Bag.ItemTipo item) {
        if (ativo.getHp() <= 0) {
            return ativo.getNome() + " está desmaiado e não pode usar itens.";
        }
        Bag bag = treinador.getBag();
        if (bag.getItensUsados() >= Bag.LIMITE_ITENS_BATALHA) {
            return "Limite máximo de " + Bag.LIMITE_ITENS_BATALHA + " itens atingido nesta batalha.";
        }
        int quantidade = switch (item) {
            case POTION -> bag.getPotion();
            case SUPER_POTION -> bag.getSuperPotion();
            case ANTIDOTO -> bag.getAntidoto();
            case SAL_SHARD -> bag.getSalShard();
        };
        if (quantidade <= 0) {
            return "Sem " + item + " disponível na mochila de " + treinador.getNome() + ".";
        }
        return null;
    }

    private static String validarTroca(Treinador treinador, Pokemon ativo, Integer indicePokemon) {
        List<Pokemon> equipe = treinador.getEquipe();
        if (indicePokemon == null || indicePokemon < 0 || indicePokemon >= equipe.size()) {
            return "Índice de Pokémon inválido na equipe de " + treinador.getNome() + ".";
        }
        Pokemon alvo = equipe.get(indicePokemon);
        if (alvo.getHp() <= 0) {
            return alvo.getNome() + " está desmaiado.";
        }
        if (alvo == ativo) {
            return alvo.getNome() + " já é o Pokémon ativo.";
        }
        return null;
    }

    private Golpe prepararAcaoPreAtaque(
            Treinador treinador,
            AcaoTurno acao,
            SessaoBatalha sessao,
            List<EventoBatalha> eventosTurno
    ) {
        return switch (acao.tipo()) {
            case GOLPE -> treinador.getPokemon().getGolpes()[acao.indiceGolpe()];
            case ITEM -> {
                ResultadoAcaoTurno resItem = treinador.getBag().usarItem(
                        acao.item(), treinador.getPokemon(), sessao.batalha, sessao.registro, treinador, gerador
                );
                eventosTurno.addAll(resItem.eventos());
                yield null;
            }
            case TROCAR_POKEMON -> {
                Pokemon novo = treinador.getEquipe().get(acao.indicePokemon());
                treinador.trocarPokemon(novo);
                eventosTurno.add(new EventoBatalha("TROCA", treinador.getNome() + " trocou para " + novo.getNome() + "!"));
                yield null;
            }
        };
    }

    private static void adicionarEventosDetalhadosRegistro(
            List<EventoBatalha> eventosRegistro,
            List<EventoBatalha> destino
    ) {
        for (EventoBatalha evento : eventosRegistro) {
            boolean duplicadoAtaqueOuItem = "ATAQUE".equals(evento.tipo()) || "ITEM".equals(evento.tipo());
            boolean duplicadaCuraTerreno = "TERRENO".equals(evento.tipo()) && evento.mensagem().endsWith("Cura Terreno.");
            if (!duplicadoAtaqueOuItem && !duplicadaCuraTerreno) {
                destino.add(evento);
            }
        }
    }

    private void verificarFimOuSubstituicaoAutomatica(SessaoBatalha sessao, List<EventoBatalha> eventosTurno) {
        Treinador t1 = sessao.t1;
        Treinador t2 = sessao.t2;
        boolean t1Vivo = temPokemonVivo(t1);
        boolean t2Vivo = temPokemonVivo(t2);

        if (!t1Vivo || !t2Vivo) {
            if (t1Vivo && t1.getPokemon().getHp() <= 0) {
                t1.trocarPokemon(t1.getEquipe().get(primeiroIndiceVivo(t1)));
            }
            if (t2Vivo && t2.getPokemon().getHp() <= 0) {
                t2.trocarPokemon(t2.getEquipe().get(primeiroIndiceVivo(t2)));
            }
            ResultadoBatalha resultadoFinal = sessao.batalha.finalizarBatalha(t1, t2);
            sessao.finalizada = true;
            sessao.resultadoFinal = resultadoFinal;
            eventosTurno.add(new EventoBatalha("FINAL", resultadoFinal.toString()));
            return;
        }

        autoSubstituirCpuSeNecessario(t1, eventosTurno);
        autoSubstituirCpuSeNecessario(t2, eventosTurno);
    }

    private static void autoSubstituirCpuSeNecessario(Treinador treinador, List<EventoBatalha> eventosTurno) {
        if (treinador.isCpu() && treinador.getPokemon().getHp() <= 0 && temPokemonVivo(treinador)) {
            Pokemon proximo = treinador.getEquipe().get(primeiroIndiceVivo(treinador));
            treinador.trocarPokemon(proximo);
            eventosTurno.add(new EventoBatalha("TROCA", treinador.getNome() + " enviou " + proximo.getNome() + "!"));
        }
    }

    private static boolean temPokemonVivo(Treinador treinador) {
        return treinador.getEquipe().stream().anyMatch(p -> p.getHp() > 0);
    }

    private static int primeiroIndiceVivo(Treinador treinador) {
        List<Pokemon> equipe = treinador.getEquipe();
        for (int i = 0; i < equipe.size(); i++) {
            if (equipe.get(i).getHp() > 0) {
                return i;
            }
        }
        return -1;
    }

    private SessaoBatalha buscarSessao(String sessaoId) {
        if (sessaoId == null || sessaoId.isBlank()) {
            throw new IllegalArgumentException("ID da sessão de batalha é obrigatório.");
        }
        SessaoBatalha sessao = sessoes.get(sessaoId);
        if (sessao == null) {
            throw new NoSuchElementException("Sessão de batalha não encontrada: " + sessaoId);
        }
        return sessao;
    }

    private EstadoBatalha construirEstado(
            SessaoBatalha sessao,
            ResultadoAcaoTurno ultimoResultado,
            List<EventoBatalha> eventos
    ) {
        boolean aguardandoT1 = !sessao.finalizada && sessao.t1.getPokemon().getHp() <= 0 && temPokemonVivo(sessao.t1);
        boolean aguardandoT2 = !sessao.finalizada && sessao.t2.getPokemon().getHp() <= 0 && temPokemonVivo(sessao.t2);
        String clima = sessao.batalha.getClimaAtual();
        return new EstadoBatalha(
                sessao.id,
                clima,
                climaTerrenoService.descreverEfeito(clima),
                sessao.batalha.getTurnosAtuais(),
                sessao.finalizada,
                aguardandoT1,
                aguardandoT2,
                EstadoBatalha.TreinadorEstado.de(sessao.t1),
                EstadoBatalha.TreinadorEstado.de(sessao.t2),
                ultimoResultado,
                sessao.resultadoFinal,
                eventos
        );
    }

    private static final class SessaoBatalha {
        private final String id;
        private final Batalha batalha;
        private final Treinador t1;
        private final Treinador t2;
        private final RegistroBatalhaEventos registro;
        private boolean finalizada;
        private ResultadoAcaoTurno ultimoResultadoAcao;
        private ResultadoBatalha resultadoFinal;

        private SessaoBatalha(
                String id,
                Batalha batalha,
                Treinador t1,
                Treinador t2,
                RegistroBatalhaEventos registro
        ) {
            this.id = id;
            this.batalha = batalha;
            this.t1 = t1;
            this.t2 = t2;
            this.registro = registro;
        }
    }
}
