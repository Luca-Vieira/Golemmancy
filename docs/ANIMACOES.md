# Golemmancy — Animações com GeckoLib (plano)

Legenda: ✅ decidido · 💡 sugestão minha, ainda não aprovada · 🔨 já existe no jogo

> ⚠️ **Conteúdo provisório.** A reforma visual decidida em 2026-12-26 ([`PROJETO.md`](PROJETO.md) §9.1) vai refazer todos os modelos, texturas e animações. Este documento descreve **o que existe hoje** e será substituído pelas regras novas conforme as levas da reforma forem saindo.

> Situação: **🔨 integrado com otimização de oclusão e frustum culling para todas as estruturas multibloco, upgrades e para a chefe Golem Mãe!** A biblioteca **GeckoLib 4.9.3** (Minecraft 1.21.1 + NeoForge) já está no projeto, com **12 estruturas animadas simplificadas a exatamente 1 componente animado (osso) cada** (Fornão, Manivela, Gerador de Energia, Carregador, 3 Bombas, Suqueira, Decantador, Montadora, Mineradora Inicial e Processador de Madeira) + **Golem Mãe**, além de **70 sprites pixel-art 16×16 nítidos** para os itens do mod e **24 texturas próprias 16×16** para os 7 golems remodelados.

---

## 1. O que é a GeckoLib

- É uma biblioteca de animação muito usada em mods. As animações são feitas **no próprio Blockbench**, com o plugin **"GeckoLib Animation Utils"**.
- Cada coisa animada tem **3 arquivos**, exportados pelo Blockbench:

| Arquivo | Onde fica | O que é |
|---|---|---|
| Modelo | `assets/golemmancy/geo/block/<nome>.geo.json` | As peças (os "ossos") e as formas |
| Animações | `assets/golemmancy/animations/block/<nome>.animation.json` | Os movimentos, por nome: `idle`, `working`... |
| Textura | `assets/golemmancy/textures/block/<nome>.png` | A pintura do modelo |

- Diferença para os modelos de hoje: os modelos atuais usam as texturas dos blocos do Minecraft. Os modelos da GeckoLib têm **textura própria**, pintada no Blockbench.
- Para o jogador, a GeckoLib vira mais um mod para instalar junto com o Golemmancy. Modpacks costumam ter ela.

## 2. Estações e upgrades 🔨

### 2.1 O modelo se divide em duas partes

| Parte | Como é desenhada | Custo |
|---|---|---|
| **Parada** (paredes, base, chaminé) | Como hoje: modelo montado (`formed_model`), no desenho normal do mundo | Nenhum por quadro |
| **Que se mexe** (engrenagens, pistões, porta, fogo) | Pela GeckoLib, a cada quadro | Só perto do jogador |

- Assim, uma estrutura grande parada não pesa nada. Só as peças que se movem custam algo, e só quando alguém está perto para ver.
- Se a estrutura não tiver parte animada, nada muda: continua só com o modelo montado.

### 2.2 Escolher a animação por arquivo de dados

No arquivo da forma (`golemmancy_multiblock/<nome>.json`), um campo novo e opcional:

```json
"animated_model": {
  "model": "golemmancy:great_furnace",
  "scale": 1,
  "max_distance": 48
}
```

- O nome aponta para os 3 arquivos da seção 1 (modelo, animações e textura com o mesmo nome).
- Usa o mesmo centro, escala e giro do modelo montado, para as duas partes se encaixarem.
- `max_distance`: além dessa distância (em blocos), a parte animada não é desenhada.
- Como é arquivo de dados, um modpack ou o KubeJS pode trocar a animação de qualquer estação.

### 2.3 Nomes das animações (combinados)

O jogo escolhe a animação pelo **estado da estrutura**. Basta dar estes nomes no Blockbench:

| Nome | Quando toca |
|---|---|
| `idle` | Montada e parada (repete) |
| `working` | Trabalhando, ex.: fogo aceso (repete) |
| `form` | Uma vez, quando a estrutura monta |
| `done` | Uma vez, quando termina um item (opcional) |

- Se um nome não existir no arquivo, a estrutura só não anima naquele estado.
- Para `idle` e `working`, o cliente já sabe o estado, porque o controlador já mostra isso (fogo aceso). Animar não exige nenhuma mensagem nova pela rede. Só `form` e `done` precisam de um aviso curto do servidor.

### 2.4 Upgrades

- Os upgrades também são estruturas (seção 9.1 do plano). Usam o **mesmo campo** `animated_model` e os mesmos nomes de animação.
- Exemplo: a manivela gira (`working`) só enquanto um golem estiver girando.

## 3. Golems e Golem Mãe 🔨

- **Golems comuns:** mantidos no sistema leve atual (modelos de bloco com o movimento feito no código). A reforma visual troca isso por um **modelo de criatura** animado por código (`PROJETO.md` §9.1).
  - Numa base grande há centenas de golems. O jeito atual é o mais barato que existe.
  - Os golems já mexem pernas, braços e cabeça; o balão de lã balança.
- **Golem Mãe (`mother_golem`) 🔨:** já animada com **GeckoLib** (`GeoEntity` + `MotherGolemGeoModel` + `MotherGolemRenderer`) usando 3 arquivos próprios:
  - Modelo: `assets/golemmancy/geo/entity/mother_golem.geo.json` (tronco, núcleo pulsante, cabeça com coroa, braços articulados e pernas);
  - Animações: `assets/golemmancy/animations/entity/mother_golem.animation.json` com 5 animações nomeadas:
    - `idle` (respiração suave e núcleo girando),
    - `walk` (passada pesada e balanço de braços),
    - `attack` (golpe com o braço direito),
    - `slam` (onda de choque com os dois braços no chão),
    - `summon` (braços erguidos invocando reforços na Fase 2);
  - Textura: `assets/golemmancy/textures/entity/mother_golem.png` (`128×128`).

- **Animações genéricas do operador 🔨 (D104):** além da corrida na roda, o golem operador tem 4 movimentos prontos (`hammer`, `hands`, `spin`, `hop`), feitos no código como as outras animações dos golems. Cada estrutura escolhe um no arquivo da forma (`"operator_animation"`), e o golem só se mexe enquanto ela trabalha. Custa quase nada: o servidor só manda o número da animação quando ela muda.

## 4. Regras de desempenho 🔨

1. **Parte parada no Chunk Mesh (`formed_model`):** toda a carcaça de cada estrutura é desenhada pelo motor estático de chunks do Minecraft (**custo zero por quadro**).
2. **Apenas 1 componente animado (osso) por estrutura na GeckoLib:** cada estrutura tem somente **1 peça móvel principal** (ex.: `chamas` no Fornão, `eixo_roda` na Manivela, `roda` no Gerador, `engrenagem` no Carregador, `liquido` nas 3 Bombas, `prensa` na Suqueira, `agitador` no Decantador, `braco` na Montadora, `broca` na Mineradora Inicial e `serra` no Processador de Madeira) — mínimo de cubos e máximo de FPS, em `entityCutoutNoCull`.
3. **Frustum Culling apertado em cache:** cada controlador guarda sua `AABB` exata em cache (`getCachedAnimatedRenderBox`), sem alocar objetos por quadro.
4. **Occlusion Culling leve em cache:** acima de `10` blocos de distância, estruturas completamente atrás de paredes sólidas (até 5 raios visuais cacheados por ~8–11 ticks ou até a câmera se mover > 1,5 bloco) **pulam 100% da renderização GeckoLib**.
5. **Distância máxima (`max_distance`)** com cálculo em primitivas (zero alocações por quadro) e animação rodando só no cliente (zero peso no servidor).

## 5. Passo a passo para você

1. No Blockbench: **File → Plugins**, instale **"GeckoLib Animation Utils"**.
2. Crie o modelo em **"GeckoLib Animated Model"**, centrado no bloco do controlador e **com a frente para o norte** (igual ao modelo montado).
3. Ponha a peça que se mexe num **osso só** (regra da seção 4). Deixe de fora o que fica parado: isso vai no modelo montado de sempre.
4. Na aba **Animate**, crie as animações com os nomes da seção 2.3.
5. Exporte os 3 arquivos para as pastas da seção 1 e me avise o nome. Eu ligo no arquivo da forma.

## 6. O que foi feito no código 🔨

1. ✅ GeckoLib 4.9.3 (Minecraft 1.21.1 + NeoForge) adicionada ao `build.gradle` e `neoforge.mods.toml`.
2. ✅ Campo `animated_model` lido em `MultiblockDefinitions` (aceita `true`, string ou objeto com `model`, `scale`, `max_distance` e `center`) e sincronizado ao cliente em `StationControllerBlockEntity`.
3. ✅ Desenhista único (`AnimatedStructureRenderer` + `AnimatedStructureModel`) registrado em todos os 23 tipos de controladores de estruturas/upgrades: escolhe `idle`/`working` pelo estado `LIT`, dispara `form`/`done`, descarta estruturas sem animação no `shouldRender` e respeita `max_distance`.
4. ✅ Testes automáticos (`AnimatedStructureGameTests`: Fornão, Manivela e estrutura sem animação). Hoje o mod tem 161 testes, todos passando.
5. ✅ Duas estruturas animadas como molde no Blockbench: **Fornão** (`great_furnace`) e **Manivela** (`crank_upgrade`). Na Etapa 27 elas foram simplificadas a 1 osso cada (item 7).
6. ✅ **Golem Mãe animada com GeckoLib** (`MotherGolem` implementa `GeoEntity`, `MotherGolemGeoModel` + `MotherGolemRenderer` com 5 animações: `idle`, `walk`, `attack`, `slam`, `summon`).
7. ✅ **Otimização do renderizador + 12 estruturas simplificadas a 1 componente animado (Etapas 25–27):** Occlusion Culling temporal em cache + Frustum Culling por AABB em cache + `formed_model` estático e `animated_model` GeckoLib com **exatamente 1 osso animado** em cada estrutura: **Fornão** (`chamas`), **Manivela** (`eixo_roda`), **Gerador de Energia** (`roda`), **Carregador** (`engrenagem`), **Bombas de Suco / Água / Lava** (`liquido` subindo/descendo), **Suqueira** (`prensa`), **Decantador** (`agitador`), **Montadora de Golems** (`braco`), **Mineradora Inicial** (`broca`) e **Processador de Madeira** (`serra`).

## Perguntas em aberto (próximos passos)

- **A2.** As outras estruturas (Mesa Avançada, Carregadores 2/4, Mineradoras Média/Avançada, Cultivador de Cérebros, Portal Dimensional, Montador da Golem Mãe, Eletrificador, Farm Aquática, Mobtrap, Transporte Distante, Prateleiras, 6 Estoques e Upgrade do Nether) ainda não têm animação. Elas entram nas levas da reforma visual: o agente propõe a forma e o modelo de cada uma, e o autor aprova ([`PROJETO.md`](PROJETO.md) §9.1).
