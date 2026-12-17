package pokeucsal.model;

import pokeucsal.repository.RepositorioCapturas;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

public class Torneio {
    private static final Logger LOG = Logger.getLogger(Torneio.class.getName());

    private final List<Treinador> participantes;
    private final RegraDeCaptura regraDeCaptura;
    private final RepositorioCapturas repositorioCapturas;
    private final NotificadorCaptura notificadorCaptura;

    private final Map<Treinador, Integer> vitorias = new LinkedHashMap<>();
    private final Map<Treinador, String> situacao = new LinkedHashMap<>();

    public Torneio(List<Treinador> partes, RegraDeCaptura regraDeCaptura,
                   RepositorioCapturas repositorioCapturas, NotificadorCaptura notificadorCaptura) {
        if (partes == null || (partes.size() != 4 && partes.size() != 8)) {
            throw new IllegalArgumentException("O torneio exige 4 ou 8 treinadores.");
        }
        this.participantes = new ArrayList<>(partes);
        this.regraDeCaptura = regraDeCaptura;
        this.repositorioCapturas = repositorioCapturas;
        this.notificadorCaptura = notificadorCaptura;
        for (Treinador t : participantes) {
            vitorias.put(t, 0);
            situacao.put(t, "");
        }
    }

    public List<Treinador> getParticipantes() { return Collections.unmodifiableList(participantes); }
    public Map<Treinador, Integer> getVitorias() { return Collections.unmodifiableMap(vitorias); }
    public Map<Treinador, String> getSituacao() { return Collections.unmodifiableMap(situacao); }

    public void registrarResultadoConfronto(Treinador vencedor, Treinador derrotado, int tamanhoRodada) {
        vitorias.merge(vencedor, 1, Integer::sum);
        boolean finalDoTorneio = tamanhoRodada == 2;
        situacao.put(derrotado, finalDoTorneio ? "Vice-campeão" : "Eliminado: " + nomeDaFase(tamanhoRodada));
        if (finalDoTorneio) {
            situacao.put(vencedor, "Campeão");
        }
    }

    public boolean tentarCaptura(Treinador vencedor, Treinador derrotado) {
        if (vencedor.isCpu()) return false;
        Pokemon alvo = derrotado.getPokemon();
        boolean sucesso = regraDeCaptura.capturaTemSucesso(alvo);
        if (sucesso) {
            vencedor.capturar(alvo);
            try {
                repositorioCapturas.salvarCaptura(vencedor.getNome(), alvo.getNome());
            } catch (Exception e) {
                LOG.warning("Falha ao registrar captura: " + e.getMessage());
            }
            if (notificadorCaptura != null) {
                try {
                    notificadorCaptura.notificarCaptura(vencedor.getNome(), alvo.getNome());
                } catch (Exception e) {
                    LOG.warning("Falha ao notificar captura: " + e.getMessage());
                }
            }
        }
        return sucesso;
    }

    public void revitalizar(Treinador t) {
        for (Pokemon p : t.getEquipe()) {
            p.restaurar();
        }
    }

    public static String nomeDaFase(int tamanhoRodada) {
        return switch (tamanhoRodada) {
            case 2 -> "Final";
            case 4 -> "Semifinal";
            case 8 -> "Quartas de Final";
            default -> "Rodada de " + tamanhoRodada;
        };
    }
}
