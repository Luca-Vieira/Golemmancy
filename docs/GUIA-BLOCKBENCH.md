# Golemmancy — Guia de Modelagem no Blockbench e Animações Customizadas

Guia prático, feito para quem **modela e testa no jogo** (sem precisar programar).
Cobre tudo o que o mod aceita hoje (modelos 3D sem lag) e como preparar **animações customizadas com GeckoLib**.

> ⚠️ **Conteúdo provisório.** A reforma visual decidida em 2026-12-26 ([`PROJETO.md`](PROJETO.md) §9.1) vai refazer todos os modelos, texturas e animações. Este documento descreve **o que existe hoje** e será substituído pelas regras novas conforme as levas da reforma forem saindo.
> Hoje o agente também trabalha direto no Blockbench pelo plugin **Blockbench MCP**, e os arquivos-fonte (`.bbmodel`) passam a ficar na pasta `art/` do repositório.

---

## 1. Qual formato criar no Blockbench?

Ao abrir o Blockbench (**File → New**), escolha conforme o que você está fazendo:

| O que você quer fazer | Formato no Blockbench | Precisa de textura `.png` própria? |
|---|---|---|
| **Peça de golem** (chapéu, arma, perna, coração) | `Java Block/Item` | Opcional (pode usar texturas do Minecraft ou `.png` própria) |
| **Corpo de golem** (palha, madeira, ferro...) | `Java Block/Item` | Opcional |
| **Bloco / Item comum** (borboletas, açúcar, controlador...) | `Java Block/Item` | Opcional |
| **Estrutura multibloco montada** (parte parada) | `Java Block/Item` | Opcional |
| **Estrutura / Upgrade / Golem Mãe ANIMADOS** | `GeckoLib Animated Model` *(plugin)* | Sim (pintada no próprio Blockbench) |

> **Dica de ouro:** sempre salve um backup `.bbmodel` numa pasta fora de `src/` (ex.: numa pasta `modelos-fonte/` no seu PC) antes de exportar o `.json` para o mod, porque o `.bbmodel` guarda camadas, histórico e pintura!

---

## 2. Regras de coordenadas do Golemmancy (vale para tudo)

O Minecraft trabalha em **pixels** onde **16 pixels = 1 bloco inteiro**:

- **Centro do bloco:** `X = 8`, `Z = 8`
- **Chão / Base:** `Y = 0`
- **Topo de 1 bloco:** `Y = 16`
- **Frente do modelo:** sempre apontando para o **Norte (`-Z`)**!
  - No Blockbench, olhe o marcador **N** no chão da grade — a frente do golem, da arma ou da máquina deve olhar para o **N**.
- **Limite do formato `Java Block/Item`:** todo cubo precisa ficar entre **`-16` e `+32`** em X, Y e Z (máximo de 3×3×3 blocos por arquivo). Para máquinas maiores (`5×5×5`), veja a seção 3.3!

---

## 3. Como modelar e colocar no jogo (sem programar)

### 3.1 Peças de Golem (Cabeça, Braços, Pernas, Coração)

Cada peça tem **2 arquivos** (o jogo já procura esses nomes automaticamente pela regra do mod!):

| Arquivo | Onde salvar | Para quê |
|---|---|---|
| No corpo do golem | `src/main/resources/assets/golemmancy/models/entity/parts/<id>.json` | Como aparece encaixado no golem |
| Na mão / inventário | `src/main/resources/assets/golemmancy/models/item/<id>.json` | Como aparece no inventário, baú e JEI |

**Onde cada encaixe se apoia no golem (`models/entity/parts/<id>.json`):**
- **Cabeça (chapéus / cérebros):** base em `Y = 0`, centrado em `X = 8, Z = 8`. O jogo posiciona automaticamente no topo da cabeça e gira junto com o olhar!
- **Braços (armas, ferramentas, cestos):** o golem tem o braço esquerdo perto de `X = 2..4` e o direito perto de `X = 12..14`, apontando para a frente (`-Z`). Centralize a base em `Y = 0..9`.
- **Coração (armadura, escudo, barril, aspirador, bateria):** fica preso no peito/costas do golem, centrado em `X = 8`, `Z = 4..12`, `Y = 0..8`.
- **Pernas (rodas, pistões, boia):** substitui as pernas do golem! Apoiado no chão (`Y = 0`), altura até `Y = 6..8`, centrado em `X = 8, Z = 8`.

**Para o modelo de item (`models/item/<id>.json`):**
- No Blockbench, ajuste a aba **Display** (como fica na mão direita, GUI do inventário, no chão) — ou comece abrindo um modelo já existente do mod (ex.: `models/item/golem_axe.json`) como molde!
- Exporte via **File → Export → Export Block/Item Model**.

---

### 3.2 Corpos de Golems (e Blobs / Golem Mãe)

Os golems comuns são feitos de **6 arquivos separados** em `src/main/resources/assets/golemmancy/models/entity/<golem>/` (`straw_golem`, `wood_golem`, `clay_golem`, `copper_golem`, `stone_golem`, `iron_golem`). O golem de lã (`wool_golem`) é diferente: `balloon.json` + os dois braços.

| Arquivo | O que é | Dica de posicionamento |
|---|---|---|
| `body.json` | Tronco | Centrado em `X = 8, Z = 8`, acima das pernas |
| `head.json` | Cabeça | Base em `Y = 0`, centrado em `X = 8, Z = 8` (o código sobe até o pescoço) |
| `left_arm.json` / `right_arm.json` | Braços | Giram pelo ombro (`armPivotY`) |
| `left_leg.json` / `right_leg.json` | Pernas | Giram pelo quadril (`legPivotY`), base encostando em `Y = 0` |

> **Dica fácil:** abra os arquivos atuais de `models/entity/straw_golem/` ou `models/entity/iron_golem/` no Blockbench para usar as medidas exatas como gabarito!
> Para o **Blob de Carne** (`models/entity/flesh_blob.json`) e a **Golem Mãe** (`models/entity/mother_golem.json`), é um arquivo único centrado em `X = 8, Z = 8, Y = 0`.

---

### 3.3 Estruturas Multibloco Montadas (`formed_model`)

Quando uma estrutura multibloco monta no mundo, ela pode trocar todos os bloquinhos provisórios por **um único modelão 3D inteiro** (com **custo zero de FPS**, pois entra na malha normal do mundo!).

1. Modele a estrutura inteira em `Java Block/Item`, **olhando para o Norte (`-Z`)**, centralizada no meio da base (`X = 8, Z = 8, Y = 0`).
2. **Se a estrutura for até `3×3×3`:** modele em tamanho real (`-16` a `+32` pixels) e salve em:
   `src/main/resources/assets/golemmancy/models/block/formed/<nome>.json`
   Depois, no arquivo `src/main/resources/data/golemmancy/golemmancy_multiblock/<nome>.json`, troque:
   ```json
   "formed_model": true
   ```
3. **Se a estrutura for maior que 3 blocos (ex.: `5×5×5` como o Montador da Golem Mãe ou a Mobtrap):**
   - Modele em **meia escala (50%)** no Blockbench (assim `5 blocos` vira `2,5 blocos`, cabendo perfeitamente no limite `-16..+32`!).
   - No arquivo `data/golemmancy/golemmancy_multiblock/<nome>.json`, use:
     ```json
     "formed_model": {
       "model": "golemmancy:block/formed/<nome>",
       "scale": 2
     }
     ```
   - O jogo dobra o tamanho automaticamente e gira para a direção que o controlador estiver olhando!

---

### 3.4 Texturas: do Minecraft vs Próprias

- **Usando texturas do Minecraft (mais leve e combina 100% com o jogo):**
  - No Blockbench, clique com botão direito na textura → **Properties** e use caminhos como `minecraft:block/oak_planks`, `minecraft:block/iron_block`, `minecraft:block/copper_block`, `minecraft:block/stone_bricks`.
  - Não precisa salvar nenhum `.png` extra!
- **Pintando sua própria textura (pixel art customizada):**
  1. No Blockbench, clique em **Create Texture** (16×16, 32×32 ou 64×64 — use sempre potências de 2!).
  2. Pinte na aba **Paint**.
  3. Salve o `.png` em `src/main/resources/assets/golemmancy/textures/block/<nome>.png` (ou `item/` / `entity/`).
  4. No arquivo `.json` exportado, o caminho da textura deve ficar `"golemmancy:block/<nome>"` (sem `.png` e sem `textures/`!).

---

## 4. Como testar suas modelagens AO VIVO no jogo (sem reiniciar!)

Você pode ajustar um cubo no Blockbench e ver no Minecraft em 2 segundos:
1. Abra o jogo (`runClient`).
2. Salve o `.json` (ou `.png`) na pasta certa dentro de `src/main/resources/assets/golemmancy/...`.
3. Se estiver no jogo de teste, eu posso copiar/atualizar ou — se você editar direto em `build/resources/main/assets/golemmancy/...` enquanto testa (e depois salvar o final em `src/main/resources/...`) — basta apertar **`F3 + T`** no Minecraft!
4. O jogo recarrega todos os modelos e texturas em ~2 segundos sem precisar fechar o mundo!

---

## 5. Como criar e introduzir Animações Customizadas (GeckoLib)

Para partes que **se mexem com animação suave** (engrenagens girando, pistões batendo, chamas dançando, portas abrindo, braços da Golem Mãe atacando), o plano do mod (detalhado em [`ANIMACOES.md`](ANIMACOES.md)) usa a biblioteca **GeckoLib** no Blockbench.

> **Pronto para usar:** a **GeckoLib 4.9.3** já está integrada no projeto! Todas as estruturas multibloco e upgrades já aceitam `"animated_model"` no JSON, e 12 estruturas já têm modelo animado em `geo/block/` (ex.: Fornão `great_furnace.geo.json`, Manivela `crank_upgrade.geo.json`) que você pode abrir no Blockbench como molde. Cada uma tem **exatamente 1 osso animado** (veja [`ANIMACOES.md`](ANIMACOES.md) §4).

### 5.1 Preparando o Blockbench (1 vez só)
1. Abra o Blockbench.
2. Vá em **File → Plugins → Available**.
3. Procure **`GeckoLib Animation Utils`** e clique em **Install**.
4. Reinicie o Blockbench. Agora aparece a opção **File → New → GeckoLib Animated Model**.

### 5.2 Regra de Ouro de Desempenho: Separe o Parado do Animado!
Para que bases gigantes com 50+ máquinas continuem rodando lisas:
- **Tudo que fica parado** (paredes, base, tijolos, estrutura externa) continua no **`formed_model`** normal (`Java Block/Item`, zero custo de FPS!).
- **Só as peças que se mexem** (roda d'água, engrenagem, porta da fornalha, prensa, pistão, manivela, lâmina) entram no modelo **GeckoLib**!
- Além disso, o jogo só desenha a parte animada quando o jogador está **perto** (ex.: até 48 blocos).

### 5.3 Passo a Passo para Criar uma Animação no Blockbench
1. Crie um novo projeto em **GeckoLib Animated Model** (em **File → Project → Model Type**, escolha `Block/Item` para máquinas/upgrades ou `Entity` para a **Golem Mãe**).
2. Centralize no bloco do controlador (`X = 0, Z = 0, Y = 0` no formato GeckoLib) e **frente para o Norte (`-Z`)**.
3. **Crie Grupos (Ossos / Bones)** para cada parte móvel (tecla `Ctrl + G`):
   - *Exemplo Fornão:* um único grupo `chamas` (a regra hoje é **1 osso animado por estrutura**).
   - *Exemplo Golem Mãe:* `torso`, `cabeca`, `braco_esq`, `braco_dir`, `nucleo_peito`.
4. **Ajuste o Pivô (Pivot Point)** de cada grupo (tecla `P` ou ferramenta Pivot):
   - O pivô é o "prego" onde a peça gira!
   - **Engrenagem / Roda:** pivô bem no **centro** dela.
   - **Porta:** pivô na **dobradiça** lateral.
   - **Braço / Perna:** pivô no **ombro / quadril**.
5. Crie e pinte a textura (**Create Texture** → aba **Paint**).
6. Vá na aba **Animate** (canto superior direito) e crie as animações clicando no **`+`** com os **nomes exatos** abaixo:

**Para Estruturas e Upgrades:**

| Nome exato da animação | Loop? | Quando o jogo toca |
|---|---|---|
| `idle` | Sim (Loop) | Estrutura montada e parada (ex.: leve respiração/vibração) |
| `working` | Sim (Loop) | Estrutura trabalhando / acesa (ex.: engrenagens girando, prensa batendo) |
| `form` | Não (Play Once) | Uma vez, no instante em que a estrutura monta |
| `done` | Não (Play Once) | Uma vez, quando termina de produzir um item *(opcional)* |

**Para a Golem Mãe (Chefe):**

| Nome exato da animação | Loop? | Quando o jogo toca |
|---|---|---|
| `idle` | Sim (Loop) | Parada / esperando |
| `walk` | Sim (Loop) | Caminhando pela arena |
| `attack` | Não (Play Once) | Golpe pesado |
| `slam` | Não (Play Once) | Onda de choque sísmica |
| `summon` | Não (Play Once) | Abaixo de 50% HP (invocando Blobs) |

7. **Dicas de animação suave no Blockbench:**
   - Clique nos keyframes (losangos na linha do tempo) e troque a interpolação de `Linear` para **`Smooth` (Catmull-Rom)** ou **`Ease In/Out`** para movimentos bem mais naturais!
   - Para uma engrenagem girar sem parar: `0.0s` → rotação `0°`, `2.0s` → rotação `360°`, interpolação **Linear**, modo **Loop**.
   - Nas estruturas, use **1 osso animado só** (regra de desempenho do [`ANIMACOES.md`](ANIMACOES.md) §4). A Golem Mãe, que é uma só no mundo, pode ter vários.

### 5.4 Onde exportar os 3 arquivos da GeckoLib
No Blockbench (**File → Export**):
1. **Export GeckoLib Model** → `src/main/resources/assets/golemmancy/geo/block/<nome>.geo.json` *(ou `geo/entity/` para a Golem Mãe)*
2. **Export Animations** → `src/main/resources/assets/golemmancy/animations/block/<nome>.animation.json` *(ou `animations/entity/`)*
3. **Save Texture** → `src/main/resources/assets/golemmancy/textures/block/<nome>.png` *(ou `textures/entity/`)*

Depois é só me avisar o nome do arquivo! Eu ligo no JSON da estrutura (`"animated_model": {"model": "golemmancy:<nome>", "scale": 1, "max_distance": 48}`) e testo junto com você no jogo.

---

## 6. Problemas comuns e como resolver na hora

| Sintoma no jogo | Causa provável | Como corrigir |
|---|---|---|
| **Cubo roxo e preto** | Caminho da textura errado ou `.png` na pasta errada | Confira se no `.json` está `"golemmancy:block/nome"` (sem `.png`) e se o arquivo está em `assets/golemmancy/textures/block/nome.png` |
| **Modelo virado de costas** | Modelado olhando para o Sul (`+Z`) | Selecione tudo no Blockbench e gire **180° em Y** para olhar para o **Norte (`-Z`)** |
| **Modelo afundado ou voando** | Base fora de `Y = 0` | Apoie a base do modelo exatamente em `Y = 0` |
| **Erro ao carregar modelo grande** | Algum cubo passou de `-16` ou `+32` pixels | Diminua o modelo para 50% (escala 0,5) e use `"scale": 2` no `formed_model` |
| **Peça gira "torta" na animação** | Pivô fora do eixo | Selecione o grupo no Blockbench, pressione `P` e mova a bolinha do pivô para o ponto exato de rotação |
