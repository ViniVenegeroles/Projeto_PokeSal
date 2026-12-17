import {
    CapturasTreinadorResposta,
    ConfiguracaoTreinador,
    ResultadoCaptura
} from "../types.js";
import { requestJson } from "./httpClient.js";

export const capturaApi = {
    tentarCaptura(
        treinador: ConfiguracaoTreinador,
        numeroPokemonAlvo: number
    ): Promise<ResultadoCaptura> {
        return requestJson<ResultadoCaptura>("/api/capturas", {
            method: "POST",
            body: JSON.stringify({ treinador, numeroPokemonAlvo })
        });
    },

    listarPorTreinador(treinador: string): Promise<CapturasTreinadorResposta> {
        return requestJson<CapturasTreinadorResposta>(
            `/api/capturas/${encodeURIComponent(treinador)}`
        );
    }
};
