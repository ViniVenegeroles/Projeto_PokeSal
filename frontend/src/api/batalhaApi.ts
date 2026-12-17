import {
    AcaoTurnoPayload,
    ConfiguracaoTreinador,
    EstadoBatalha,
    ResultadoBatalha
} from "../types.js";
import { requestJson } from "./httpClient.js";

export const batalhaApi = {
    iniciar(
        treinador1: ConfiguracaoTreinador,
        treinador2: ConfiguracaoTreinador
    ): Promise<EstadoBatalha> {
        return requestJson<EstadoBatalha>("/api/batalhas", {
            method: "POST",
            body: JSON.stringify({ treinador1, treinador2 })
        });
    },

    consultar(id: string): Promise<EstadoBatalha> {
        return requestJson<EstadoBatalha>(`/api/batalhas/${encodeURIComponent(id)}`);
    },

    executarTurno(
        id: string,
        acaoT1: AcaoTurnoPayload | null,
        acaoT2: AcaoTurnoPayload | null
    ): Promise<EstadoBatalha> {
        return requestJson<EstadoBatalha>(
            `/api/batalhas/${encodeURIComponent(id)}/turnos`,
            {
                method: "POST",
                body: JSON.stringify({ acaoT1, acaoT2 })
            }
        );
    },

    substituirPokemon(
        id: string,
        numeroTreinador: 1 | 2,
        indicePokemon: number
    ): Promise<EstadoBatalha> {
        return requestJson<EstadoBatalha>(
            `/api/batalhas/${encodeURIComponent(id)}/substituicao`,
            {
                method: "POST",
                body: JSON.stringify({ numeroTreinador, indicePokemon })
            }
        );
    },

    simularCompleta(id: string): Promise<EstadoBatalha> {
        return requestJson<EstadoBatalha>(
            `/api/batalhas/${encodeURIComponent(id)}/simular`,
            { method: "POST" }
        );
    },

    async listarHistorico(): Promise<ResultadoBatalha[]> {
        const res = await requestJson<{ resultados: ResultadoBatalha[] }>(
            "/api/batalhas/historico"
        );
        return res.resultados;
    },

    encerrar(id: string): Promise<{ encerrada: boolean; sessaoId: string }> {
        return requestJson<{ encerrada: boolean; sessaoId: string }>(
            `/api/batalhas/${encodeURIComponent(id)}`,
            { method: "DELETE" }
        );
    }
};
