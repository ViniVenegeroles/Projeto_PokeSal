package pokeucsal.controller;

import com.sun.net.httpserver.HttpServer;
import pokeucsal.ClienteClimaOpenMeteo;
import pokeucsal.ServicoTerrenoClima;
import pokeucsal.model.GeradorAleatorio;
import pokeucsal.model.GeradorAleatorioPadrao;
import pokeucsal.model.RegraDeCaptura;
import pokeucsal.model.RegraDeCapturaPadrao;
import pokeucsal.repository.RepositorioCapturasMemoria;
import pokeucsal.repository.RepositorioResultadosMemoria;
import pokeucsal.repository.RepositorioSessoesMemoria;
import pokeucsal.service.BatalhaService;
import pokeucsal.service.CapturaService;
import pokeucsal.service.ClimaTerrenoService;
import pokeucsal.service.PokemonFactory;
import pokeucsal.service.TorneioService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;

/**
 * Servidor HTTP nativo ({@link HttpServer}) que expõe a API REST/JSON do PokeUCSAL.
 */
public class PokeSalHttpServer {
    private final HttpServer server;

    public PokeSalHttpServer(
            int port,
            BatalhaService batalhaService,
            TorneioService torneioService,
            CapturaService capturaService,
            ClimaTerrenoService climaTerrenoService,
            PokemonFactory pokemonFactory
    ) throws IOException {
        this(
                port,
                batalhaService,
                torneioService,
                capturaService,
                climaTerrenoService,
                pokemonFactory,
                detectarFrontendPadrao()
        );
    }

    public PokeSalHttpServer(
            int port,
            BatalhaService batalhaService,
            TorneioService torneioService,
            CapturaService capturaService,
            ClimaTerrenoService climaTerrenoService,
            PokemonFactory pokemonFactory,
            Path frontendDir
    ) throws IOException {
        Objects.requireNonNull(batalhaService, "BatalhaService é obrigatório.");
        Objects.requireNonNull(torneioService, "TorneioService é obrigatório.");
        Objects.requireNonNull(capturaService, "CapturaService é obrigatório.");
        Objects.requireNonNull(climaTerrenoService, "ClimaTerrenoService é obrigatório.");
        Objects.requireNonNull(pokemonFactory, "PokemonFactory é obrigatório.");

        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.createContext(CatalogoController.BASE_PATH,
                new CatalogoController(pokemonFactory, climaTerrenoService));
        this.server.createContext(BatalhaController.BASE_PATH,
                new BatalhaController(batalhaService, pokemonFactory));
        this.server.createContext(CapturaController.BASE_PATH,
                new CapturaController(capturaService, pokemonFactory));
        this.server.createContext(TorneioController.BASE_PATH,
                new TorneioController(torneioService, pokemonFactory));
        if (frontendDir != null && Files.isDirectory(frontendDir)) {
            this.server.createContext("/", new StaticFileHandler(frontendDir));
        }
    }

    private static Path detectarFrontendPadrao() {
        Path frontend = Path.of("frontend");
        return Files.isDirectory(frontend) ? frontend : null;
    }

    public static PokeSalHttpServer criarPadrao(int port) throws IOException {
        Clock clock = Clock.systemDefaultZone();
        GeradorAleatorio gerador = new GeradorAleatorioPadrao();
        RepositorioSessoesMemoria sessoes = new RepositorioSessoesMemoria();
        RepositorioResultadosMemoria resultados = new RepositorioResultadosMemoria();
        RepositorioCapturasMemoria capturas = new RepositorioCapturasMemoria();

        ClimaTerrenoService climaTerrenoService = new ClimaTerrenoService(
                new ServicoTerrenoClima(new ClienteClimaOpenMeteo())
        );
        PokemonFactory pokemonFactory = new PokemonFactory();
        BatalhaService batalhaService = new BatalhaService(
                sessoes, resultados, climaTerrenoService, clock, gerador
        );
        RegraDeCaptura regraDeCaptura = new RegraDeCapturaPadrao(gerador);
        CapturaService capturaService = new CapturaService(regraDeCaptura, capturas);
        TorneioService torneioService = new TorneioService(
                sessoes, batalhaService, capturaService, regraDeCaptura, capturas, null, gerador
        );

        return new PokeSalHttpServer(
                port,
                batalhaService,
                torneioService,
                capturaService,
                climaTerrenoService,
                pokemonFactory
        );
    }

    public void start() {
        server.start();
    }

    public void stop(int delaySeconds) {
        server.stop(delaySeconds);
    }

    public int getPort() {
        return server.getAddress().getPort();
    }
}
