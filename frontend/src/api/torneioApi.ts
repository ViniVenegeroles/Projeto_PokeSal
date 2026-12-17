import {
    AcaoTurnoPayload,
    ConfiguracaoTreinador,
    EstadoBatalha,
    EstadoTorneio,
    ResultadoCaptura
} from "../types.js";
import { requestJson } from "./httpClient.js";

export const torneioApi = {
    criar(
        participantes: ConfiguracaoTreinador[],
        totalParticipantes: 4 | 8,
        preencherComCpu: boolean
    ): Promise<EstadoTorneio> {
        return requestJson<EstadoTorneio>("/api/torneios", {
            method: "POST",
            body: JSON.stringify({
                participantes,
                totalParticipantes,
                preencherComCpu
            })
        });
    },

    consultar(id: string): Promise<EstadoTorneio> {
        return requestJson<EstadoTorneio>(`/api/torneios/${encodeURIComponent(id)}`);
    },

    iniciarProximoConfronto(id: string): Promise<EstadoTorneio> {
        return requestJson<EstadoTorneio>(
            `/api/torneios/${encodeURIComponent(id)}/confrontos/proximo`,
            { method: "POST" }
        );
    },

    executarTurnoConfronto(
        id: string,
        acaoT1: AcaoTurnoPayload | null,
        acaoT2: AcaoTurnoPayload | null
    ): Promise<EstadoBatalha> {
        return requestJson<EstadoBatalha>(
            `/api/torneios/${encodeURIComponent(id)}/confrontos/atual/turnos`,
            {
                method: "POST",
                body: JSON.stringify({ acaoT1, acaoT2 })
            }
        );
    },

    substituirPokemonConfronto(
        id: string,
        numeroTreinador: 1 | 2,
        indicePokemon: number
    ): Promise<EstadoBatalha> {
        return requestJson<EstadoBatalha>(
            `/api/torneios/${encodeURIComponent(id)}/confrontos/atual/substituicao`,
            {
                method: "POST",
                body: JSON.stringify({ numeroTreinador, indicePokemon })
            }
        );
    },

    simularConfrontoAtual(id: string): Promise<EstadoTorneio> {
        return requestJson<EstadoTorneio>(
            `/api/torneios/${encodeURIComponent(id)}/confrontos/atual/simular`,
            { method: "POST" }
        );
    },

    tentarCapturaPosConfronto(id: string): Promise<ResultadoCaptura> {
        return requestJson<ResultadoCaptura>(
            `/api/torneios/${encodeURIComponent(id)}/captura`,
            { method: "POST" }
        );
    },

    trocarTitular(
        id: string,
        nomeTreinador: string,
        indiceEquipe: number
    ): Promise<EstadoTorneio> {
        return requestJson<EstadoTorneio>(
            `/api/torneios/${encodeURIComponent(id)}/participantes/troca`,
            {
                method: "POST",
                body: JSON.stringify({ nomeTreinador, indiceEquipe })
            }
        );
    },

    encerrar(id: string): Promise<{ encerrada: boolean; sessaoId: string }> {
        return requestJson<{ encerrada: boolean; sessaoId: string }>(
            `/api/torneios/${encodeURIComponent(id)}`,
            { method: "DELETE" }
        );
    }
};
