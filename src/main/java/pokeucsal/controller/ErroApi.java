package pokeucsal.controller;

/**
 * Resposta de erro padronizada em JSON para os endpoints HTTP.
 */
public record ErroApi(int status, String erro, String mensagem) {
}
