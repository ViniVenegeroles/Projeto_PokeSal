export class ApiClientError extends Error {
    constructor(status, erro, mensagem) {
        super(mensagem);
        this.status = status;
        this.erro = erro;
    }
}
function resolverBaseUrl() {
    if (window.location.protocol === "file:") {
        return "http://localhost:8080";
    }
    return "";
}
export async function requestJson(path, options = {}) {
    const url = `${resolverBaseUrl()}${path}`;
    const headers = new Headers(options.headers ?? {});
    if (options.body !== undefined && !headers.has("Content-Type")) {
        headers.set("Content-Type", "application/json");
    }
    headers.set("Accept", "application/json");
    let response;
    try {
        response = await fetch(url, { ...options, headers });
    }
    catch (err) {
        const detalhe = err instanceof Error ? err.message : "Erro de rede";
        throw new ApiClientError(0, "FalhaConexao", `Não foi possível conectar ao servidor (${detalhe}).`);
    }
    const texto = await response.text();
    let dados = null;
    if (texto.trim().length > 0) {
        try {
            dados = JSON.parse(texto);
        }
        catch {
            dados = null;
        }
    }
    if (!response.ok) {
        const erroApi = dados;
        throw new ApiClientError(erroApi?.status ?? response.status, erroApi?.erro ?? "ErroHttp", erroApi?.mensagem ?? `Erro HTTP ${response.status}`);
    }
    return dados;
}
