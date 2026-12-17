# PokeUCSAL — Arquitetura Web

Aplicação Java 17 de batalhas e torneios de Pokésals refatorada para uma arquitetura em camadas com API HTTP/JSON nativa (`com.sun.net.httpserver.HttpServer`) e frontend modular em HTML, CSS e TypeScript puro.

## Contexto Acadêmico e Autores

Projeto desenvolvido no curso de **Engenharia de Software** da **Universidade Católica do Salvador (UCSal)**, sob orientação do professor **Pedro Arthur** na disciplina de **Testes e qualidade de software**.

A aplicação nasceu como um jogo de console em Java e foi evoluída e refatorada para uma arquitetura em camadas com testes automatizados (JUnit 5, Mockito), análise de cobertura (JaCoCo) e interface web em HTML, CSS e TypeScript puro.

### Equipe
- **Vinicius Barbosa Venegeroles Dos Santos** — [@ViniVenegeroles](https://github.com/ViniVenegeroles)
- **Rodrigo Costa** — [@LeAladdim](https://github.com/LeAladdim)

---

## Arquitetura em Camadas

### Backend (`src/main/java/pokeucsal`)
- **`pokeucsal.model`**: Entidades e regras de domínio puras (cálculo de dano, vantagens elementais, status, efeitos de terreno, uso manual de itens na mochila, captura e progressão de torneio), desacopladas de entrada/saída de console (`Pokemon`, `TipoPoke`, `Golpe`, `Bag`, `Treinador`, `Batalha`, `Torneio`, `Terrenos`, `RegraDeCapturaPadrao`).
- **`pokeucsal.dto`**: Contratos imutáveis (`record`) para transferência de estado e eventos (`PokemonStatusDto`, `BagResumoDto`, `EventoBatalha`, `ResultadoAcaoTurno`).
- **`pokeucsal.repository`**: Catálogo inicial e armazenamento em memória de sessões, resultados e capturas (`CatalogoPokemon`, `RepositorioSessoesMemoria`, `RepositorioResultadosMemoria`, `RepositorioCapturasMemoria`).
- **`pokeucsal.service`**: Orquestração de casos de uso e sessões (`BatalhaService`, `TorneioService`, `CapturaService`, `ClimaTerrenoService`), aplicando `Strategy` (`DecisaoTurnoStrategy`, `EstrategiaTerreno`) e `Factory` (`PokemonFactory`, `SessaoFactory`).
- **`pokeucsal.controller`**: Exposição REST/JSON sobre `HttpServer` com CORS, serialização JSON própria (`JsonCodec`), tratamento uniforme de erros (`400`/`404`/`405`/`500` em `ErroApi`) e entrega de arquivos estáticos (`PokeSalHttpServer`, `CatalogoController`, `BatalhaController`, `CapturaController`, `TorneioController`, `StaticFileHandler`).
- **`pokeucsal` (raiz)**: Ponto de entrada `Main` e integração climática externa (`ClienteClimaOpenMeteo`, `ServicoTerrenoClima`).

### Frontend (`frontend/`)
- Construído em HTML, CSS modular (`styles/`) e TypeScript puro (`src/`), compilado para JavaScript ES2020 em `frontend/dist/`:
  - `frontend/src/api/`: Clientes HTTP tipados (`httpClient.ts`, `catalogoApi.ts`, `batalhaApi.ts`, `capturaApi.ts`, `torneioApi.ts`).
  - `frontend/src/state/`: Gerenciamento centralizado de estado (`appState.ts`).
  - `frontend/src/ui/`: Módulos de tela e renderização (`menuView.ts`, `arenaView.ts`, `torneioView.ts`, `capturaView.ts`, `dom.ts`).

---

## Endpoints Principais da API

- **Catálogo e Terreno**: `GET /api/catalogo/pokemons`, `GET /api/catalogo/terrenos`
- **Batalhas**: `POST /api/batalhas`, `GET /api/batalhas/{id}`, `DELETE /api/batalhas/{id}`, `GET /api/batalhas/historico`, `POST /api/batalhas/{id}/turnos`, `POST /api/batalhas/{id}/substituicao`, `POST /api/batalhas/{id}/simular`
- **Capturas**: `POST /api/capturas`, `GET /api/capturas?treinador={nome}`, `GET /api/capturas/{treinador}`
- **Torneios**: `POST /api/torneios`, `GET /api/torneios/{id}`, `DELETE /api/torneios/{id}`, `POST /api/torneios/{id}/confrontos/proximo`, `POST /api/torneios/{id}/confrontos/atual/turnos`, `POST /api/torneios/{id}/confrontos/atual/substituicao`, `POST /api/torneios/{id}/confrontos/atual/simular`, `POST /api/torneios/{id}/captura`, `POST /api/torneios/{id}/participantes/troca`

---

## Como Executar Localmente

### Pré-requisitos
- Java 17+ (JDK configurado no `PATH` / `JAVA_HOME`)
- Maven 3.x
- Node.js + npm (apenas caso altere e recompile os arquivos TypeScript em `frontend/src`)

### 1. Compilar o Frontend (opcional se `frontend/dist/` já estiver gerado)
```bash
npm --prefix frontend install
npm --prefix frontend run build
```

### 2. Compilar e iniciar o servidor Java (API + Frontend em `localhost:8080`)
```bash
mvn compile
java -cp target/classes pokeucsal.Main
```
*(Para usar outra porta, defina a variável de ambiente `PORT` antes de executar `pokeucsal.Main`.)*

Acesse no navegador:
- **Aplicação Web**: `http://localhost:8080`
- **Exemplo de endpoint JSON**: `http://localhost:8080/api/catalogo/pokemons`

---

## Como Rodar Testes e Verificar Cobertura

Execute a suíte JUnit 5 + Mockito e a verificação de cobertura do JaCoCo (mínimo configurado no `pom.xml`: 80% de linhas e 70% de branches):
```bash
mvn verify
```
O relatório HTML de cobertura é gerado em `target/site/jacoco/index.html`.

---

## Documentação e Javadoc

- **Javadoc online (GitHub Pages)**: [Acessar Javadoc](https://vinivenegeroles.github.io/Projeto_PokeSal/javadoc/)
- **Javadoc atual**: gerado em [`javadoc/index.html`](javadoc/index.html) a partir de `src/main/java` (`pokeucsal`, `model`, `dto`, `repository`, `service`, `controller`).
- **Documentos históricos (`Doc/`)**: os arquivos dentro de `Doc/` pertencem às etapas anteriores do projeto (Unidade 01 e Unidade 02) e são mantidos apenas como registro histórico.
