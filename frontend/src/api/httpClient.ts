import { ErroApi } from "../types.js";

export class ApiClientError extends Error {
    public readonly status: number;
    public readonly erro: string;

    constructor(status: number, erro: string, mensagem: string) {
        super(mensagem);
        this.status = status;
        this.erro = erro;
    }
}

function resolverBaseUrl(): string {
    if (window.location.protocol === "file:") {
        return "http://localhost:8080";
    }
    return "";
}

export async function requestJson<T>(
    path: string,
    options: RequestInit = {}
): Promise<T> {
    const url = `${resolverBaseUrl()}${path}`;
    const headers = new Headers(options.headers ?? {});
    if (options.body !== undefined && !headers.has("Content-Type")) {
        headers.set("Content-Type", "application/json");
    }
    headers.set("Accept", "application/json");

    let response: Response;
    try {
        response = await fetch(url, { ...options, headers });
    } catch (err) {
        const detalhe = err instanceof Error ? err.message : "Erro de rede";
        throw new ApiClientError(
            0,
            "FalhaConexao",
            `Não foi possível conectar ao servidor (${detalhe}).`
        );
    }

    const texto = await response.text();
    let dados: unknown = null;
    if (texto.trim().length > 0) {
        try {
            dados = JSON.parse(texto);
        } catch {
            dados = null;
        }
    }

    if (!response.ok) {
        const erroApi = dados as Partial<ErroApi> | null;
        throw new ApiClientError(
            erroApi?.status ?? response.status,
            erroApi?.erro ?? "ErroHttp",
            erroApi?.mensagem ?? `Erro HTTP ${response.status}`
        );
    }

    return dados as T;
}
