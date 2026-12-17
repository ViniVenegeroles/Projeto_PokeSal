package pokeucsal.service;

import pokeucsal.model.Batalha;
import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.NotificadorCaptura;
import pokeucsal.model.RegistroBatalha;
import pokeucsal.model.RegraDeCaptura;
import pokeucsal.model.ServicoTerreno;
import pokeucsal.model.Torneio;
import pokeucsal.model.Treinador;
import pokeucsal.repository.RepositorioCapturas;
import pokeucsal.repository.RepositorioResultados;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

/**
 * Factory para criação de sessões e instâncias de domínio ({@link Batalha}, {@link Torneio}).
 */
public class SessaoFactory {

    public String gerarSessaoId() {
        return UUID.randomUUID().toString();
    }

    public RegistroBatalhaEventos criarRegistroEventos() {
        return new RegistroBatalhaEventos();
    }

    public Batalha criarBatalha(
            ServicoTerreno servicoTerreno,
            Clock clock,
            RepositorioResultados repositorioResultados,
            RegistroBatalha registro,
            GeradorAleatorio gerador
    ) {
        return new Batalha(servicoTerreno, clock, repositorioResultados, registro, gerador);
    }

    public Torneio criarTorneio(
            List<Treinador> participantes,
            RegraDeCaptura regraDeCaptura,
            RepositorioCapturas repositorioCapturas,
            NotificadorCaptura notificadorCaptura
    ) {
        return new Torneio(participantes, regraDeCaptura, repositorioCapturas, notificadorCaptura);
    }
}
