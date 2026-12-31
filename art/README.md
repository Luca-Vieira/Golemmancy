# Fontes das artes

Tudo o que é desenhado para o jogo tem a fonte aqui. Os PNGs e os JSONs em `src/main/resources` são **gerados**: para mudar uma arte, edite o script e rode de novo. A direção de arte está no [`docs/PROJETO.md`](../docs/PROJETO.md) §9.1.

## Regras

- **Corpo dos golems:** textura do bloco do material, do próprio Minecraft (ex.: `minecraft:block/hay_block_side`), nas texturas `#side` (laterais) e `#end` (topo e base). Assim combina com pacotes de textura. No jogo, o `MaterialSkin` troca essas texturas pelas do bloco de onde o golem nasceu (bétula, lã vermelha...).
- **Detalhes por cima do material:** cores escuras ou neutras, que combinam com qualquer variante.
- **Detalhes, peças, ícones e blocos do mod:** pixel art próprio 16×16 no estilo do Minecraft. A luz vem de cima, à esquerda, e o contorno é um tom escuro da própria cor, nunca preto puro.
- **Rosto dos golems:** só dois olhos simples. Sem boca, sem expressão.
- **1 pixel da textura = 1 pixel do modelo.** Cada face recorta da textura um pedaço do mesmo tamanho dela, sem esticar.
- **Nada de imagem de IA reduzida.** Tudo é desenhado pixel a pixel.

## Pastas

| Pasta | O que tem |
|---|---|
| `textures/` | Scripts de pixel art. Cada desenho é um texto em que cada letra é uma cor (`pixelart.py`) |
| `models/` | Scripts dos modelos (formato de bloco do Minecraft). `modelkit.py` calcula a UV 1:1 de cada face |
| `ui/` | Telas: kit de desenho (`uikit.py`), estilos (`styles.py`), sprites das telas (`sprites.py`) e prévias de estilo |
| `tools/` | Prévias sem abrir o jogo (`preview.py`, `golem_scene.py`, `all_golems.py`, `parts_sheet.py`, `icons.py`, `stack.py`) |

## Comandos

**Ajustar as peças nos golems à mão (Blockbench):**

1. Gerar os arquivos (um por golem, com o corpo e todas as peças já encaixadas), em `run/rig/`:

```powershell
python art/tools/rig_export.py --vanilla <pasta assets/minecraft extraída do jogo>
```

2. Abrir `run/rig/<golem>.bbmodel` no Blockbench. Cada peça é uma pasta no painel da esquerda, agrupada por encaixe (cabeça, na mão, nos braços, coração, pernas); só a primeira de cada encaixe aparece, as outras estão com o olho fechado. Abra o olho da peça, selecione a **pasta** dela, mova e gire. Salve com Ctrl+S.
3. Gravar os ajustes no mod (`golem_part_offsets.json`, lido pelo jogo ao carregar):

```powershell
python art/tools/rig_import.py
```

O golem de lã (balão) não entra: ele tem desenho próprio.

Blocos (texturas em `textures/block/machine/` e os modelos de bloco apontando para elas; a prancha sai em `art/previews/blocks_v2.png`):

```powershell
python art/blocks/blocks.py
```

```powershell
cd art/blocks; python sheet.py ../previews/blocks_v2.png
```

```powershell
python art/textures/straw_pilot.py
```

```powershell
python art/models/straw_golem.py
```

```powershell
python art/textures/golem_details.py
```

```powershell
python art/models/golems.py
```

```powershell
python art/textures/part_materials.py
```

Ícones dos itens (16×16), com o kit `iconkit.py` (desenho em texto + contorno automático na cor do material):

```
python art/textures/icon_golems.py   # golems montados
python art/textures/icons_tools.py   # ferramentas e armas
python art/textures/icons_parts.py   # peças do corpo
python art/textures/icons_misc.py    # itens soltos
```

```powershell
python art/models/parts.py
```

As prévias precisam das texturas do Minecraft. Elas vêm do jar do jogo que o Gradle já baixou: extraia `assets/minecraft/textures` de `%USERPROFILE%\.gradle\caches\neoformruntime\artifacts\minecraft_1.21.1_client.jar` para uma pasta temporária e passe essa pasta em `--vanilla`.

```powershell
python art/tools/golem_scene.py straw_golem cena.json --layout 5,6,11,4,11 --head straw_hat --arms basket
```

```powershell
python art/tools/preview.py cena.json previa.png --vanilla <pasta>/assets/minecraft
```

```powershell
python art/tools/all_golems.py todos.png --vanilla <pasta>/assets/minecraft
```

- O `--layout` repete os números do `Layout` do renderizador do golem: quadril y, quadril x, ombro y, ombro x, pescoço y.
- `--walk` mostra o golem andando.
- O Blockbench (com o plugin Blockbench MCP) abre os JSONs gerados para revisar ou ajustar à mão. Se ajustar no Blockbench, passe a mudança para o script.

## Estado

| Leva | O que | Estado |
|---|---|---|
| Piloto | Golem de palha (corpo, olhos, remendo, franjas, chave de corda), chapéu, cesto, plantador e 6 ícones (chapéu, cesto, plantador, Batuta, cérebro simples, golem de palha montado) | ✅ aprovado |
| Leva 2 | Golems de madeira, argila, cobre, pedra, ferro (máquina a vapor) e lã, com o corpo copiando o bloco de origem | ✅ aprovado |
| Leva 3 | 44 peças com a biblioteca de materiais (`part_materials.py` + `parts_geometry.json` → `parts.py`) | 🔨 aguardando avaliação no jogo |
