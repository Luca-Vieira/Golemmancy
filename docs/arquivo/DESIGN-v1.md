# Golemmancy — Documento de Design (versão 1, histórico)

> ⚠️ **Arquivo histórico.** Este foi o primeiro rascunho de design. Ele foi **superado** pelo [`PROJETO.md`](../PROJETO.md) (definição, estado atual e roteiro) e pelo [`PLANO.md`](../PLANO.md) (design detalhado). Onde os dois discordam deste arquivo, valem eles. Fica guardado só para consulta.

> **Jogo:** Minecraft 1.21.1 · NeoForge
> **Status:** rascunho vivo. Muda conforme o mod cresce.
>
> **Legenda**
> - ❓ = esperando a sua decisão
> - 🎨 = proposta do Claude (você deu liberdade criativa; é só pedir para mudar)

---

## 1. Visão

Golems modulares que você monta, equipa e programa para automatizar a base. **Golems são a logística do mod**: todo transporte e toda interação passam por eles. A partir disso, o jogador monta **linhas de produção** e avança por uma **progressão de materiais**. Cada material tem uma especialidade, então uma base eficiente precisa de **vários tipos de golem trabalhando juntos**. Cada peça equipada aparece no corpo do golem.

## 2. Pilares

1. **Golems são a logística.** Não há canos nem esteiras no mod: quem leva, busca, abastece e opera são os golems.
2. **Especialização.** Nenhum golem faz tudo bem; você precisa de todos os tipos.
3. **Modularidade visível.** Cada upgrade muda o visual do golem de forma direta.
4. **Golems fazem golems.** O jogador consegue criar golems sozinho, mas linhas de produção operadas por golems são o caminho eficiente.
5. **Energia como logística.** Golems voltam a estações para recarregar, e isso molda o layout da base.
6. **Compatibilidade.** Estações aceitam energia de outros mods, mas o Golemmancy funciona sozinho.
7. **Desempenho.** O mod vai ter muitos golems pelo mapa, então cada golem precisa ser barato para o servidor e para a tela (ver seção 13b).

---

## 3. Golems (materiais)

Primeira versão: **6 materiais**. Outros podem vir depois.

| Material | Especialidade | Proporção 🎨 | Observações |
|---|---|---|---|
| **Palha** | **Golem simples de começo de jogo**: rega e acelera plantações, semeia e carrega pequenas quantidades | Pequeno e leve, tipo espantalho | Aceita **poucos upgrades**; cérebro até o **simples**. Barato e frágil 🎨 |
| **Madeira** | Fazenda e coleta | Alto e fino, tipo tronco | Machado, enxada, tesoura, balde de madeira |
| **Argila** | Produção e pesquisa | Humanoide médio | Opera estações: fornalha, mesas, pesquisa |
| **Cobre** ❓ | **Energia e manutenção** 🎨: dá corda nas estações, recarrega golems em campo | Compacto, com bobina/engrenagem nas costas 🎨 | Não oxida |
| **Pedra** | Mineração e calor | Largo, baixo, pesado | Picareta, pá, balde de ferro (lava); trabalha nas minas |
| **Ferro** ❓ | Versão mais eficiente da argila | Robusto 🎨 | Opera estações com mais eficiência |

> O golem de cobre que o Minecraft lançou depois (1.21.9) não existe no 1.21.1, então não há conflito com o jogo base.

## 4. Encaixes de peças

Os encaixes são **cabeça** (cérebro), **braços** (um par), **pernas** e **coração**. O material define **quais encaixes o golem tem**, **quais peças ele aceita** e **quanto rende** com cada uma.

| Material | Cabeça | Braços | Pernas | Corações |
|---|---|---|---|---|
| Palha ✅ | ✅ (até cérebro simples) | ✅ | ❌ | 1 |
| Demais materiais 🎨 | ✅ | ✅ | ✅ | 1 a 3 (o ferro chega a 3) |

**Como trocar peças** ✅:
- **Agachar + clique com a mão vazia** no golem abre a **tela de peças**: o golem no meio, só os encaixes que ele tem, e um resumo (cérebro, carga, armadura).
- **Clique com uma peça na mão** encaixa direto; a peça antiga volta para o inventário.
- Ao morrer, o golem **solta todas as peças**.
- **Sem cérebro o golem fica inerte**: não anda, não obedece. Basta colocar um chapéu de volta.
- **Retirar a carga** ✅: a tela de peças tem um encaixe **Carga** (canto superior direito) com o que o golem está levando. Dá para **retirar** (clique ou shift + clique), mas não colocar. Serve para quando a entrega ou a estação fica cheia e o golem trava segurando os itens: não é preciso quebrar o golem.
- **Líquidos** 🎨 (quando existirem tanques e baldes): o mesmo vale para fluidos. A tela mostra o nível do tanque e permite esvaziar num balde ou descartar.

**Peças que já existem** ✅:

| Peça | Encaixe | Efeito | Receita |
|---|---|---|---|
| Chapéu de palha | Cabeça | Cérebro nível 0 | 4 trigos |
| Cesto de bambu | Braços | +8 itens por viagem (a palha vai de 8 para 16) | 5 gravetos |
| Placa de armadura | Coração | +4 de armadura | 5 ferros + 1 couro |
| Luvas de forno | Braços | Operar o Fornão | 2 couros + 2 lãs brancas |
| Plantador | Braços | Arar, plantar e colher numa área marcada (`../PLANO.md` §7) | 2 enxadas quaisquer + 1 trigo |
| Machado de golem | Braços | Derrubar árvores inteiras numa área marcada (`../PLANO.md` §7) | 2 machados quaisquer + 1 tronco |

### 4.1 Cabeça: cérebro

Os níveis não se acumulam: cada um **inclui tudo o que o anterior faz** e **gasta mais energia**. Às vezes compensa colocar um cérebro inferior num golem forte; um fazendeiro turbinado com chapéu de palha gasta pouco e rende muito.

| Nível | Como obter | O que faz |
|---|---|---|
| **Chapéu de palha** | Receita simples | Minerar uma área marcada; plantar e colher; guardar e transportar itens entre baús |
| **Cérebro simples** | Estação de cérebros | Tudo do chapéu + colocar, quebrar e interagir com blocos; interagir com itens; seguir caminho; patrulhar área 🎨 |
| **Cérebro avançado** | Estação de cérebros | Tudo do simples + transporte avançado de itens; interagir com mobs; modo hostil; **ordens complexas (runas)** 🎨 |

**Quais cérebros cada material aceita:**

| Material | Chapéu de palha | Cérebro simples | Cérebro avançado |
|---|---|---|---|
| Palha | ✅ | ✅ | ❌ |
| Demais materiais | ✅ | ✅ | ✅ 🎨 |

A palha aceita o cérebro simples para ganhar, no futuro, **comportamentos mais avançados de plantação**, e também vários pontos de coleta e entrega. O limite dela continua sendo a **pouca carga por viagem** e os poucos upgrades.

### 4.2 Braços

**Um par igual:** os dois braços usam sempre a mesma peça (um encaixe só).

| Peça | Função |
|---|---|
| Machado | Cortar árvores |
| Enxada | Arar, plantar, colher |
| Tesoura | Tosquiar lã |
| Balde de madeira | Água e leite |
| Regador 🎨 | Acelera o crescimento das plantas em volta |
| Vara de pesca | Pescar |
| Picareta | Minerar |
| Pá | Cavar terra, areia, cascalho, argila |
| Balde de ferro | Lava e fluidos quentes |
| Luvas de couro | Operar a **estação de cérebros**; pegar e soltar itens com segurança 🎨 |
| Luvas de forno | Operar fornalhas e fornos |
| Pena e tinteiro | Pesquisa |
| Mãos hábeis 🎨 | Trabalho fino: mesa de trabalho e estação de criação de golems |
| Tanque de líquido 🎨 | Coletar e carregar muito fluido por viagem (o balde leva 1 por vez) |
| Cesto de itens 🎨 | Carregar muitos itens por viagem |
| Carregador 🎨 | Recarregar outros golems e dar corda em estações |

### 4.3 Pernas

| Peça | Efeito 🎨 |
|---|---|
| Pés (padrão) | Normal |
| Rodas | Muito mais rápido em terreno plano, ruim em subidas |
| Pistões | Pula alto, sobe 2 blocos e atravessa buracos |
| Boia | Anda sobre a água |

### 4.4 Coração: núcleo

**Varia por material:** a palha tem 1 coração; materiais mais fortes têm mais (até 3).

| Peça | Efeito |
|---|---|
| Barril | Inventário interno de itens |
| Tanque | Armazenamento interno de fluidos 🎨 |
| Armadura | Mais resistência a dano |
| Upgrade de eficiência | Trabalha mais rápido 🎨 |
| Upgrade de energia | Gasta menos energia por ação 🎨 |
| Bateria | Aumenta a capacidade de energia |
| Explosão de gelo 🎨 | Quando o golem está quase destruído ou cercado de lava/fogo, solta uma onda de gelo que apaga o fogo, solidifica a lava e congela inimigos próximos. Protege o golem de pedra na mineração e ajuda na defesa |

---

## 5. Energia

- O mod tem uma **unidade de energia própria** (nome provisório ❓: *Corda*).
- Golems gastam energia ao andar e trabalhar. O custo cresce com o nível do cérebro.
- Com pouca energia, o golem **volta sozinho** à estação de recarga mais próxima, a não ser que outro golem (braço *Carregador*) ou uma habilidade o recarregue.
- Se a energia acabar: ❓ (sugestão 🎨: ele "desliga" onde estiver até alguém dar corda; não morre).

### Estações de recarga

Cada estação converte um tipo de energia para a energia dos golems.

| Prioridade | Estação | Fonte |
|---|---|---|
| Base | **Mola** (nativa) | Corda dada pelo jogador ou por golems com *Carregador*, como brinquedo de dar corda |
| 1 | **RF/FE** | Mods de energia em geral (o Mekanism já usa FE, então essa estação deve servir para ele) |
| 1 | **Rotação** | Create |
| 1 | **Source** | Ars Nouveau |
| Depois | Outras | NeoVitae e outros mods |

As integrações são **opcionais**: as estações de outros mods só aparecem se o mod correspondente estiver instalado.

---

## 6. Estações de trabalho e criação de golems

- **Criação manual:** o jogador consegue montar golems, mas gasta mais recursos e energia.
  🎨 Proposta: o jogador monta o corpo no mundo com blocos do material (como o golem de ferro do Minecraft) e coloca um chapéu de palha na cabeça para despertá-lo.
- **Estações de trabalho:** blocos que um golem opera. **Cada estação exige um upgrade de braço específico**, e só golems de **argila ou ferro** podem operá-las (ferro é mais eficiente).
- **Tamanhos variados, para as fábricas terem cara própria:**
  - **Pequenas:** um bloco, um operário. Baratas, boas para começar.
  - **Grandes (multiblocos):** estruturas montadas com vários blocos, com **vários operários** ao mesmo tempo e **portos de golem** nas laterais para entrada e saída. Produzem muito mais. 🎨
  - ❓ Toda estação tem as duas versões, ou algumas só existem grandes (ex.: estação de criação de golems)?

| Estação | Upgrade de braço exigido | Produz |
|---|---|---|
| Fornalha / forno | Luvas de forno | Assar e fundir |
| Mesa de pesquisa | Pena e tinteiro | Pesquisa ❓ (o que ela desbloqueia?) |
| Estação de cérebros | Luvas de couro | Cérebros simples e avançados |
| Estação de criação de golems 🎨 | Mãos hábeis 🎨 | Golems, mais baratos que a criação manual |
| Mesa de trabalho 🎨 | Mãos hábeis 🎨 | Receitas da mesa de trabalho |

## 7. Logística: regras 🎨

1. **O mod não tem canos, esteiras nem funis próprios.** Todo transporte de itens e fluidos nas linhas é feito por golems.
2. **Operário e carregador são papéis diferentes.** O operário fica na estação e trabalha; carregadores trazem o que entra e levam o que sai.
3. **Automatizar o Golemmancy exige golems.** Funis do Minecraft e canos de outros mods **não** abastecem as estações do mod: só golems.
   - **Porto de golem** 🎨 (nome provisório): bloco auxiliar colocado ao lado de uma estrutura (estação grande, mina...), que serve de **ponto de entrada e saída** para os golems. Golems entregam e retiram itens no porto, e ele repassa para a estrutura.
4. **Golems mexem em qualquer inventário**: baús, barris e também máquinas de outros mods (Create, Mekanism...). Os golems podem virar a logística da base inteira, não só do Golemmancy.
5. **A vazão de uma linha** depende de:
   - quantos golems ela tem;
   - a velocidade deles (pernas);
   - quanto carregam por viagem (cesto, barril, tanque);
   - a distância entre as paradas;
   - a energia: quanto tempo cada golem passa recarregando.

   Melhorar uma linha é melhorar esses números, e é isso que dá sentido aos upgrades.

## 8. Progressão 🎨

A progressão segue os materiais. Cada era libera um golem novo e termina num **gargalo** que empurra o jogador para a próxima. O primeiro golem de cada material pode ser criado à mão; os seguintes saem mais baratos pela estação de criação.

| Era | Golem novo | Como o jogador avança | O que libera | Gargalo que empurra para a próxima |
|---|---|---|---|---|
| **1. Despertar** | Palha | Fardos de feno + chapéu de palha, à mão | Semear, regar e levar pequenas quantidades entre baús; estação de mola com corda dada à mão | O jogador ainda faz todo o resto sozinho |
| **2. Colheita** | Madeira | Toras, à mão | Fazendas automáticas: madeira, trigo, lã, leite | Muita matéria-prima crua parada nos baús; processar à mão cansa |
| **3. Oficina** | Argila | Terracota que o jogador queima à mão | Estações: fornalha, mesa de trabalho, pesquisa, criação de golems, cérebros simples | Golems demais para dar corda à mão |
| **4. Corrente** | Cobre | Lingotes de cobre da fornalha + estação de criação | Corda automática nas estações, recarga em campo | Faltam pedra, minério e argila; buscar longe é lento |
| **5. Profundezas** | Pedra | Estação de criação | Minas; picareta, pá, lava como combustível | As estações ficam lentas, e os cérebros simples limitam o que os golems fazem |
| **6. Indústria** | Ferro | Lingotes das minas + estação de criação | Operários eficientes, cérebro avançado, runas, integrações de energia | Fim de jogo: otimizar linhas e defender a base |

## 9. Linhas de produção (exemplos) 🎨

Cada linha mostra **quem faz o quê**. Setas (→) indicam transporte feito por golems (a palha leva pouca carga; quem faz o transporte pesado ainda está em aberto ❓).

### A. Madeira (era 2)
Golem de madeira + machado corta e replanta uma área → toras no baú da oficina → *(era 3)* golem de argila + mãos hábeis na mesa de trabalho faz tábuas e gravetos.

### B. Carvão (era 3)
Toras → golem de argila + luvas de forno na fornalha → carvão vegetal.

Parte do carvão **volta como combustível da própria fornalha**, e o resto segue para tochas e outras estações. É uma linha que se sustenta sozinha.

### C. Novos golems de argila (era 3)
Golem de madeira + pá cava argila no rio → fornalha (argila + luvas de forno) queima em terracota → estação de criação (argila + mãos hábeis) monta o corpo.

O chapéu de palha vem da linha do trigo (golem de madeira + enxada → feno → mesa de trabalho).

### D. Minério (eras 5–6)
Mina + golem de pedra + picareta → minério → golem carregador **com rodas** leva até a fornalha → lingotes → golems de ferro, baldes de ferro e outras peças.

Na era 6, um golem de ferro assume a fornalha e a linha inteira acelera.

### F. Energia (era 4)
Golem de cobre faz a ronda: dá corda nas estações de mola e recarrega golems que estão longe.

### G. Plantação acelerada (era 1 em diante)
Golem de palha semeia e rega a plantação, que cresce mais rápido → golem de madeira + enxada colhe → golem de palha leva pequenas quantidades até o baú próximo.

### E. Cérebros (era 3 em diante)
Cana (golem de madeira + enxada) → papel (mesa de trabalho) → mesa de pesquisa (argila + pena e tinteiro) **desbloqueia a receita** → estação de cérebros (argila ou ferro + luvas de couro) produz cérebros simples.

**A ideia que une tudo:** as linhas de produção **fabricam as peças e os corpos dos próximos golems**. A base cresce produzindo a própria força de trabalho.

---

## 10. Ordens

### Sistema simples
Com uma ferramenta de comando 🎨 (nome provisório: *Batuta*), você:
- marca uma **região/área** de trabalho;
- marca **blocos** para o golem interagir (baús, estações, máquinas);
- liga um golem a essas marcações.

### Destaque das marcações
Com o golem selecionado na Batuta, os blocos ligados a ele aparecem **contornados**:
- 🟦 **Azul = entrada do golem:** de onde ele pega (coleta).
- 🟧 **Laranja = saída do golem:** onde ele entrega.

As cores seguem a convenção de máquinas de outros mods (azul entra, laranja sai). O mesmo destaque vale para as programações futuras dos cérebros e das runas.

### Distribuição (vários pontos)
Com upgrades mais avançados, um golem pode ter **vários pontos de coleta e de entrega**, e o modo de distribuição decide para qual ponto ele vai:

| Modo | Como escolhe o ponto |
|---|---|
| **Round robin** | Um de cada vez, em rodízio |
| **Mais próximo** | O ponto mais perto do golem |
| **Mais distante** | O ponto mais longe do golem |
| **Aleatório** | Sorteia a cada viagem |

- Proposta 🎨: o chapéu de palha tem só 1 coleta e 1 entrega. O cérebro simples libera vários pontos com *round robin* e *mais próximo*. O cérebro avançado libera todos os modos.
- ❓ A distribuição vem do nível do **cérebro**, de um **upgrade** próprio, ou dos dois?
- Se um ponto estiver cheio ou vazio, o golem pula para o próximo. 🎨

### Sistema complexo
Uma **interface de runas**: você monta um "código simplificado" conectando **runas de ordem** (ex.: pegar item, ir até, quebrar) e **runas de condição** (ex.: se o baú estiver cheio, se for noite, se a energia estiver baixa). Exige cérebro avançado 🎨.

## 11. Minas

Estruturas que geram recursos **sem os golems precisarem se afastar** da base.
- Recebem upgrades.
- Precisam de golems designados para funcionar.
- ❓ É uma estrutura de vários blocos (multibloco) que o jogador constrói, ou um bloco único?
- ❓ O que define os recursos gerados: profundidade (altura Y), bioma, upgrades ou um "alvo" escolhido?
- ❓ Quais golems podem trabalhar nelas (só pedra, ou qualquer um com picareta)?

## 12. Eventos de defesa *(baixa prioridade)*

Ondas de inimigos atacam a base, e golems em modo hostil defendem. ❓ O que dispara um evento?

## 13. Visual

- Estética **simples, mas bem cuidada**.
- Proporções bem diferentes entre os materiais.
- **Cada peça aparece no modelo** do golem (chapéu, ferramenta no braço, rodas, barril no peito...).
- **Usar as texturas do próprio Minecraft sempre que possível.** O corpo de cada golem usa a textura do bloco do material: fardo de feno, tora de carvalho, terracota, bloco de cobre (nos 4 estágios de oxidação), pedra e bloco de ferro. As ferramentas usam os itens do jogo (machado, enxada, balde...).
  - Bônus: quem usa um pacote de texturas vê os golems combinando com ele automaticamente.
  - Texturas próprias só para o que o jogo não tem (chapéu de palha, rodas, runas...), no mesmo estilo de 16×16 pixels.
- Modelos no **Blockbench**: o Claude cria os arquivos `.bbmodel`, você abre, revisa e pede ajustes.

## 13b. Desempenho

### Regras que o código segue
1. **Golem sem trabalho descansa.** Parado no chão, ele não recalcula gravidade e colisão a cada tick; só confere uma vez por segundo, para cair se o chão sumir.
2. **Golem sem ordens fica no posto.** Ele não sai passeando, o que também evita calcular caminhos à toa. Só olha em volta.
3. **Caminho calculado uma vez por trecho**, com alcance ajustado à distância do destino. Só é refeito se o caminho acabar ou travar.
4. **Inventários consultados só quando preciso:** ao chegar no baú, ou a cada ~4 segundos quando ocioso. As checagens de golems diferentes são espalhadas no tempo. Uma ordem nova faz o golem reagir na hora.
5. **Golems não empurram ninguém.** Isso poupa uma busca por tick e evita empurra-empurra em volta dos baús. Jogadores ainda empurram golems.
6. **Na tela:** as faces de cada parte do golem ficam guardadas prontas para desenhar, e a carga nas mãos só é desenhada a até 32 blocos.
7. **Peças só são recalculadas quando mudam.** O efeito delas (carga, armadura, cérebro) fica guardado; nada é somado a cada tick. Um golem sem cérebro nem roda a IA.
8. **As minas e as estruturas grandes** existem justamente para trocar golems andando longe por trabalho parado num lugar só.
9. **Estruturas desmontadas não fazem nada.** Montadas, só conferem o operador uma vez por segundo, e as receitas ficam guardadas por item. As peças da casca e o modelo montado entram no desenho normal do mundo (nada é desenhado a cada quadro).
10. **Armazenamento sem trabalho não custa nada.** As prateleiras não fazem nada a cada tick; a interface só confere o crafting em andamento (a cada meio segundo) e, sem crafting, sai na hora. A lista da tela só é contada com a tela aberta (2 vezes por segundo) e só vai para o jogador quando muda. Os golems de lã parados perguntam por serviço uma vez por segundo, e no ar parado não calculam física.

### Medições (teste de carga com 150 golems)
Rodar com `.\gradlew.bat runGameTestServer`; o log mostra as linhas `[desempenho]`. O limite do servidor é 50 ms por tick.

| Situação | Etapa 1 | Após otimizar |
|---|---|---|
| Golem parado | ~11 µs por tick | **~3 µs** por tick |
| Golem trabalhando | ~11 µs por tick | **~10 µs** por tick |
| Golem de lã parado no ar | — | **~3 µs** por tick |
| Golem de lã trabalhando (60) | — | **~6,5 µs** por tick |
| 150 golems trabalhando, total | ~1,7 ms por tick | **~1,5 ms** por tick |

O que sobra no golem trabalhando é a física de andar do próprio Minecraft, que custa igual para qualquer mob.

Para investigar: `.\gradlew.bat runGameTestServer -Pprofile` grava um perfil em `run/profile.jfr`.

## 13c. Compatibilidade com KubeJS *(futuro)*

Golems, peças, upgrades e estações devem poder ser **criados e ajustados por modpacks via KubeJS** (novas peças, receitas, estatísticas, novos golems). Não é prioridade agora, mas o código já caminha nessa direção:
- Cada peça é um item comum com dados simples: **encaixe**, **nível de cérebro**, **carga extra**, **armadura**.
- O modelo de cada peça no golem segue uma regra de nome (`models/entity/parts/<nome do item>.json`), então uma peça nova não exige mexer no desenho do golem.
- Mais tarde: definir peças e estações por arquivos de dados (datapack), que o KubeJS consegue gerar e alterar.

---

## 14. Roteiro (proposta)

Cada etapa termina com algo **testável no jogo**.

| # | Etapa | Resultado no jogo |
|---|---|---|
| 0 | **Projeto base** ✅ | O mod aparece na lista de mods do Minecraft |
| 1 | **Primeiro golem** ✅ | Golem de palha com chapéu de palha leva itens de um baú para outro, marcados com a Batuta |
| 2 | **Sistema modular** ✅ | Tela para trocar as peças; cada peça muda o visual e o comportamento |
| 3a | **Plantação** ✅ | Plantador no golem de palha: área por centro e raio na Batuta (modo Área), colhe, replanta, ara e planta; sementes do baú de coleta, colheita no de entrega (ver `../PLANO.md` §7) |
| 3b | **Golem de madeira + machado** ✅ | Golem de madeira (chapéu em dois troncos); o Machado derruba árvores inteiras para o inventário de árvores (o resto fica no toco); o Plantador planta as mudas (ver `../PLANO.md` §3.7 e §7) |
| 4 | **Energia + estação de mola** | Golems gastam energia, voltam para recarregar e recebem corda |
| 3b | **Armazenamento** ✅ | Prateleiras com busca, conectores direcionais, interface com pedidos, **crafting** e **fila**, e vários **golems de lã** dividindo o serviço (ver `../PLANO.md` §8.6) |
| 4b | **Base das estruturas** ✅ | Multiblocos por arquivo de dados, portos de golem, operador pela Batuta, modelo montado; o **Fornão** funcionando (ver `../PLANO.md` §8.0) |
| 5 | **Argila + estações de trabalho** | Fornalha, mesa de trabalho, criação de golems; operário e carregadores |
| 5b | **Golem de cobre** | Dá corda nas estações e recarrega golems em campo |
| 6 | **Pedra, ferro e minas** | Os 6 materiais completos; minas com golems designados |
| 7 | **Pesquisa + cérebros** | Mesa de pesquisa, estação de cérebros, cérebros simples e avançados |
| 8 | **Integrações de energia** | Estações de FE, Create e Ars Nouveau |
| 9 | **Ordens complexas** | Interface de runas |
| 10 | **Eventos de defesa** | Ondas de ataque à base |

## 15. Perguntas em aberto

1. A palha carrega só **pequenas quantidades**. Quem faz o **transporte pesado**: qualquer golem com cesto ou barril, ou um material específico? E qual é a especialidade do **ferro** além de operar estações?
2. O cobre como golem de **energia e manutenção** é o que você imaginou?
3. **Criação manual**: montar o corpo no mundo com blocos (como o golem de ferro) está bom?
4. O que acontece quando a energia acaba?
5. O que a pesquisa desbloqueia? (Proposta 🎨: receitas de peças, estações e cérebros.)
6. Toda estação tem versão pequena e grande?
7. Detalhes das minas (seção 11).
8. A distribuição entre vários pontos vem do cérebro, de um upgrade próprio, ou dos dois?
