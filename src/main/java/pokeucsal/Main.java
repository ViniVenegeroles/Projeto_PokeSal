package pokeucsal;

import pokeucsal.controller.PokeSalHttpServer;

import java.io.IOException;
import java.util.logging.Logger;

/**
 * Ponto de entrada web do PokeUCSAL, inicializando o servidor HTTP/JSON e arquivos estáticos.
 */
public class Main {
    private static final Logger LOG = Logger.getLogger(Main.class.getName());
    private static final int PORTA_PADRAO = 8080;

    public static void main(String[] args) throws IOException {
        int porta = PORTA_PADRAO;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.isBlank()) {
            porta = Integer.parseInt(envPort.trim());
        }
        PokeSalHttpServer server = PokeSalHttpServer.criarPadrao(porta);
        server.start();
        LOG.info("PokeUCSAL Web ativo em http://localhost:" + server.getPort());
    }
}
