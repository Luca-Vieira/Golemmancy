# Golemmancy

Mod de golems modulares para **Minecraft 1.21.1** com **NeoForge**.

**Dependência obrigatória:** [GeckoLib](https://modrinth.com/mod/geckolib) **4.9.3** ou mais nova, instalada junto com o Golemmancy (no cliente e no servidor). Ela anima as estruturas e a Golem Mãe.

- **O que é o mod, estado atual e roteiro:** [docs/PROJETO.md](docs/PROJETO.md)
- **Design detalhado de cada sistema:** [docs/PLANO.md](docs/PLANO.md)
- **Perguntas de design em aberto:** [docs/DUVIDAS.md](docs/DUVIDAS.md) (respondidas em [docs/DUVIDAS-respondidas.md](docs/DUVIDAS-respondidas.md))
- **O que testar no jogo, com espaço para observações:** [docs/TESTES-INGAME.md](docs/TESTES-INGAME.md)
- **Animações com GeckoLib:** [docs/ANIMACOES.md](docs/ANIMACOES.md)
- **Guia de modelagem no Blockbench:** [docs/GUIA-BLOCKBENCH.md](docs/GUIA-BLOCKBENCH.md)
- **Como os agentes de IA trabalham aqui:** [AGENTS.md](AGENTS.md)

## Como testar no jogo

**Pelo IntelliJ IDEA:** abra esta pasta, espere o Gradle terminar de sincronizar e rode a configuração **Client**.

**Pelo terminal:**

```powershell
.\gradlew.bat runClient
```

## Como gerar o arquivo do mod

```powershell
.\gradlew.bat build
```

O `.jar` sai em `build/libs/`.

---

Projeto criado a partir do [modelo oficial do NeoForge](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle) (licença do modelo em `TEMPLATE_LICENSE.txt`).

## Testes automáticos e desempenho

```powershell
.\gradlew.bat runGameTestServer
```

Roda os 161 testes do jogo e os testes de carga com 150 golems. No log, procure as linhas `[desempenho]`. Os testes ficam em `src/main/java/com/golemmancy/gametest/`, um arquivo por tema:

- golems, peças e transporte (`Parts`, `Transport`, `Logistics`, `AdvancedLogistics`, `ExtraParts`, `ControlAndLogistics`, `AdvancedPlacerAndSplit`);
- estruturas e estações (`Structures`, `Station`, `Workshop`, `SpecializedStations`, `FinalStations`, `AnimatedStructure`);
- armazenamento e estoques (`Storage`, `Stock`, `HabitatsAndDelivery`);
- energia, líquidos e upgrades (`Energy`, `UpgradesAndEnergy`, `FluidAndCopper`);
- plantação, árvores, animais e blocos no mundo (`Farm`, `Lumber`, `AnimalHusbandry`, `WorldBlockWork`);
- mineração, pesquisa, programação, combate e Golem Mãe (`MiningAndGolems`, `ResearchAndBrains`, `Program`, `CombatAndPortal`, `MotherGolem`);
- desempenho (`Performance`, lotes `perf_*`).

O log, redirecionado pelo PowerShell, sai em UTF-16; veja como ler no [AGENTS.md](AGENTS.md) §5.

Para gravar um perfil e descobrir onde o tempo vai (arquivo `run/profile.jfr`):

```powershell
.\gradlew.bat runGameTestServer -Pprofile
```

Testes também com o Create instalado (lote `create`, ligação do Porto de Rotação):

```powershell
.\gradlew.bat runGameTestServer -Pcreate
```

Para fotografar todas as telas e as páginas do JEI sem jogar (o jogo abre, entra no mundo `modTest`, salva as fotos em `run/screenshots/ui/` e fecha). Apague as fotos depois de usar:

```powershell
.\gradlew.bat runClient -Puishots
```

## Interface de desenvolvedor

No jogo, com cheats ligados (ou como operador), digite `/golemmancy dev` para ajustar valores (vida, carga e corda dos golems, velocidade das estruturas, tempo das pesquisas), criar receitas e editar a progressão (pesquisas, objetivos do Livro, números das peças e multiplicadores dos golems). Tudo fica em `config/golemmancy/` e vale para todos os mundos. Detalhes no `docs/PLANO.md` §13. Para testar os Carregadores sem esperar a corda acabar: `/golemmancy dev wind 10` põe a corda dos golems num raio de 16 blocos em 10%. `/golemmancy dev research all` libera todas as pesquisas e `/golemmancy dev research reset` apaga.

## Mods de ajuda no jogo de teste

O `runClient` abre o jogo com alguns mods de ajuda, baixados do Modrinth para `run/mods` (versões em `gradle.properties`):

| Mod | Para quê |
|---|---|
| JEI | Ver itens e receitas |
| KubeJS (+ Rhino, Better Advanced Tooltips) | Scripts; base para a compatibilidade futura |
| Create | **Esquemáticas**: desenhar multiblocos no jogo e salvar para o Golemmancy usar |

Os testes automáticos (`runGameTestServer`) rodam em `run-gametest`, **só com o Golemmancy**, para as medições de desempenho não mudarem.

Outros `.jar` colocados à mão em `run/mods` são mantidos; os mods de ajuda têm o prefixo `dev-`.

### Mandar um multibloco
1. No jogo, pegue a **Pena e Esquemática** (Schematic and Quill) do Create.
2. Clique direito nos dois cantos opostos da estrutura e confirme; dê um nome (ex.: `forno_grande`).
3. O arquivo vai para `run/schematics/forno_grande.nbt`. É só dizer o nome: o Claude lê o arquivo de lá.
