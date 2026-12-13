package pokeucsal.model;

import pokeucsal.dto.EventoBatalha;
import pokeucsal.dto.ResultadoAcaoTurno;
import pokeucsal.repository.RepositorioResultados;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

public class Batalha {
    private static final Logger LOG = Logger.getLogger(Batalha.class.getName());
    private static final double CURA_CANTEIRO = 0.05;

    private final ServicoTerreno servicoTerreno;
    private final Clock clock;
    private final RepositorioResultados repositorio;
    private final RegistroBatalha registro;
    private final GeradorAleatorio gerador;

    private String climaAtual;
    private int turnosAtuais;

    public Batalha(ServicoTerreno st, Clock ck, RepositorioResultados rep, RegistroBatalha reg, GeradorAleatorio ger) {
        this.servicoTerreno = st;
        this.clock = ck;
        this.repositorio = rep;
        this.registro = reg;
        this.gerador = ger;
        this.climaAtual = consultarTerreno();
    }

    public String getClimaAtual() { return climaAtual; }
    public int getTurnosAtuais() { return turnosAtuais; }

    private String consultarTerreno() {
        try {
            String terreno = servicoTerreno.obterTerrenoAtual(clock);
            return (terreno == null || terreno.isEmpty()) ? Terrenos.NEUTRO : terreno;
        } catch (RuntimeException e) {
            LOG.warning("Falha ao consultar o serviço de terreno: " + e.getMessage());
            return Terrenos.NEUTRO;
        }
    }

    private static int sortearIndice(GeradorAleatorio ger, int tamanho) {
        int indice = (int) (ger.sortearChance() * tamanho);
        return Math.max(0, Math.min(indice, tamanho - 1));
    }

    public void prepararBatalha(Treinador t1, Treinador t2) {
        t1.getBag().resetarUsoBatalha();
        t2.getBag().resetarUsoBatalha();
        turnosAtuais = 0;
        this.climaAtual = consultarTerreno();
    }

    public String mudarTerrenoSalShard(RegistroBatalha registro, GeradorAleatorio gerador) {
        List<String> opcoes = new ArrayList<>(Terrenos.disponiveis(Terrenos.ehDia(clock)));
        opcoes.remove(this.climaAtual);
        this.climaAtual = opcoes.get(sortearIndice(gerador, opcoes.size()));
        registro.registrarEfeitoTerreno("Campo", "Sal Shard ativou: " + climaAtual);
        return this.climaAtual;
    }

    private void curarPeloTerreno(Pokemon p, List<EventoBatalha> eventos) {
        if (p.getTipo().getNomeTipo().equals("Planta") && p.getHp() > 0) {
            p.curar(CURA_CANTEIRO);
            registro.registrarEfeitoTerreno(p.getNome(), "Cura Terreno");
            eventos.add(new EventoBatalha("TERRENO", "O Canteiro Central restaurou a vida de " + p.getNome() + "!"));
        }
    }

    public List<EventoBatalha> processarFimDeTurno(Pokemon p1, Pokemon p2) {
        List<EventoBatalha> eventos = new ArrayList<>();
        if (p1.getHp() > 0) p1.processarStatusFimDeTurno(registro);
        if (p2.getHp() > 0) p2.processarStatusFimDeTurno(registro);
        if (Terrenos.CANTEIRO_CENTRAL.equals(climaAtual)) {
            curarPeloTerreno(p1, eventos);
            curarPeloTerreno(p2, eventos);
        }
        return eventos;
    }

    public ResultadoAcaoTurno resolverRodadaDeAtaques(Treinador t1, Golpe g1, Treinador t2, Golpe g2) {
        Pokemon p1 = t1.getPokemon();
        Pokemon p2 = t2.getPokemon();
        turnosAtuais++;
        List<EventoBatalha> eventos = new ArrayList<>();

        if (g1 != null && g2 != null) {
            Treinador primeiro = (p1.getSpd() >= p2.getSpd()) ? t1 : t2;
            Treinador segundo = (primeiro == t1) ? t2 : t1;
            Golpe gP = (primeiro == t1) ? g1 : g2;
            Golpe gS = (primeiro == t1) ? g2 : g1;

            eventos.add(new EventoBatalha("TURNO", primeiro.getPokemon().getNome() + " é mais rápido e toma a frente!"));
            gP.executar(primeiro.getPokemon(), segundo.getPokemon(), climaAtual, gerador, registro);
            eventos.add(new EventoBatalha("GOLPE", primeiro.getPokemon().getNome() + " usou " + gP.getNome() + "."));

            if (segundo.getPokemon().getHp() > 0) {
                gS.executar(segundo.getPokemon(), primeiro.getPokemon(), climaAtual, gerador, registro);
                eventos.add(new EventoBatalha("GOLPE", segundo.getPokemon().getNome() + " contra-atacou com " + gS.getNome() + "."));
            } else {
                eventos.add(new EventoBatalha("DESMAIO", segundo.getPokemon().getNome() + " desmaiou antes de conseguir atacar!"));
            }
        } else if (g1 != null) {
            g1.executar(p1, p2, climaAtual, gerador, registro);
            eventos.add(new EventoBatalha("GOLPE", p1.getNome() + " usou " + g1.getNome() + "."));
        } else if (g2 != null) {
            g2.executar(p2, p1, climaAtual, gerador, registro);
            eventos.add(new EventoBatalha("GOLPE", p2.getNome() + " usou " + g2.getNome() + "."));
        }

        eventos.addAll(processarFimDeTurno(p1, p2));
        return new ResultadoAcaoTurno(true, "Turno " + turnosAtuais + " concluído.", eventos);
    }

    public Golpe escolherGolpeAleatorio(Pokemon p) {
        Golpe[] golpes = p.getGolpes();
        if (golpes == null || golpes.length == 0) {
            throw new IllegalStateException("O Pokémon não possui golpes disponíveis.");
        }
        return golpes[sortearIndice(gerador, golpes.length)];
    }

    public ResultadoBatalha finalizarBatalha(Treinador t1, Treinador t2) {
        Pokemon p1 = t1.getPokemon();
        Pokemon p2 = t2.getPokemon();

        boolean t1Venceu;
        if (p1.getHp() > 0) t1Venceu = true;
        else if (p2.getHp() > 0) t1Venceu = false;
        else t1Venceu = p1.getSpd() >= p2.getSpd();

        Treinador vencedor = t1Venceu ? t1 : t2;
        Treinador perdedor = t1Venceu ? t2 : t1;
        ResultadoBatalha resultado = new ResultadoBatalha(
                vencedor.getNome(),
                perdedor.getNome(),
                turnosAtuais,
                vencedor.getPokemon().getNome(),
                perdedor.getPokemon().getNome()
        );
        try {
            repositorio.salvarResultado(resultado);
        } catch (Exception e) {
            LOG.warning("Falha ao salvar o resultado da batalha (" + resultado + "): " + e.getMessage());
        }
        return resultado;
    }
}
