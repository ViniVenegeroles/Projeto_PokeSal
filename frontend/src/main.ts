import { batalhaApi } from "./api/batalhaApi.js";
import { capturaApi } from "./api/capturaApi.js";
import { catalogoApi } from "./api/catalogoApi.js";
import { appStore } from "./state/appState.js";
import { TelaAtiva } from "./types.js";
import { renderArenaView } from "./ui/arenaView.js";
import { renderCapturaView } from "./ui/capturaView.js";
import { el, executarAcao, limpar } from "./ui/dom.js";
import { renderMenuView } from "./ui/menuView.js";
import { renderTorneioView } from "./ui/torneioView.js";

const viewMenu = document.getElementById("view-menu") as HTMLElement;
const viewArena = document.getElementById("view-arena") as HTMLElement;
const viewTorneio = document.getElementById("view-torneio") as HTMLElement;
const viewCaptura = document.getElementById("view-captura") as HTMLElement;
const bannerEl = document.getElementById("global-banner") as HTMLElement;
const terrenoNomeEl = document.getElementById("header-terreno-nome") as HTMLElement;
const terrenoEfeitoEl = document.getElementById("header-terreno-efeito") as HTMLElement;

const navMenu = document.getElementById("nav-menu") as HTMLButtonElement;
const navArena = document.getElementById("nav-arena") as HTMLButtonElement;
const navTorneio = document.getElementById("nav-torneio") as HTMLButtonElement;
const navCaptura = document.getElementById("nav-captura") as HTMLButtonElement;

function configurarNavegacao(): void {
    const navegar = (tela: TelaAtiva) => appStore.setState({ tela });
    navMenu.addEventListener("click", () => navegar("menu"));
    navArena.addEventListener("click", () => navegar("arena"));
    navTorneio.addEventListener("click", () => navegar("torneio"));
    navCaptura.addEventListener("click", () => navegar("captura"));
}

function render(): void {
    const state = appStore.getState();

    // Header terreno
    if (state.batalha) {
        terrenoNomeEl.textContent = state.batalha.terrenoAtual;
        terrenoEfeitoEl.textContent = state.batalha.efeitoTerreno;
    } else if (state.terrenos) {
        terrenoNomeEl.textContent = state.terrenos.terrenoAtual;
        terrenoEfeitoEl.textContent = state.terrenos.efeitoAtual;
    }

    // Navegação
    navArena.disabled = state.batalha === null;
    navTorneio.disabled = state.torneio === null;
    navMenu.classList.toggle("active", state.tela === "menu");
    navArena.classList.toggle("active", state.tela === "arena");
    navTorneio.classList.toggle("active", state.tela === "torneio");
    navCaptura.classList.toggle("active", state.tela === "captura");

    // Banner global
    limpar(bannerEl);
    if (state.banner) {
        bannerEl.className = `banner ${
            state.banner.tipo === "error"
                ? "banner-error"
                : state.banner.tipo === "success"
                  ? "banner-success"
                  : ""
        }`;
        bannerEl.appendChild(el("span", undefined, state.banner.texto));
        const btnFechar = el("button", "btn btn-secondary", "Fechar");
        btnFechar.type = "button";
        btnFechar.addEventListener("click", () => appStore.setState({ banner: null }));
        bannerEl.appendChild(btnFechar);
    } else {
        bannerEl.className = "banner hidden";
    }

    // Visibilidade das telas
    viewMenu.classList.toggle("hidden", state.tela !== "menu");
    viewArena.classList.toggle("hidden", state.tela !== "arena");
    viewTorneio.classList.toggle("hidden", state.tela !== "torneio");
    viewCaptura.classList.toggle("hidden", state.tela !== "captura");

    if (state.tela === "menu") {
        renderMenuView(viewMenu);
    } else if (state.tela === "arena") {
        renderArenaView(viewArena);
    } else if (state.tela === "torneio") {
        renderTorneioView(viewTorneio);
    } else if (state.tela === "captura") {
        renderCapturaView(viewCaptura);
    }
}

async function inicializar(): Promise<void> {
    configurarNavegacao();
    appStore.subscribe(render);
    render();

    await executarAcao(async () => {
        const [catalogo, terrenos, historico, capturas] = await Promise.all([
            catalogoApi.listarPokemons(),
            catalogoApi.listarTerrenos(),
            batalhaApi.listarHistorico(),
            capturaApi.listarPorTreinador(appStore.getState().treinadorConsultaCaptura)
        ]);
        appStore.setState({
            catalogo,
            terrenos,
            historicoResultados: historico,
            capturasConsulta: capturas.capturas
        });
    });
}

void inicializar();
