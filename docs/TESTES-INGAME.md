# Golemmancy — Lista do que testar no jogo

> Lista organizada por etapa e por tópico com tudo o que entrou de novo para você testar dentro do Minecraft.
> Em cada tópico há um espaço **`Observação:`** para você anotar mudanças, ajustes de equilíbrio/visual ou bugs que encontrar.

---

## Etapa 7 — Energia (corda), Gerador, Engrenagens e Carregador

### 7.1 Corda dos golems e desligamento (D113)
- Crie ou use um golem trabalhando (transporte, plantação ou Fornão) e acompanhe a corda caindo na tela de peças (`agachado + mão vazia`).
- Verifique se um golem parado no descanso **não** gasta corda.
- Quando a corda zera, o golem deve **desligar parado** (cabeça baixa; golem de lã para inclinado no ar), sem morrer e sem soltar os itens que carrega.

**Observação:**

### 7.2 Dar corda à mão
- Clique direito em pé com a **mão vazia** num golem que já gastou corda: deve subir **+25%** por clique com som de catraca e avisar na barra de ação.
- Teste também clicando com a **Batuta** num golem com corda abaixo de 100%: deve selecionar e já dar corda junto.
- Abra a tela de peças (`agachado + mão vazia`) e confira as linhas novas de **Corda** e **Vida**.

**Observação:**

### 7.3 Gerador de Energia (forma provisória 3×3×3)
- Receita do controlador: pedregulho nos cantos, tábuas nas bordas, 1 lingote de ferro no centro.
- Forma provisória: base 3×3 de pedregulho, paredes e teto de tábuas de carvalho (miolo aberto) — `Shift + clique direito` no controlador constrói automático.
- Atribua um **Golem de Palha** com a Batuta (modo Rota) no controlador: ele deve correr na frente da roda (perninhas animadas), gastar menos corda e encher a reserva de rotação.
- Teste atribuir um **Golem de Madeira** (deve gerar um pouco menos que a Palha) e tente atribuir um **Golem de Lã** (deve ser recusado).
- Abra a tela do Gerador e confira: estado, barra de reserva de rotação, produção (`+rot/tick`) e contagem de carregadores ligados.

**Observação:**

### 7.4 Caixa de Engrenagens e Estação de Carregamento (forma provisória 3×2×3)
- Receita da **Caixa de Engrenagens** (faz 4): tábuas nos cantos, gravetos nas bordas, 1 ferro no centro.
- Receita da **Estação de Carregamento**: tijolos de pedra nos cantos, tábua em cima, baú embaixo, 2 redstones nas laterais, 1 ferro no centro.
- Forma provisória da Estação: base 3×3 de tijolos de pedra, topo de tábuas com 2 **Portos de Golem** nas laterais e miolo aberto.
- Ligue o Gerador à Estação com Caixas de Engrenagens (encostadas em qualquer bloco da estrutura) e veja a barra de rotação encher na tela da Estação. Quebrar uma engrenagem deve cortar o fornecimento.
- Teste marcar uma Estação específica para um golem com a **Batuta (modo Rota)** (deve destacar em **amarelo**; `Shift + clique` limpa e volta ao automático de 32 blocos).
- Deixe golems terrestres e de lã chegarem abaixo de 20% de corda e veja se vão sozinhos recarregar e voltam ao trabalho (inclusive o corredor do Gerador saindo enquanto a reserva segura a rede).

**Observação:**

### 7.5 Conserto com ingredientes na Estação de Carregamento (D101)
- Coloque ingredientes nos 3 espaços da Estação (ou mande um golem entregar pelos Portos de Golem): **trigo/feno** (Palha), **tábuas/troncos** (Madeira), **lã** (Lã), **argila/tijolo/terracota** (Argila).
- Dê um tapinha num golem até ficar abaixo de 75% de vida e veja se ele vai sozinho à Estação, consome o ingrediente do material dele e recupera a vida cheia.

**Observação:**

---

## Etapa 8 — Golem de Argila e estações da Oficina

### 8.1 Golem de Argila e Coração de Despertar
- **Receita do Coração de Despertar:** 4 ferros nos cantos, 4 redstones nas bordas, 1 lingote de ouro no centro.
- Tente usar o **Chapéu de Palha** em 2 troncos, 2 lãs ou 2 terracotas: não deve despertar e deve avisar que precisa do **Coração de Despertar** (enquanto Palha continua despertando normal com Chapéu em 2 fardos de feno).
- Empilhe **2 blocos de Terracota** (natural ou colorida) e use o **Coração de Despertar** (consumido): deve despertar o **Golem de Argila** (corpo médio de terracota, 16 de vida, 12 de carga, pernas, 2 corações, aceita cérebro até nível 2).
- Compare o visual dele ao lado dos golems de Palha e Madeira (proporções, altura, olhos, peças encaixadas).
- Teste ele operando o **Fornão** (com Luvas de Forno): deve cozinhar **25% mais rápido** que o Golem de Palha.

**Observação:**

### 8.2 Crafting livre mais lento (D97)
- No **Fornão**, compare cozinhar com **receita designada** vs botão **Livre: SIM** — o modo livre deve ser ~25% mais lento.

**Observação:**

### 8.3 Mesa Avançada e Luvas de Couro (forma provisória 3×2×3)
- Receita das **Luvas de Couro**: 4 couros + 1 fio. Confira o visual 3D das luvas equipadas no golem.
- Receita do controlador da **Mesa Avançada**: pedra lisa nos cantos, tábuas nas bordas, 1 mesa de trabalho no centro.
- Forma provisória: base 3×3 de tábuas de carvalho, camada de cima com pedra lisa, **mesa de trabalho no centro**, controlador na frente e 2 **Portos de Golem** nas laterais.
- Atribua um golem com **Luvas de Couro** no controlador.
- Abra a tela: clique com itens na grade 3×3 da esquerda para desenhar uma receita (ou teste o botão **`+` do JEI**!) e confira a prévia dourada.
- Coloque golems levando ingredientes do baú para o porto e retirando do outro porto: verifique se os portos recusam itens fora da receita e não entopem um ingrediente com outro.
- Teste também ligar o botão **Livre: SIM** e colocar ingredientes direto na grade de entrada 3×3 da direita.

**Observação:**

### 8.4 Montadora de Golems, Catalisadores, Mãos Hábeis e Golems Montados (forma provisória 3×3×3)
- Receita das **Mãos Hábeis**: 2 lingotes de ferro em cima, 2 couros e 1 redstone embaixo. Confira o visual 3D no golem.
- Receita do controlador da **Montadora de Golems**: terracota nos cantos, tijolos de pedra nas bordas, 1 mesa de ferraria no centro.
- Forma provisória: base 3×3 de tijolos de pedra, meio de terracota com 2 **Portos de Golem** nas laterais (miolo aberto), teto 3×3 de tábuas de carvalho.
- Tente atribuir um Golem de Palha (deve recusar) e depois atribua um **Golem de Argila com Mãos Hábeis**.
- Na tela, use `<` e `>` para navegar nas 13 receitas (4 corpos de golems mais baratos + 9 peças) e confira os ícones fantasma dos ingredientes acima dos 4 espaços de entrada.
- **Catalisador (espaço dourado acima da barra de progresso, abastecível também por golems pelo porto):**
  - Coloque **Pó de Redstone**: deve montar **+50% mais rápido** (consome 1 por item).
  - Coloque **Pó de Pedra Luminosa (Glowstone)** numa receita de golem: o item do Golem Montado deve sair brilhando com tooltip dourado **`★ Vigoroso (+25% corda máxima · +20% vida)`**.
- Clique direito no chão com o **Golem Montado Vigoroso**: deve despertar com partículas douradas sutis e mostrar **`★ Vigoroso`** e a vida maior na tela de peças (`agachado + mão vazia`).

**Observação:**

### 8.5 Peça Carregador de Campo
- Receita: 2 ferros + 3 redstones + 1 Caixa de Engrenagens + 1 lingote de cobre. Confira o visual 3D no golem.
- Equipe num golem, marque uma área com a **Batuta (modo Área)** e deixe outro golem dentro da área ficar com pouca corda (ou zerar).
- Verifique se o Carregador de Campo vai até o colega, religa e enche até ~90% sem o colega fugir no meio da recarga, e depois volta para uma Estação de Carregamento quando ele próprio cair abaixo de 20%.

**Observação:**

### 8.6 Integração completa no JEI e receitas customizadas
*(Reinicie o jogo depois que terminar sua sessão atual para ver estas mudanças.)*
- **Fornão e Mesa Avançada no JEI:** pressione `U` sobre o **Fornão** (deve abrir a aba de Fornalha) e sobre a **Mesa Avançada** (deve abrir a aba de Crafting; com a tela dela aberta, clique no **`+`** de uma receita para desenhar na grade).
- **Aba Montadora de Golems:** pressione `U` na **Montadora** ou `R` num **Golem Montado** / peça. Confira os ingredientes com quantidades, o slot dourado de catalisador, os tempos (Argila e +Redstone), o texto do operador e o aviso do buff Vigoroso. Com a Montadora aberta, teste clicar no **`+` do JEI** para selecionar a receita direto.
- **Aba Estruturas Multibloco:** pressione `R` ou `U` em qualquer controlador (Fornão, Prateleiras, Gerador, Estação de Carregamento, Mesa Avançada, Montadora) ou no Porto de Golem. Confira dimensões, quantidade exata de cada bloco (clicável no JEI), operador exigido e peça de braço.
- **Aba Despertar Golems:** pressione `U` no **Chapéu de Palha** ou **Coração de Despertar** e confira os 2 blocos empilhados + atributos e especialidades de cada material.
- **Aba Energia, Conserto e Buffs:** pressione `U` na **Estação de Carregamento**, **Gerador**, **Caixa de Engrenagens** ou **Carregador de Campo** e confira conserto por material (cura exata), geração de rotação por golem, catalisadores e recarga em campo.
- **Receitas customizadas (datapack/KubeJS):** qualquer receita JSON com `"type": "golemmancy:golem_assembly"` (com `ingredients`, `result`, `ticks` e opcional `allow_vigor`) passa a entrar automaticamente na tela da Montadora e no JEI.

**Observação:**

### 8.7 Porto de Rotação e conexão exata das Caixas de Engrenagens
*(Atenção: estruturas antigas já montadas no mundo precisarão ser desmontadas e remontadas com os novos portos — use `Shift + clique` no controlador ou veja a lista exata no JEI.)*
- **Receita do Porto de Rotação (faz 2):** 4 tábuas nos cantos, 4 lingotes de ferro nas bordas, 1 Caixa de Engrenagens no centro.
- Segure o controlador do **Gerador de Energia** ou de qualquer **Estação de Carregamento**: confira a silhueta com cores distintas por tipo de porto — **azul** = Porto de Golem, **âmbar/laranja** = Porto de Rotação, **roxo** = Porto de Upgrade.
- Teste encostar uma linha de **Caixas de Engrenagens** na casca normal do Gerador ou Carregador: a rotação **não** deve passar.
- Agora ligue o **Porto de Rotação** do Gerador ao **Porto de Rotação** do Carregador (diretamente ou via Caixas de Engrenagens): a rotação deve fluir normalmente e a tela do Gerador deve contar o carregador ligado.

**Observação:**

### 8.8 Estações de Carregamento de 1, 2 e 4 vagas simultâneas
- **Carregador Simples (1 vaga, `3×2×3`, 2.400 rot):** 1 Porto de Golem (esquerda), 1 Porto de Upgrade (direita), 1 Porto de Rotação (atrás).
- **Carregador Duplo (2 vagas, `5×2×3`, 4.800 rot):** receita = 2× Estação de Carregamento + 5 ferros + 1 Caixa de Engrenagens + 1 Bloco de Redstone. Tem 2 Portos de Golem nas laterais, 1 Porto de Rotação e 1 Porto de Upgrade atrás.
- **Carregador Quádruplo (4 vagas, `5×2×5`, 9.600 rot):** receita = 2× Carregador Duplo + 5 ouros + 1 Porto de Rotação + 1 Bloco de Redstone. Tem 2 Portos de Golem, 2 Portos de Upgrade nas laterais de trás e 2 Portos de Rotação na parede traseira.
- Abra a tela de qualquer carregador e confira o novo contador **`Vagas: X/Y`** no topo direito da barra de rotação.
- Deixe 2 golems com corda baixa irem ao **Carregador Duplo** (ou 4 golems no **Quádruplo**): confira se eles param em **vagas separadas lado a lado na frente da estrutura** e recarregam todos ao mesmo tempo sem empilhar.
- Confira as 3 estruturas na aba **Estruturas Multibloco** do JEI (pressione `R` ou `U` no Porto de Rotação, Porto de Upgrade ou nos controladores).

**Observação:**

### 8.9 Portos de Upgrade nas estruturas existentes
- Confira a silhueta (blocos **roxos**) e a aba de **Estruturas Multibloco** no JEI para todas as estruturas atualizadas:
  - **Fornão:** 1 Porto de Upgrade (centro da parede de trás).
  - **Gerador de Energia:** 1 Porto de Upgrade (lateral esquerda) + 1 Porto de Rotação (atrás).
  - **Estações de Carregamento:** 1 Porto de Upgrade (1 e 2 vagas) ou 2 Portos de Upgrade (4 vagas).
  - **Montadora de Golems:** 2 Portos de Upgrade (parede de trás — para desempenho + Suco/líquidos).
  - **Mesa Avançada:** 3 Portos de Upgrade (parede de trás — para desempenho + líquido + energia, que vão desbloquear novos craftings na próxima etapa).

**Observação:**

### 8.10 Correção da tela de peças do golem (status sem sobreposição)
- Abra o inventário de peças (`agachado + mão vazia`) de golems de **Palha**, **Madeira**, **Lã** e **Argila** (incluindo um golem **Vigoroso**).
- Confira que os espaços de **Coração (Core)** ficam limpos no topo à direita, todas as 5 linhas de status (**Cérebro**, **Corda**, **Vida**, **Capacidade**, **Armadura**) aparecem organizadas **abaixo** deles sem nada tapando, e o selo **`★ Vigoroso`** aparece centralizado logo abaixo do retrato do golem.

**Observação:**

---

## Estruturas restantes (formas provisórias + acoplamento de upgrades)

### E.1 Bombas (Suco, Água e Lava — 3×3×3)
- Pegue os controladores **Bomba de Suco**, **Bomba d'Água** e **Bomba de Lava** na aba criativa (ou consulte a receita e blocos no JEI).
- Teste a **silhueta** ao segurar o controlador, construa com **`Shift + clique direito`** (no criativo é de graça), clique para abrir a tela e verifique o resumo, a contagem de portos (1 Golem + 1 Upgrade) e o status mudando de **Sem operador** para **Pronta** ao atribuir um golem com a Batuta.

**Observação:**

### E.2 Mineradoras (Inicial 3×3×3, Média 3×4×3 e Avançada 5×4×5)
- Monte as três mineradoras e compare a escala crescente entre elas (incluindo os **3 Portos de Upgrade** da Mineradora Avançada, já com espaço para o Upgrade do Nether).
- Confira o visual dos blocos controladores e das formas provisórias, além das entradas no JEI.

**Observação:**

### E.3 Produção e Processamento (7 estruturas)
- Monte e confira na tela + JEI: **Farm Aquática** (`5×3×5`), **Suqueira** (`3×3×3`), **Decantador** (`3×3×3`), **Eletrificador** (`3×4×3` com para-raios no topo), **Processador de Madeira** (`3×2×3`), **Mobtrap** (`5×4×5`) e **Cultivador de Cérebros** (`3×3×3`).
- Anote nas observações se quer ajustar tamanho, quantidade de portos ou materiais de alguma delas antes de fazermos as esquemáticas e funcionalidades.

**Observação:**

### E.4 Estruturas Avançadas e Fim de Jogo (3 estruturas)
- Monte e confira a proporção no mundo: **Portal Dimensional** (`5×4×3`), **Estação de Transporte Distante** (`5×4×5` com topo de balão) e **Montador da Golem Mãe** (`5×5×5`, 4 Portos de Golem + 3 Portos de Upgrade).

**Observação:**

### E.5 Estoques Multibloco (6 estruturas: Pequeno e Grande para Itens, Líquidos e Energia)
- Monte os 6 estoques (**Pequeno** `3×2×3` e **Grande** `3×3×3` de **Itens**, **Líquidos** e **Energia**).
- Confira que **não exigem operador** (já entram em **Pronta** ao montar) e que os Estoques de Energia já trazem **Portos de Rotação** (`1` no Pequeno, `2` no Grande).

**Observação:**

### E.6 Upgrades de Estrutura (3 blocos únicos + 2 multiblocos 2×2 — D103)
- **Blocos únicos:** coloque **Upgrade de Combustão**, **Upgrade de Energia** e **Upgrade de Líquidos** encostados em um **Porto de Upgrade** de uma estrutura montada (ex.: Mesa Avançada ou Fornão) e clique com a mão vazia:
  - Solto → avisa que está solto.
  - Encostado em 1 estrutura → mostra o nome da estrutura acoplada.
  - Encostado entre 2 Portos de Upgrade de 2 estruturas montadas → avisa que está compartilhado entre 2 estruturas (metade da eficiência em cada).
- **Multiblocos 2×2:** construa o **Upgrade de Manivela** (`2×2×2`) encostado num Porto de Upgrade (aceita golem terrestre, recusa golem de lã) e o **Upgrade do Nether** (`2×2×2`) encostado num Porto de Upgrade da **Mineradora Avançada**: abra a tela e confira que mostram **`Acoplado a 1 estrutura(s) pelo Porto de Upgrade`**.

**Observação:**


---

## Etapa 9A — Golem de Cobre, Chunks Especiais, Suco, Bombas e Estoques de Líquidos

### 9.1 Golem de Cobre
- Empilhe **2 Blocos de Cobre** (ou Cobre Cortado) e use o **Coração de Despertar**: deve despertar o **Golem de Cobre** (compacto, bobina vermelha nas costas e anteninha na cabeça; 18 de vida, 2 de armadura, 15.000 de corda máxima, 2 corações + pernas).
- Teste produzi-lo mais barato na **Montadora de Golems** (`Golem de Cobre (Montado)`), inclusive no JEI.
- Fira um Golem de Cobre e teste o conserto na **Estação de Carregamento** com **Lingote de Cobre** (+6 vida) ou **Bloco de Cobre** (+18 vida).

**Observação:**

### 9.2 Chunks Especiais e Detector de Chunks
- Receita do **Detector de Chunks**: 4 lingotes de cobre + 1 bússola + 1 redstone + 1 fragmento de ametista.
- Ande por várias chunks clicando com o botão direito segurando o Detector: ele deve tocar som e mostrar na barra de ação se a chunk tem **Suco**, **Lava**, **Rica em Minérios** (ou mais de um ao mesmo tempo) ou se está sem reservas.

**Observação:**

### 9.3 Fluido Suco, Chave Inglesa e Bombas (Água, Suco e Lava)
- Receita da **Chave Inglesa**: 2 ferros + 2 cobres (também na Montadora). Confira o visual 3D equipada nos braços do golem.
- **Bomba de Suco:**
  - Monte numa chunk **sem Suco** com operador → a tela deve avisar **`Chunk sem reserva`** e não produzir.
  - Monte numa chunk **com Suco** sem Chave Inglesa → avisa **`Operador sem a peça certa`**. Equipe a **Chave Inglesa** (com Golem de Cobre gera +25% mais rápido!) e veja a barra verde-dourada de **Suco** encher.
  - Tente montar uma **2ª Bomba de Suco na mesma chunk** → deve acusar **`Limite da chunk atingido`**.
  - Clique com um **balde vazio** no controlador da bomba → recebe um **Balde de Suco** (pode até despejar no chão para ver o Suco brilhante!).
- **Bomba d'Água e Bomba de Lava:** confira que a Bomba d'Água funciona em qualquer chunk e a Bomba de Lava exige chunk com Lava (máximo 2 por chunk).

**Observação:**

### 9.4 Tanque de Líquido, Transporte por Golems e Estoques de Líquidos
- Receita do **Tanque de Líquido** (peça de braço): 4 cobres + 4 vidros + 1 balde (também na Montadora). Confira o visual 3D nos braços do golem.
- Monte um **Estoque de Líquidos (Pequeno — 1 tipo, 64 baldes)** ou **Grande (4 tipos, 64 baldes cada)**.
- Com a **Batuta (modo Rota)**, selecione um golem com **Tanque de Líquido** (Golem de Cobre carrega **8 baldes** por viagem; outros carregam **4**), clique no **Porto de Golem da Bomba** (coleta, azul) e `Shift + clique` no **Porto de Golem do Estoque de Líquidos** (entrega, laranja).
- Acompanhe o golem indo buscar Suco/Água/Lava na Bomba e enchendo o Estoque de Líquidos — confira a barra colorida na tela do Estoque e a indicação do líquido carregado na tela de peças do golem (`agachado + mão vazia`). No Estoque Grande, mande outro golem levar Água para o mesmo Estoque e confira que Água e Suco ficam em tanques separados sem misturar.

**Observação:**


### 9.5 Estoques de Itens, Líquidos e Energia / RF (acesso exclusivo por golems + configuração interna)
- **Regra geral dos 6 Estoques:** o jogador **não consegue** colocar nem tirar itens, baldes ou RF manualmente — apenas golems acessam pelos Portos de Golem (e o Gerador carrega RF via Porto de Rotação).
- **Estoques de Itens (Pequeno = 1 tipo · Grande = 4 tipos; 4.096 itens cada):**
  - Na tela, clique num compartimento segurando um item para **travar o filtro fantasma** (borda dourada + `★`, sem gastar o item!). Clique com botão direito para destravar/limpar.
  - Confira que `Shift + clique` e cliques comuns **não** transferem itens do/para o jogador.
  - Mande um golem levar itens de um baú misto para o **Porto de Golem**: ele só leva o item travado (ou até 1/4 tipos conforme o tamanho).
- **Estoques de Líquidos (Pequeno = 1 tipo · Grande = 4 tipos; 64 baldes cada):**
  - Confira que clicar com balde no controlador **não** despeja nem retira líquido.
  - Na tela, clique num tanque segurando um balde cheio (ex.: Balde de Suco ou Água) para **travar o filtro fantasma** sem gastar o balde (botão direito limpa). Só golems com Tanque de Líquido entregam/retiram pelos Portos de Golem.
- **Estoques de Energia / RF (Pequeno `100.000 RF` · Grande `500.000 RF`):**
  - Na tela, teste o botão de configuração **Fluxo**: `Entrada e Saída` → `Somente Entrada` → `Somente Saída`.
  - Ligue um **Gerador de Energia** pelo **Porto de Rotação** com Caixas de Engrenagens e veja que carrega em `Entrada e Saída`/`Somente Entrada` e para de receber em `Somente Saída`.

**Observação:**


---

## Etapa 9B — Upgrades Ativos, Manivela 2×2, Supervigoroso com Suco, Mesa Avançada (Líquido/RF), Bateria de Cobre e Golem de Lã (RF)

### 9.6 Upgrade de Manivela (`2×2×2`)
- Monte o **Upgrade de Manivela** encostado no **Porto de Upgrade** de um **Fornão**, **Mesa Avançada**, **Montadora**, **Bomba** ou **Gerador** (deixe a frente do controlador da Manivela livre para o golem operador).
- Atribua um golem terrestre (Palha, Madeira, Argila ou Cobre) com a Batuta: confira na tela da Manivela **`Ativa: acelerando estrutura em +50%`** e veja a máquina acelerar! (Na Montadora, acumula com Redstone!)
- Monte uma **2ª estrutura** encostando o Porto de Upgrade dela na mesma Manivela: confira que a Manivela para com o aviso **`Manivela não divide`** / **`Erro: toca 2 estruturas (máx. 1)`**.

**Observação:**

### 9.7 Upgrades de Combustão, Líquidos e Energia no Fornão (+ eficiência 50% compartilhada)
- Clique direito em cada upgrade de bloco único (**Combustão**, **Líquidos**, **Energia**) para abrir a **tela nova** dele: confira a reserva (combustível / `8.000 mB` / `32.000 RF`) e a linha **`Acoplado (100% de eficiência)`**.
- **Fornão sem carvão interno:** teste alimentar o Fornão usando cada um dos 3 upgrades encostados no Porto de Upgrade:
  - **Combustão:** coloque carvão/madeira (à mão na tela ou por golem transportador).
  - **Líquidos:** coloque **Lava** (balde no bloco ou golem com Tanque) ou **Suco** — o Fornão queima 100 mB por ciclo.
  - **Energia:** alimente com RF (via Golem de Lã) — o Fornão consome 400 RF por ciclo.
- **Divisão entre 2 estruturas:** encoste um mesmo upgrade entre os Portos de Upgrade de **2 estruturas montadas** e confira na tela **`Dividido em 2 estruturas (50% ef.)`** (rende metade / consome o dobro).

**Observação:**

### 9.8 Buff ★ Supervigoroso com Suco na Montadora
- Encoste um **Upgrade de Líquidos** no Porto de Upgrade da **Montadora de Golems** e abasteça com pelo menos **1.000 mB de Suco** (balde ou golem com Tanque de Líquido).
- Monte qualquer golem (ex.: Golem de Palha ou Cobre): o item produzido deve vir brilhando como **`★ Supervigoroso (Suco)`** (`+50% corda, +40% vida e +15% velocidade`).
- Coloque o golem no mundo e abra a tela de peças (`agachado + mão vazia`): confira o selo verde **`★ Super`** abaixo do retrato, a vida maior e a velocidade maior.

**Observação:**

### 9.9 Mesa Avançada (Receitas de Líquido e Energia) + Bateria de Cobre + JEI
- Abra o **JEI** e confira a nova aba **`Mesa Avançada (Líquido e RF)`** com as 5 receitas (incluindo **Bateria de Cobre**, Coração de Despertar energizado, Engrenagens em lote, Terracota hidratada e Pedra Luminosa energizada).
- Na tela da **Mesa Avançada**, teste selecionar uma receita avançada tanto pelos botões **`<`** / **`>`** quanto pelo botão **`+`** do JEI (confira os requisitos em mB/RF e os selos `mB`, `RF`, `+50%` na parte inferior).
- Sem os upgrades encostados nos Portos de Upgrade, a tela deve avisar **`Falta upgrade`**; com upgrades vazios, **`Sem líquido`** / **`Sem energia`**.
- Encoste **Upgrade de Líquidos** (com Suco) + **Upgrade de Energia** (com RF) e produza a **Bateria de Cobre**:
  - Equipe a **Bateria de Cobre** no encaixe de **Coração** de qualquer golem e confira o modelo 3D no peito e o bônus **`+6000 corda máxima`**.

**Observação:**

### 9.10 Transporte Aéreo de RF pelo Golem de Lã
- Encoste um **Upgrade de Energia** no Porto de Upgrade de um **Gerador de Energia** funcionando (golem correndo na roda): abra a tela do Upgrade de Energia e veja o RF subir sozinho!
- Coloque outro **Upgrade de Energia** (ex.: na Mesa Avançada ou no Fornão) ou monte um **Estoque de Energia** a alguns blocos de distância.
- Com a **Batuta (modo Rota)**, selecione um **Golem de Lã**:
  - Clique no Upgrade de Energia do Gerador → **`Coleta de RF marcada`**;
  - `Shift + clique` no Upgrade de Energia de destino (ou no Porto de Golem do Estoque de Energia) → **`Entrega de RF marcada`**.
- Veja o Golem de Lã voar levando **4.000 RF por viagem** (ou **12.000 RF** se você equipar a **Bateria de Cobre** no coração dele!). Confira também o indicador `⚡ X / Y RF` ao clicar nele com a mão vazia ou na tela de peças.

**Observação:**


---

## Etapa 10 — Golems de Pedra e Ferro, Picaretas e Mineradoras (com Upgrade do Nether)

### 10.1 Golem de Pedra
- Empilhe **2 Pedras** (ou Pedregulho, Tijolos de Pedra, Pedra Lisa ou Ardósia) e use o **Coração de Despertar**: deve despertar o **Golem de Pedra** (largo, baixo e pesado; 30 de vida, 4 de armadura, 16.000 de corda, 2 corações).
- Teste produzi-lo mais barato na **Montadora de Golems** (`Golem de Pedra (Montado)`) e confira na aba **Despertar** do JEI.
- Teste a **imunidade a fogo/lava** e o conserto na Estação de Carregamento com Pedregulho/Pedra (`+5`) ou Tijolos de Pedra/Pedra Lisa (`+10`).

**Observação:**

### 10.2 Golem de Ferro (3 corações e Montadora)
- Empilhe **2 Blocos de Ferro** e use o **Coração de Despertar**: deve despertar o **Golem de Ferro** (alto, ombros largos, emblema azul no peito; 40 de vida, 6 de armadura, 18.000 de corda, **3 encaixes de coração**!).
- Abra a tela de peças (`agachado + mão vazia`) e confira os **3 encaixes de coração** alinhados sem encostar em nenhum texto (teste equipar 2 Baterias de Cobre + 1 Placa de Armadura!).
- Coloque-o para operar a **Montadora de Golems** (com Mãos Hábeis) ou o **Fornão / Mesa Avançada**: confira que trabalha **+50% mais rápido** (mais rápido que o Golem de Argila!).
- Teste o conserto com Lingote de Ferro (`+10`) ou Bloco de Ferro (`+30`).

**Observação:**

### 10.3 Picaretas de Golem em 3 níveis
- Receitas: **2 picaretas + 1 bloco/lingote** (Pedra, Ferro e Diamante) — confira os modelos 3D equipados nos braços dos golems.

**Observação:**

### 10.4 Mineradoras (Inicial, Média e Avançada) + Chunks Ricas em Minérios + JEI
- Use o **Detector de Chunks** até achar uma chunk **`Rica em Minérios`**.
- **Mineradora Inicial (`3×3×3`):**
  - Teste montar numa chunk **sem minérios** → avisa **`Chunk sem reserva`**.
  - Monte numa chunk **Rica em Minérios**: sem picareta avisa **`Operador sem a peça certa`**; com **Picareta de Pedra+** (Golem de Pedra trabalha **+30% mais rápido!**) começa a extrair Pedregulho, Carvão, Cobre e Ferro para os 6 slots de saída (golems transportadores retiram pelos Portos de Golem).
  - Tente montar uma **5ª Mineradora Inicial na mesma chunk** → avisa **`Limite da chunk atingido`** (máximo 4 de cada nível por chunk).
- **Mineradora Média (`3×4×3`):**
  - Recusa Picareta de Pedra; aceita **Picareta de Ferro ou Diamante**.
  - Encoste **Upgrade de Energia** (com RF → `+50% vel.`), **Upgrade de Líquidos com Suco** (`2×` drops!) ou **Água** (`+25% vel.`) e/ou **Manivela** (`+50% vel.`) e confira os selos na tela da Mineradora.
- **JEI:** abra a nova aba **`Mineradoras`** e confira os 22 minérios/recursos com a **chance percentual exata**, picareta mínima e bônus.

**Observação:**

### 10.5 Mineradora Avançada + Upgrade do Nether (`2×2×2`)
- Monte a **Mineradora Avançada (`5×4×5`)** numa chunk Rica em Minérios com operador equipado com **Picareta de Diamante**: confira que extrai Ouro, Redstone, Ferro, Diamante, Esmeralda e Obsidiana.
- Encoste o **Upgrade do Nether (`2×2×2`)** num Porto de Upgrade dela e monte-o: abra a tela da Mineradora Avançada e confira mudar para **`Modo: Nether (Upgrade ativo!)`** (barra vermelha) e passar a extrair **Quartzo, Pepita de Ouro, Pó de Pedra Luminosa, Creme de Magma, Rocha do Nether e Detritos Ancestrais**!

**Observação:**


---

## Ajustes de UX/UI + Etapa 11 — Pesquisa, Livro da Árvore, Cultivador de Cérebros e Cérebros Simples/Avançados

### 11.1 Correção de textos/layouts em todas as telas + Highlight de Upgrades + Detector 3×3
- **Highlight ao segurar upgrades:** segure qualquer upgrade na mão (**Combustão**, **Energia**, **Líquidos**, **Manivela** ou **Nether**) perto de estruturas montadas com Portos de Upgrade:
  - Os **Portos de Upgrade** montados devem brilhar em **roxo** e todos os **espaços vazios encostados** onde o upgrade pode ser colocado devem pulsar em **verde-ciano**.
- **Detector de Chunks em 3×3:** clique direito com o **Detector de Chunks** e confira o **mapa colorido 3×3** no chat (`S`=Suco, `L`=Lava, `M`=Minérios, `<centro>` e `↑ Norte`) + o resumo rápido na barra de ação.
- **Telas revisadas:** abra as telas com nomes/status mais longos (**Estação de Carregamento (4 vagas)**, **Mineradora Avançada**, **Bomba de Suco**, **Estoques de Itens/Líquidos/Energia**, **Upgrades**, **Interface de Armazenamento**, **Mesa Avançada**, **Montadora**, **Estações genéricas**):
  - Nenhum texto deve vazar para fora do painel nem sobrepor título/status/selos (títulos encurtados mostram `…` e exibem o texto completo no tooltip ao passar o mouse no cabeçalho).

**Observação:**

### 11.2 Cérebros Simples (N1) e Avançado (N2) + Cultivador de Cérebros
- Monte o **Cultivador de Cérebros (`3×3×3`, 2 Portos de Golem, 2 Portos de Upgrade)** e encoste **Upgrade de Líquidos** (com Suco) + **Upgrade de Energia** (com RF).
- Coloque uma **Bancada de Pesquisa** a até **4 blocos** do Cultivador e confira o selo **`+50% Pesq`** na tela dele!
- Cultive um **Cérebro Simples** (`4 papel + 4 redstone + 2 ouro + 500 mB Suco`) e um **Cérebro Avançado** (`1 Cérebro Simples + 2 diamantes + 4 pedra luminosa + 1.000 mB Suco + 2.000 RF`).
- Equipe o **Cérebro Simples** num Golem de Palha: confira o modelo 3D na cabeça, a área máxima subindo para **15×15 (raio 7)** na Batuta (modo Área) e que o Palha **recusa** o Cérebro Avançado (enquanto Madeira/Argila/Cobre/Pedra/Ferro aceitam!).

**Observação:**

### 11.3 Bancada de Pesquisa, Pena e Tinteiro e Livro de Pesquisa
- Receitas: **Livro de Pesquisa** (`1 livro + 1 pena + 1 trigo`), **Pena e Tinteiro** (`1 pena + 1 bolsa de tinta + 2 papéis`), **Bancada de Pesquisa** (`1 pena + 1 estante + 1 mesa de trabalho + tábuas`).
- Clique direito segurando o **Livro de Pesquisa**: confira a **Árvore de Pesquisa** visual com 12 tecnologias em 4 ramos (Plantações, Produção, Líquidos, Combate), cores de status (verde = concluído, azul = disponível, cinza = bloqueado) e tooltips detalhados ao passar o mouse nos nós.
- Na **Bancada de Pesquisa**, escolha **`Colheita Eficiente`** (`< >`), coloque `16 trigo + 16 troncos`:
  - Teste o botão **`Pesquisar`** (avança +20% por clique até concluir e avisa no chat!) **ou** coloque um **Golem de Madeira** com **Pena e Tinteiro** ao lado da Bancada e veja a barra encher sozinha (`Golem pesquisando`).
- Abra novamente o **Livro de Pesquisa** e confira o nó concluído em verde e o próximo nó (`Silvicultura`) desbloqueado em azul!

**Observação:**


---

## Etapa 12 — Ordens Avançadas, Ferramentas do Jogador e Peças Utilitárias

### 12.1 Varinha de Recolher (`Golem Recolhido`)
- Receita da **Varinha de Recolher**: `1 pérola de ender + 1 lingote de ouro + 1 graveto` (diagonal).
- Pegue um golem já equipado com peças, buff (ex.: `★ Supervigoroso`), carga nas mãos e rota marcada, e clique direito nele com a **Varinha de Recolher**:
  - A varinha não é consumida; você recebe o item **`Recolhido: <golem>`** brilhando no inventário (confira no tooltip: buff, corda %, peças e se tem ordens).
- Clique direito num bloco com o **Golem Recolhido**: o golem volta ao mundo **idêntico** (mesmas peças, carga, corda, buff, pontos e filtros).

**Observação:**

### 12.2 Copiar e Colar Configurações (Batuta modo Copiar + Cartão de Configuração)
- **Pela Batuta:** troque para o novo modo **`Copiar`** (`Shift + rodinha do mouse`):
  - **`Shift + clique direito`** num golem já configurado → copia todas as ordens dele (pontos, filtros, área, distribuição, carregador e bloco de caminho);
  - **`Clique direito normal`** em outro golem → cola as ordens! Teste colar ordens de um golem com Cérebro Simples (3 pontos, área 15×15) num Golem de Palha com Chapéu: ele deve aplicar o que cabe (1 ponto, área 9×9) e avisar o que foi ajustado.
- **Pelo Cartão de Configuração:** receita `2 papéis + 1 pepita de ouro + 1 redstone` (pode guardar em baús):
  - `Shift + clique` no golem salva no cartão (o cartão passa a brilhar e mostra resumo no tooltip);
  - `Clique` em outro golem aplica; `Shift + clique no ar` limpa o cartão.

**Observação:**

### 12.3 Múltiplos Pontos de Coleta/Entrega e 5 Modos de Distribuição
- Equipe um **Cérebro Simples** (suporta até **4 pontos por lado**) ou **Cérebro Avançado** (até **8 pontos por lado**) num golem (ex.: Golem de Madeira).
- Com a Batuta no modo **Rota**, marque **2 ou mais baús de coleta** (clique) e **2 ou mais baús de entrega** (`Shift + clique`):
  - Confira o destaque mostrando **todos** os baús azuis e laranjas ao mesmo tempo; clicar de novo num baú já marcado remove aquele ponto.
- Abra a **tela de peças do golem** (`agachado + mão vazia`) e clique no novo botão **`Dist: Rodízio`** (na faixa inferior, sem sobrepor nada) para alternar entre **Rodízio**, **Prioridade**, **Mais próximo**, **Mais distante** e **Aleatório**:
  - Em **Rodízio**, confira que o golem alterna entregas entre os baús;
  - Em **Prioridade**, encha o 1º baú e veja o golem pular automaticamente para o 2º!

**Observação:**

### 12.4 Coleta de Itens do Chão, Aspirador de Pó e Barril de Carga
- Receitas:
  - **Aspirador de Pó** (Coração): `1 funil + 2 cobres + 3 ferros + 1 redstone`;
  - **Barril de Carga** (Coração): `1 barril + 3 ferros + 2 couros` (**+32 de carga por viagem** — confira na tela de peças e no modelo 3D no peito!).
- Marque uma **Área** (Batuta modo Área) + um **ponto de entrega** (Batuta modo Rota, `Shift + clique`, sem ponto de coleta) num golem terrestre (ex.: Golem de Palha ou Madeira):
  - Jogue itens soltos no chão dentro da área e veja o golem recolher tudo e levar para o baú (respeitando o filtro do ponto de entrega se você configurar um!).
  - Equipe o **Aspirador de Pó** no coração: confira o modelo 3D no peito, o **+2 no raio máximo da área** e o golem puxando itens do chão a até **4,5 blocos** de distância!

**Observação:**

### 12.5 Bloco de Caminho Preferido (+25% Velocidade)
- Abra a **tela de peças do golem** (`agachado + mão vazia`), pegue qualquer bloco no cursor do inventário (ex.: **Caminho de Terra** ou **Tijolos de Pedra**) e clique no botão **`Caminho`** (à direita do botão de Distribuição):
  - O ícone do bloco aparece dentro do botão; clique com o cursor vazio para limpar.
- Faça uma trilha desse bloco entre os baús e veja o golem correr **+25% mais rápido** ao passar por cima dela!

**Observação:**

### 12.6 Renomear Golems pela Interface
- Abra a tela de peças de qualquer golem (`agachado + mão vazia`) e clique no campo **`Nome do golem...`** (acima dos botões de Distribuição/Caminho).
- Digite um nome (inclusive contendo a letra **`E`** — a tela não deve fechar enquanto digita!) e confirme com **Enter** ou clicando em **`OK`**:
  - Confira o nome atualizando na hora no topo da tela, ao olhar para o golem no mundo, ao selecioná-lo com a Batuta e ao guardá-lo com a **Varinha de Recolher**.
- Apague todo o texto e aperte **Enter** / **`OK`**: o golem deve voltar ao nome padrão (ex.: `Golem de Madeira`).

**Observação:**


---

## Etapa 13 — Combate, Peças de Combate, Blobs de Carne e Portal Dimensional

### 13.1 Armas e Defesas de Combate (6 Peças)
- **Braços:**
  - **Espada de Golem** (`2 espadas de ferro + 2 ferros + 1 ouro`): corpo-a-corpo (6 dano; Ferro +25%).
  - **Lança de Golem** (`1 diamante + 2 ferros + 2 gravetos`): alcance longo (5 dano a 3,8 blocos).
  - **Besta de Golem** (`1 besta + 2 ferros + 2 fios`): dispara virotes à distância (até 10 blocos).
  - **Lança-Chamas de Golem** (`2 Essências de Blob + 2 varas de blaze + 2 cobres + 1 ferro`): dano em área curta + incendeia inimigos com partículas de chama!
- **Coração:**
  - **Escudo de Golem** (`1 escudo + 5 ferros + 1 ouro`): **+6 armadura** e **−25% de dano recebido** (combine **Lança + Escudo** ou **Espada + Escudo**!).
  - **Explosão de Gelo** (`2 Essências de Blob + 4 gelos compactados + 2 diamantes + 1 ferro`): quando o golem fica com menos de 35% de vida ou pega fogo/lava, solta uma onda gélida (apaga fogo, transforma lava próxima em obsidiana/pedregulho e congela inimigos com Lentidão III + dano).
- Marque uma **Área** (Batuta modo Área) num golem equipado com arma e solte mobs hostis (ex.: Zumbi) dentro da área para testar a patrulha e os modelos 3D das armas.

**Observação:**

### 13.2 Blobs de Carne (3 Níveis + Regra "Só Golems Matam")
- Use o **Ovo Gerador de Blob de Carne** (ou o Portal Dimensional) para ver o modelo 3D pulsante do **Blob de Carne**.
- Tente bater no Blob à mão ou com espada de jogador: o dano deve ser **bloqueado** com o aviso vermelho **`Apenas golems conseguem ferir Blobs de Carne!`**.
- Veja o Blob atacar seus golems e os golems lutadores revidarem até matá-lo, soltando **Essência de Blob** (e **Núcleo de Blob** nos níveis 2 e 3).
- Confira que um Blob deixado sozinho por **60 s** derrete sozinho com partículas de fumaça (anti-lag).

**Observação:**

### 13.3 Portal Dimensional Funcional (Arena, Níveis 1/2/3 e JEI)
- Monte o **Portal Dimensional (`5×4×3`, 2 Portos de Golem, 2 Portos de Upgrade)** com um espaço plano e limpo à frente (arena `9×5×9`).
  - Se obstruir a frente com blocos, a tela deve avisar **`Arena obstruída`**.
  - Tente atribuir um golem **sem arma** como operador → deve ser recusado (`Operador sem a peça certa` / não aceita).
- Atribua um **Golem de Ferro** com **Espada/Lança + Escudo** como operador do Portal (e, se quiser, coloque outros golems com **Besta** ou **Lança-Chamas** patrulhando a arena pela Batuta + um golem **Coletor com Aspirador** recolhendo os espólios!).
- Coloque **Carne Podre / Osso / Olho de Aranha / Pedra do Nether** no Portal e alterne o botão de nível na tela:
  - **Nível 1 (Menor, 20 HP):** só catalisador → dropa Essência de Blob;
  - **Nível 2 (Voraz, 45 HP):** exige Upgrade de Líquidos (250 mB Suco) ou Energia (1.000 RF) → chance de Núcleo de Blob;
  - **Nível 3 (Abissal, 90 HP):** exige ambos (500 mB Suco + 2.000 RF) → **Núcleo de Blob garantido**!
- Confira o limite anti-lag (`Blobs: 4/4` → `Arena cheia (4/4)`), o contador de `Abatidos`, e a nova ficha do **Portal Dimensional** no **JEI**.

**Observação:**


---

## Etapa 14 — A Golem Mãe (Montador por Estágios, Luta Final e Troféu)

### 14.1 Montador da Golem Mãe (4 Estágios Contínuos)
- Monte o **Montador da Golem Mãe (`5×5×5`, 4 Portos de Golem, 3 Portos de Upgrade)** e atribua um **Golem de Argila ou Ferro com Mãos Hábeis** como operador.
- Encoste **Upgrade de Líquidos** (Suco) e **Upgrade de Energia** (RF) nos Portos de Upgrade (Manivela também acelera o consumo!).
- Abasteça (pela tela ou com golems pelos 4 Portos de Golem) os **4 estágios contínuos** (confira a barra 0–100% com 4 divisórias, os fantasmas dos itens mudando a cada estágio e as partículas crescentes no interior oco `3×3×3`):
  - **Estágio 1:** 16 Blocos de Ferro + 16 Blocos de Cobre + 2.000 mB Suco;
  - **Estágio 2:** 8 Diamantes + 8 Detritos Ancestrais + 10.000 RF;
  - **Estágio 3:** 2 Cérebros Avançados + 4 Baterias de Cobre + 4.000 mB Suco;
  - **Estágio 4:** 8 Núcleos de Blob + 16 Essências de Blob + 20.000 RF.
- Confira também a ficha do **Montador da Golem Mãe** no **JEI**.

**Observação:**

### 14.2 A Luta Final (Limite de 1–8 Lutadores, 2 Fases e Recuo −25%)
- Com o Montador em **100%**, teste clicar em **`Despertar a Golem Mãe`**:
  - Sem nenhum lutador perto → recusa e avisa;
  - Com **9 ou mais lutadores** perto → recusa avisando o limite de **8**;
  - Posicione seu pequeno exército (ex.: **6 a 8 Golems de Ferro** com Espada/Lança/Besta/Lança-Chamas + Escudo/Explosão de Gelo + Supervigoroso!) e clique em **`Despertar a Golem Mãe`**.
- Durante a luta (barra de boss roxa **`A Golem Mãe`**, 500 HP):
  - Tente bater como jogador → dano bloqueado (`Apenas seus golems conseguem ferir a Golem Mãe!`);
  - Veja ela usar golpe pesado, onda de choque sísmica e, abaixo de **50% de vida**, despertar com partículas de portal e invocar **2 Blobs Vorazes** auxiliares;
  - Opcional: teste o recuo (se todos os golems morrerem por 10 s, ela volta ao Montador e o progresso cai para **75%**).

**Observação:**

### 14.3 Troféu "Amor pelos Filhos"
- Ao derrotar a **Golem Mãe**, confira a mensagem dourada de vitória, os efeitos de totem/som e o drop épico **`Amor pelos Filhos`** (item brilhante roxo/dourado).
- Clique direito em qualquer golem (mesmo ferido e sem corda) segurando **`Amor pelos Filhos`**: o troféu **não** é consumido, solta corações e concede **`★ Supervigoroso`** + **100% de vida e corda**!

**Observação:**


---

## Etapa 15 — Peças de Pernas e Estações Especializadas

### 15.1 Peças de Pernas (Rodas, Pistões e Boia)
- Equipe no encaixe de **Pernas** de qualquer golem que tenha pernas (Madeira, Argila, Cobre, Pedra ou Ferro — Palha recusa) e confira o modelo 3D no lugar das pernas:
  - **Rodas de Golem** (`4 tábuas + 1 Caixa de Engrenagens + 2 ferros`): **+40% de velocidade** no plano!
  - **Pistões de Golem** (`2 pistões + 2 ferros + 1 redstone`): o golem **sobe degraus de 2 blocos** direto sem precisar de escada (+10% velocidade)!
  - **Boia de Golem** (`3 lãs + 2 tábuas + 1 bote de carvalho`): o golem **anda sobre a água sem afundar**!

**Observação:**

### 15.2 Processador de Madeira (`3×2×3`)
- Monte o **Processador de Madeira** (`2 Portos + 1 Upgrade`), atribua um golem (Golem de Madeira trabalha **+30% mais rápido!**) e coloque qualquer tronco na entrada.
- Teste alternar os **4 modos** no botão da tela:
  - **Tábuas:** 1 tronco → **6 tábuas** (+25% chance de 1 Papel);
  - **Gravetos:** 1 tronco → **12 gravetos**;
  - **Tronco Descascado:** 1 tronco → **1 descascado** + 1 graveto;
  - **Lajes:** 1 tronco → **12 lajes**.
- Teste acoplar **Upgrade de Energia** (+50% vel.) ou **Manivela** (+50% vel.) e confira a ficha no **JEI**.

**Observação:**

### 15.3 Farm Aquática (`5×3×5`)
- Monte a **Farm Aquática** (`2 Portos + 2 Upgrades`) com um operador (Golem de Cobre trabalha **+25% mais rápido!**).
- Confira os 6 slots de saída enchendo com **Alga, Bacalhau, Salmão, Saco de Tinta, Fragmento/Cristal de Prismarinho, Concha de Náutilo e Coração do Mar**.
- Encoste **Upgrade de Líquidos** com **Água** (+50% velocidade) ou **Suco** (**2× drops!**) e **Manivela** (+50%) e confira os selos na tela e a ficha no **JEI**.

**Observação:**

### 15.4 Mobtrap (`5×4×5`, Zero Entidades)
- Monte a **Mobtrap** (`2 Portos + 2 Upgrades`): teste que ela **recusa** golem sem arma e **aceita** qualquer golem lutador (Golem de Ferro +25% velocidade!).
- Alterne os **3 modos** no botão da tela e confira os drops nos 6 slots (sem gerar nenhum mob de verdade!):
  - **Overworld:** Carne Podre, Osso, Flecha, Fio, Pólvora, Olho de Aranha (alimenta direto o Portal Dimensional!);
  - **Nether** (500 RF ou 250 mB Suco): Vara de Blaze, Creme de Magma, Pepita de Ouro, Carvão, Lágrima de Ghast;
  - **End / Raro** (1.000 RF + 250 mB Suco): Pérola de Ender, Bola de Slime, Membrana de Phantom, Casco de Shulker.

**Observação:**

### 15.5 Eletrificador (`3×4×3` com Para-Raios) e Lingote Eletrificado
- Monte o **Eletrificador** (`2 Portos + 2 Upgrades`) com céu aberto sobre o para-raios e um operador (Golem de Cobre +25%!).
- Teste carregar a reserva interna (`100.000 RF`) tanto por **Upgrade de Energia** quanto ligando `/weather rain` (**+25 RF/t**) ou `/weather thunder` (**+120 RF/t** e **`+15.000 RF`** quando um raio cai perto!) — confira o indicador de clima na tela.
- Teste as 4 conversões automáticas:
  - `1 Lingote de Ferro` (4.000 RF) → **`1 Lingote Eletrificado`**;
  - `2 Pós de Pedra Luminosa` (2.000 RF) → `4 Redstones`;
  - `4 Carvões` (6.000 RF) → `1 Diamante`;
  - `2 Essências de Blob` (5.000 RF) → `1 Núcleo de Blob`.

**Observação:**


---

## Etapa 16 — Estações Finais (Suqueira, Decantador e Transporte Distante — 100% Funcional)

### 16.1 Suqueira (`3×3×3`)
- Monte a **Suqueira** (`2 Portos de Golem + 2 Portos de Upgrade`) e atribua um operador (Golem de Cobre trabalha **+25% mais rápido!**).
- Clique no botão superior da tela para alternar entre as **4 receitas líquidas** (confira os itens fantasma nos 2 slots de entrada e a barra do tanque de `16.000 mB`):
  - `4 Trigos + 4 Canas-de-Açúcar` → **500 mB de Suco**;
  - `2 Maçãs + 2 Açúcares + 500 mB Água` (via Upgrade de Líquidos) → **1.000 mB de Suco**;
  - `4 Algas` → **1.000 mB de Água**;
  - `2 Cremes de Magma + 4 Pedregulhos` → **1.000 mB de Lava**.
- Teste drenar o tanque tanto clicando com um **Balde vazio** na Suqueira quanto mandando um **Golem com Tanque de Líquido** puxar pelo Porto de Golem (confira também os bônus de Upgrade de Energia `+50%` e Manivela `+50%` e a ficha no **JEI**).

**Observação:**

### 16.2 Decantador (`3×3×3`)
- Monte o **Decantador** (`2 Portos de Golem + 2 Portos de Upgrade`), encoste um **Upgrade de Líquidos** num dos Portos de Upgrade e atribua um operador (Golem de Cobre ou Argila trabalha **+25% mais rápido!**).
- Teste alternar as **4 receitas** na tela (confira que sem Upgrade de Líquidos ou sem fluido suficiente ela avisa `Falta upgrade` / `Sem líquido`):
  - `4 Terras + 250 mB Água` → **8 Bolas de Argila**;
  - `4 Areias + 500 mB Suco` → **4 Pós de Pedra Luminosa**;
  - `4 Pedregulhos + 500 mB Lava` → **2 Obsidianas**;
  - `2 Essências de Blob + 2 Quartzos + 500 mB Suco` → **1 Núcleo de Blob**.
- Confira a coleta automática da saída pelos Portos de Golem, os bônus de Energia/Manivela e a ficha no **JEI**.

**Observação:**

### 16.3 Estação de Transporte Distante (`5×4×5`, Balões de Lã e Correio Global)
- Monte **duas** Estações de Transporte Distante (`2 Portos + 2 Upgrades`) — uma na base e outra longe (ou até no **Nether**!).
- Na estação receptora: abra a tela, digite um **Nome** (ex.: `Base`, testando também digitar a letra `E` — não deve fechar a tela!), clique **`OK`** (ou aperte **Enter**) e clique no botão para trocar para **`Modo: Recebimento`** (repare que o modo Recebimento funciona sem precisar de operador).
- Na estação emissora: dê um **Nome** (ex.: `Mina`), clique em **`>`** ao lado de **Destino** para selecionar `Base` automaticamente, atribua um operador e coloque **1 a 4 Golems de Lã montados** no slot dourado (cada balão carrega **16 itens por viagem**, até 64 itens!).
- Coloque itens nos 6 slots de carga (ou deixe golems entregarem pelo Porto de Golem):
  - Confira a barra azul de viagem, as partículas de nuvem subindo no topo (zero entidades voando!) e os itens aparecendo nos 6 slots de carga da estação `Base` (inclusive com a chunk distante descarregada!).
  - Se enviar **entre dimensões** (ex.: Nether → Overworld), confira o aviso roxo **`Outra dimensão: exige 500 RF`** e teste acoplando um **Upgrade de Energia** com RF.

**Observação:**


---

## Polimento — Livro Guia, Pesquisa Expandida (24 projetos) e Blobs de Tamanhos Aleatórios

### P.1 Livro de Golemancia (Guia em 10 Capítulos + Entrega Grátis)
- Entre num **mundo novo** (ou com um jogador que ainda não recebeu o livro): confira que o **Livro de Golemancia** aparece automaticamente no inventário com uma mensagem dourada de boas-vindas no chat.
- Clique direito no Livro:
  - Confira a aba **`Guia do Mod`** com os **12 capítulos** no índice à esquerda (incluindo **`Primeiros Passos`** e **`Cérebros e Ordens`**), texto bem quebrado sem vazar, rolagem com a roda do mouse e botões **`▲`/`▼`**.
  - Troque para a aba **`Pesquisa (X/24)`** e confira os **6 ramos** (`Plantações`, `Produção`, `Líquidos`, `Mineração`, `Logística`, `Combate`) × **4 projetos** = **24 nós**, com tooltips detalhados e a barra de **Bônus** no rodapé.

**Observação:**

### P.2 Bancada de Pesquisa Expandida (4 Amostras + Bônus Reais na Fábrica)
- Abra a **Bancada de Pesquisa** e navegue pelos 24 projetos (`< >`):
  - Confira os **4 slots de amostra**, os ícones fantasma acima de cada slot e o **tooltip** mostrando o nome e a quantidade exata ao passar o mouse sobre os ícones fantasma.
  - Teste pesquisar manualmente (`+10%` por clique) e também colocando um golem especialista do ramo (Madeira, Argila, Cobre, **Pedra**, **Lã** ou Ferro) equipado com **Pena e Tinteiro** ao lado da Bancada.
  - Conclua um projeto (ex.: `Rotas` no ramo **Logística** ou `Colheita` em **Plantações**) e confira o bônus aparecendo no rodapé da aba Pesquisa do Livro e funcionando de verdade (ex.: golems ganhando **`+2` de capacidade de carga** após `Rotas`!).

**Observação:**

### P.3 Blobs de Carne com Variação Aleatória de Tamanho
- Invoque vários **Blobs de Carne** (pelo Ovo Gerador ou pelo Portal Dimensional):
  - Confira visualmente que cada Blob nasce com um **tamanho diferente** (desde miudinhos `~0,72×` até grandões `~1,42×` do tamanho do nível), com **sombra** e **hitbox** proporcionais!
  - Compare em combate: Blobs menores se movem mais rápido e têm menos vida; Blobs maiores aguentam bem mais dano, batem mais forte e dropam **`+1 Essência de Blob`** extra ao morrer.

**Observação:**


---

## Etapa 17 — Peças de Interação com Blocos no Mundo (Colocador, Quebrador, Regador, Martelo e Peneira)

### 17.1 Colocador e Quebrador de Blocos
- **Colocador de Blocos** (`1 distribuidor + 2 tábuas + 2 ferros`): equipe nos braços de um golem terrestre, marque um **baú de coleta** com blocos (ex.: Pedregulho) e uma **Área** vazia:
  - Confira o modelo 3D das pinças no golem, os blocos sendo posicionados nos espaços vazios e o golem devolvendo a sobra ao baú quando a área enche!
- **Quebrador de Blocos** (`1 picareta de ferro + 1 pá de ferro + 2 ferros + 1 pistão`): equipe nos braços, marque uma **Área** e um **baú de entrega**:
  - Coloque blocos (ex.: Pedra ou Pedregulho) dentro da área e veja o golem quebrar e entregar os drops no baú — sem nunca quebrar o chão sob seus pés nem estruturas/baús!
  - Teste configurar um **Filtro** no ponto de entrega para o Quebrador quebrar apenas o tipo de bloco escolhido.

**Observação:**

### 17.2 Regador de Golem (Farinha de Osso e Suco 3×3)
- **Regador de Golem** (`3 cobres + 1 balde + 1 farinha de osso`): equipe nos braços de um golem e marque a **Área** sobre uma plantação de trigo ou mudas.
- Teste nos 3 modos de suprimento:
  - Sem ponto de coleta: aplica estímulo leve de água com partículas de gotas (`SPLASH`);
  - Com **Farinha de Osso** no ponto de coleta: busca e aplica crescimento garantido com partículas verdes;
  - Com **Balde de Suco** no baú (ou tanque/Bomba de Suco) no ponto de coleta: consome `50 mB` por uso e acelera uma **área 3×3 inteira** de uma só vez!

**Observação:**

### 17.3 Martelo e Peneira de Golem (Linha de Processamento no Mundo)
- **Martelo de Golem** (`3 pedregulhos + 2 ferros + 2 gravetos`): equipe nos braços e marque a **Área** sobre blocos de Pedra / Pedregulho / Netherrack:
  - Veja ele triturar no lugar: `Pedra → Pedregulho → Cascalho → Areia → Argila` (e `Netherrack → Areia das Almas`).
  - Teste colocar `Areia` no **Filtro do ponto de entrega** (Batuta modo Filtro): o Martelo deve triturar até virar `Areia` e **parar ali** sem virar Argila!
- **Peneira de Golem** (`4 tábuas + 3 fios + 2 gravetos`): equipe nos braços, marque a **Área** sobre Cascalho / Areia / Terra / Areia das Almas e um **baú de entrega**:
  - Veja ele peneirar os blocos e entregar minérios/recursos sorteados (Sílex, Pepitas de Ferro/Ouro, Cobre Bruto, Redstone, Lápis, Quartzo, Glowstone, Diamante/Esmeralda raros) no baú!
- Dica divertida: combine **Colocador + Martelo + Peneira** na mesma área para criar uma fábrica de minérios totalmente no mundo, e confira as 4 novas fichas no **JEI**!

**Observação:**


---

## Etapa 18 — Pecuária Automatizada (Tesoura, Balde de Madeira, Cesto de Ração e Cutelo)

### 18.1 Tesoura de Golem e Balde de Madeira
- **Tesoura de Golem** (`2 tesouras + 2 ferros + 1 couro`): equipe nos braços, marque a **Área** sobre um cercado de ovelhas coloridas e um **baú de entrega**:
  - Confira o modelo 3D, o som de tosquia e a lã da cor certa chegando automaticamente no baú!
- **Balde de Madeira** (`4 tábuas + 1 balde + 2 gravetos`): equipe nos braços, marque um **baú de coleta** com Baldes vazios, a **Área** sobre vacas (ou água) e um **baú de entrega**:
  - Confira o golem pegando baldes vazios, ordenhando as vacas (com cooldown de 30 s por vaca) e entregando **Baldes de Leite** no baú de destino (ou **Baldes d'Água** se não houver vacas e houver fonte de água na área).

**Observação:**

### 18.2 Cesto de Ração (Reprodução com Teto)
- **Cesto de Ração** (`4 trigos + 3 tábuas + 2 gravetos`): equipe nos braços, marque um **baú de coleta** com comida (ex.: Trigo para vacas/ovelhas, Cenoura para porcos, Sementes para galinhas) e a **Área** do curral:
  - Veja o golem alimentar os animais adultos com partículas de coração e parar sozinho quando a espécie atingir o **teto de 12 animais** (dica: configure **`Manter X`** no Filtro do ponto para mudar o teto, ex.: `Manter 6`!).

**Observação:**

### 18.3 Cutelo de Golem (Abate Controlado com Cérebro Simples)
- **Cutelo de Golem** (`3 ferros + 1 redstone + 1 graveto`):
  - Teste primeiro com **Chapéu de Palha (Nível 0)**: o golem **não** deve abater ninguém (exige Cérebro Simples!).
  - Equipe um **Cérebro Simples** na cabeça, marque a **Área** do curral e um **baú de entrega** (dê etiqueta de nome a 1 ou 2 vacas!):
  - Confira que o Cutelo abate **apenas adultos excedentes** acima do mínimo de matrizes (padrão **4 adultos**, ajustável via **`Manter X`** no filtro de entrega), **nunca** fere filhotes nem animais nomeados, e recolhe a carne/couro direto para o baú! Confira também as 2 novas fichas de Pecuária no **JEI**.

**Observação:**


---

## Etapa 19 — Farm de Borboletas (Habitat + Craftings no JEI) e Interface de Entrega

### 19.1 Farm de Borboletas (`Bloco de Açúcar`, `Cata-Insetos` e 4 Borboletas)
- Receitas no **JEI**:
  - **Bloco de Açúcar** (`9 açúcares`, reversível);
  - **Cata-Insetos** (`3 fios + 3 gravetos`).
- Coloque **1 Bloco de Açúcar** num terreno plano cercado por pelo menos **4 flores** (teste trocar as cores!):
  - Flores amarelas (Dente-de-Leão / Girassol / Tulipa Laranja) → **Borboleta Dourada**;
  - Flores azuis/roxas (Orquídea Azul / Flor de Milho / Allium / Lilás) → **Borboleta Celeste**;
  - Flores vermelhas/rosas (Papoula / Roseira / Tulipa Vermelha / Peônia) → **Borboleta Rubi**;
  - Outras flores (Lírio-do-Vale, Margarida, etc.) → **Borboleta Esmeralda**.
- Equipe o **Cata-Insetos** num golem, marque a **Área** sobre o Bloco de Açúcar + um **baú de entrega**:
  - Veja o golem passear e dar pulinhos no jardim enquanto solta partículas coloridas de borboleta (zero entidades!) e deposita borboletas no baú!
  - Teste quebrar as flores (ou colocar um 2º Bloco de Açúcar na mesma chunk): o golem deve **parar e esperar** até o habitat voltar a ficar válido.
  - Confira no **JEI** os **7 novos craftings com Borboletas**: Pó de Pedra Luminosa, Balde de Suco, Lápis-Lazúli, Redstone, Pó de Blaze, Farinha de Osso e Esmeralda!

**Observação:**

### 19.2 Interface de Entrega (Ponto Remoto da Rede de Lã)
- Receita no **JEI**: **Interface de Entrega** (`4 tábuas + 2 lãs + 3 Conectores`).
- Coloque a **Interface de Entrega** a até **32 blocos** de uma **Interface de Armazenamento** (com Conectores e Golems de Lã ativos):
  - Confira o topo ficando **azul** (`Ligada à rede` no canto superior direito da tela).
- Teste os dois sentidos:
  - **Entrada:** coloque itens na linha de Entrada (ou mande um golem terrestre entregar nela pela Batuta!) e veja os **Golems de Lã** voando até ela para guardar tudo nas Prateleiras/Baús da rede;
  - **Pedidos Contínuos:** clique nos **6 slots dourados** do topo com itens que existem no seu armazenamento e ajuste o botão **`Manter: 16 / 32 / 64`** → veja os **Golems de Lã** trazendo automaticamente os itens para a Saída (de onde você ou golems terrestres podem retirar!).
- Confira também as 2 novas fichas (**Farm de Borboletas** e **Interface de Entrega**) na aba Processos do **JEI**.

**Observação:**


---

## Etapa 20 — Animações Customizadas com GeckoLib (Fornão e Manivela)

### 20.1 Fornão Animado (`great_furnace` — parte parada + parte GeckoLib)
- Monte o **Fornão (`3×3×3`)** em qualquer direção (Norte, Sul, Leste ou Oeste) e observe:
  - No instante em que monta, a **portinha metálica** e a **aba da chaminé** fazem a animação rápida **`form`**.
  - Parado (`idle`), a portinha fica fechada e sem chamas.
  - Coloque um golem operador (com Luvas de Forno), combustível e itens para fundir (`working`): a portinha abre suavemente, as **chamas pulsam** na boca do forno e a **aba da chaminé** balança com o calor!
  - Cada vez que um item termina de assar (`done`), a aba da chaminé e a portinha dão um pulo rápido de "baforada"!
- Afaste-se mais de **48 blocos** e confira que a parte parada do Fornão continua visível enquanto a animação pausa longe para economizar FPS.

**Observação:**

### 20.2 Manivela Animada (`crank_upgrade` — blocos normais + peça giratória GeckoLib)
- Monte a **Manivela (`2×2×2`)** encostada no **Porto de Upgrade** do Fornão (ou de outra estação):
  - Confira o conjunto da **roda/alavanca** surgindo no topo da Manivela com a animação **`form`**.
  - Parada (`idle`), a roda fica imóvel.
  - Coloque um golem terrestre operando a Manivela (`working`): veja a **roda com alavanca girar continuamente** enquanto acelera a máquina em `+50%`!
- **Para editar no Blockbench:** abra os arquivos `src/main/resources/assets/golemmancy/geo/block/great_furnace.geo.json` (ou `crank_upgrade.geo.json`) junto com seus `.animation.json` e `.png` para testar customizações ao vivo com **`F3 + T`**.

**Observação:**

### 20.3 Correção de Textos no JEI (todas as 6 abas)
- Abra o **JEI** e navegue pelas 6 abas do Golemmancy (**Energia, Conserto e Buffs**, **Despertar Golems**, **Estruturas Multibloco**, **Montadora de Golems**, **Mesa Avançada (Líquido e RF)** e **Mineradoras**):
  - Confira que **nenhum texto vaza para fora da caixa** nem sobrepõe outro texto (linhas longas agora quebram automaticamente dentro do painel mais alto e largo `176 px`).
  - Se alguma linha ainda precisar ser encurtada com `…` (ex.: título longo), passe o mouse sobre ela e confira que aparece um **tooltip com o texto completo**.

**Observação:**


---

## Etapa 21 — Peças Utilitárias de Braço e Corações Avançados (7 peças)

### 21.1 Pá de Golem, Balde de Ferro (Lava) e Vara de Pesca
- **Pá de Golem** (`2 Pás de Ferro + 1 Lingote de Ferro`): equipe nos braços, marque uma **Área** sobre blocos de Argila, Areia, Terra ou Cascalho e um **baú de entrega**:
  - Confira o golem escavando os blocos (sem cavar o bloco sob os próprios pés!) e entregando **Bolas de Argila / Areia / Terra** no baú. Teste colocar `Bola de Argila` no filtro de entrega para escavar só a argila!
- **Balde de Ferro de Golem** (`4 Lingotes de Ferro + 1 Balde`): equipe num golem (ex.: **Golem de Pedra**, imune a lava!), marque um **baú de coleta** com Baldes vazios, uma **Área** sobre fontes de **Lava** e um **baú de entrega**:
  - Confira o golem coletando a Lava e entregando **Baldes de Lava** no baú (também coleta Água e ordenha vacas se não houver Lava).
- **Vara de Pesca de Golem** (`2 Varas de Pesca + 2 Fios + 1 Tábua`): equipe nos braços, marque uma **Área** na beira de um lago/poça de água e um **baú de entrega**:
  - Veja o golem ir até a beira da água, fazer respingos e pescar Bacalhau, Salmão, Baiacu, Tinta e tesouros (Concha de Náutilo, Sela, Etiqueta) entregando no baú!

**Observação:**

### 21.2 Corações Avançados (Tanque Interno, Eficiência, Bateria Avançada e Motor a Combustão)
- **Tanque Interno** (`4 Cobres + 4 Vidros + 1 Balde`): equipe no coração de um golem com **Regador** nos braços (ou com **Tanque de Líquido**):
  - Confira a capacidade de fluido subindo `+4.000 mB` (até `12.000 mB` no Golem de Cobre!) e o **Regador** gastando só **25 mB de Suco** por regada `3×3` (2× mais econômico!).
- **Núcleo de Eficiência** (`4 Redstones + 2 Ouros + 2 Cobres + 1 Caixa de Engrenagens`): equipe no coração de um golem operador (ex.: Argila no Fornão):
  - Confira o gasto de corda cair **−40%** e a velocidade da estação subir **+20%**.
- **Bateria Avançada** (receita na **Mesa Avançada** — confira no **JEI**): `1 Bateria de Cobre + 2 Lingotes Eletrificados + 2 Blocos de Redstone + 1.000 mB Suco + 8.000 RF`:
  - Equipe num golem comum (`+18.000` de corda máxima!) ou num **Golem de Lã** (`28.000 RF` por viagem!).
- **Motor a Combustão** (`4 Ferros + 2 Cobres + 1 Fornalha + 1 Pistão + 1 Caixa de Engrenagens`): equipe no coração de um golem:
  - Confira o golem ficar **+15% mais rápido**; clique direito nele segurando **Carvão** (ou deixe Carvão na carga quando a corda baixar de 50%) e veja ele queimar o combustível soltando fumaça/chama para recarregar a própria corda!
- Confira todas as 7 receitas e as 2 novas fichas explicativas no **JEI**.

**Observação:**


---

## Etapa 22 — Cadeira de Controle, Pontos de Caminho (Waypoints) e Filtros Avançados

### 22.1 Cadeira de Controle (`control_chair`)
- Receita no **JEI**: `2 Redstones + 1 Olho de Ender + 4 Lingotes de Ferro + 1 Lã + 1 Lingote de Ouro`.
- Coloque a **Cadeira de Controle** no chão e confira o modelo 3D (encosto, assento azul, braços dourados e antena vermelha).
- Selecione qualquer golem com a **Batuta (modo Rota)** e clique direito na Cadeira → **`<golem> vinculado à Cadeira de Controle!`**.
- Clique direito com a mão vazia na Cadeira (até 64 blocos do golem) para abrir o painel tático:
  - Confira as barras de **Vida** e **Corda %**, distância (`Online (Xm)`), carga e dano;
  - Teste mover o golem usando **`W/A/S/D`**, **setas** ou os **botões direcionais**;
  - Teste **`Atacar [Espaço]`** perto de um Blob ou da **Golem Mãe** (com arma equipada!);
  - Teste **`Interagir [F]`** perto de uma **alavanca, botão ou porta** para ver o golem acionar o mecanismo remotamente;
  - Teste **`Vir até aqui`** e **`■` (Parar)**.

**Observação:**

### 22.2 Pontos de Caminho (Batuta modo `Caminho`)
- Troque a Batuta para o modo **`Caminho`** (`Shift + rodinha do mouse`) com um golem de transporte selecionado:
  - Clique em 2 ou 3 blocos no chão entre o baú de coleta e o baú de entrega → confira as caixinhas **ciano** ligadas por linhas desenhando a trilha;
  - Veja o golem seguir os pontos em ordem na ida e na ordem inversa na volta!
  - Teste clicar de novo num ponto para removê-lo, ou **`Shift + clique`** para limpar todos; teste também **Copiar/Colar** (modo Copiar ou Cartão) preservando os pontos de caminho.

**Observação:**

### 22.3 Filtros Avançados (Encantamento, Durabilidade, Nome e Tag)
- Abra o filtro de um ponto (Batuta modo **Filtro**) num golem com **Chapéu de Palha**: confira que os 4 novos botões (`Enc`, `Dur`, `Nome`, `Tag`) ficam travados com tooltip explicando que exigem Cérebro Simples+.
- Equipe um **Cérebro Simples** ou **Avançado** e abra novamente o filtro:
  - **`Tag`:** coloque `Tábua de Carvalho` no filtro, ligue `✓Tag` e confira que o golem passa a aceitar **qualquer tábua** (Pinheiro, Bétula, Selva...);
  - **`Nome`:** coloque um item renomeado na bigorna e ligue `✓Nome` → só passa item com o mesmo nome;
  - **`Enc` / `Dur`:** teste separar ferramentas encantadas ou danificadas das novas!
- Confira a nova ficha **Cadeira de Controle, Caminho e Filtros** na aba Processos do **JEI**.

**Observação:**


---

## Etapa 23 — Programação Avançada (Armário de Peças, Modo Simples e Modo Runas)

### 23.1 Armário de Peças e Tela de Programação (`Prog` / Batuta modo `Programa`)
- Equipe um **Cérebro Avançado** num golem compatível (Madeira, Argila, Cobre, Pedra ou Ferro) — teste também abrir com Chapéu de Palha / Cérebro Simples para confirmar que o botão **`Prog`** fica travado avisando que exige Cérebro Avançado.
- Coloque um baú perto com 2 peças de braço dentro (ex.: **Machado de Golem** + **Plantador**, ou **Pá de Golem** + **Espada de Golem**).
- Selecione o golem com a Batuta, troque para o modo **`Programa`** (`Shift + rodinha`) e clique no baú → confira a mensagem **`Armário de Peças marcado`** e o contorno **magenta** no baú!
- Clique no golem com a Batuta no modo **`Programa`** (ou no botão **`Prog`** na tela de peças) para abrir a tela de Programação:
  - **Modo Simples:** monte a sequência clássica clicando em **`+ Passo`**:
    1. `Equipar Peça` → pegue a 1ª peça do inventário e clique no slot do passo;
    2. `Trabalhar Área` → `10s`;
    3. `Guardar Peça`;
    4. `Equipar Peça` → 2ª peça;
    5. `Trabalhar Área` → `10s`.
  - Clique em **`Pausado`** para mudar para **`Ativo ✓`** e observe o golem ir ao Armário, trocar a própria ferramenta, trabalhar na área, devolver a ferramenta no Armário e pegar a segunda ferramenta!

**Observação:**

### 23.2 Modo Runas (Condição → Ação) e Copiar/Colar
- Na tela de Programação, clique no botão **`Simples`** para alternar para **`Runas`**:
  - Confira as runas conectadas por setas (`Condição → Ação`): teste montar por exemplo **`Se Dia` → `Equipar Plantador`**, **`Se Dia` → `Trabalhar Área`**, **`Se Noite` → `Equipar Espada`**, **`Se Noite` → `Trabalhar Área`** (ou `Coleta c/ Item` / `Corda <40%` / `Armário c/ Peça`)!
- Teste **Copiar/Colar** (Batuta modo `Copiar` ou Cartão de Configuração) do golem programado para outro golem com Cérebro Avançado (copia o programa inteiro) e para um Golem de Palha (pula o programa com aviso).
- Confira a nova ficha **Programação Avançada** na aba Processos do **JEI**.

**Observação:**


---

## Etapa 24 — Colocador Avançado, Divisão por Porcentagem e Golem Mãe Animada (GeckoLib)

### 24.1 Colocador Avançado de Blocos (`advanced_block_placer`)
- Receita no **JEI**: `1 Colocador de Blocos + 2 Redstones + 1 Lingote de Ouro + 1 Observador + 2 Lingotes de Ferro`.
- **Modo Posições Escolhidas (com Pontos de Caminho):**
  - Equipe o **Colocador Avançado** num golem, marque um **baú de coleta** (com 2 tipos de bloco, ex.: Pedregulho e Tijolos) e uma **Área**;
  - Com a Batuta no modo **`Caminho`**, marque 2 ou 3 posições específicas (caixas ciano) onde deseja colocar blocos;
  - *(Opcional)* No modo **`Filtro`** no baú de coleta, coloque o **1º bloco** no slot 1 (ex.: Pedregulho) e o **2º bloco** no slot 2 (ex.: Tijolos) → veja o golem colocar exatamente o bloco 1 no 1º ponto e o bloco 2 no 2º ponto!
- **Modo Floresta Organizada (sem Pontos de Caminho):**
  - Limpe os pontos de caminho (`Shift + clique` no modo Caminho), coloque **Mudas** no baú de coleta e marque uma **Área** sobre grama/terra → veja o golem plantar as mudas automaticamente em **grade espaçada 3×3**!

**Observação:**

### 24.2 Divisão por Porcentagem (`Dist: Porcentagem`)
- Num golem de transporte com **Cérebro Simples ou Avançado**, marque **1 baú de coleta** (com itens, ex.: 1 pack de tábuas) e **2 ou 3 baús de entrega** (dica: coloque o filtro de coleta em **`Por viagem`** ou use itens em lotes pequenos para enxergar melhor a proporção!).
- Abra a tela de peças do golem (`Shift + clique` com mão vazia):
  - Clique no botão **`Dist:`** até aparecer **`Dist: Porcentagem (50/50)`**;
  - Faça **`Shift + clique`** no mesmo botão **`Dist:`** para alternar entre os perfis **`50/50`**, **`70/30`**, **`80/20`**, **`60/25/15`** e **`50/30/20`** (passe o mouse por cima para ver a dica no tooltip!);
  - Observe o golem entregando na proporção escolhida (ex.: em **`80/20`**, cerca de 4 entregas vão para o 1º baú a cada 1 entrega para o 2º baú);
  - Teste **Copiar/Colar** (Batuta modo Copiar ou Cartão) e confira que tanto o modo `Porcentagem` quanto o perfil escolhido são preservados.
- Confira também a nova ficha **Colocador Avançado e Divisão %** na aba Processos do **JEI**.

**Observação:**

### 24.3 Golem Mãe Animada com GeckoLib (`mother_golem`)
- Invoque a **Golem Mãe** (pelo **Montador da Golem Mãe** ou pelo comando `/summon golemmancy:mother_golem`) perto de golems lutadores:
  - Parada (`idle`): confira o novo modelo completo articulado (tronco metálico, **núcleo magenta pulsante girando no peito**, cabeça com coroa dourada, ombreiras e braços pesados) respirando suavemente;
  - Andando (`walk`): confira o passo pesado com balanço de braços e pernas;
  - Em combate: confira as animações de **golpe direto (`attack`)**, **onda de choque batendo os dois braços no chão (`slam`)** e **braços erguidos invocando Blobs na Fase 2 (`summon`)**!
- **Para editar no Blockbench:** os arquivos estão em `assets/golemmancy/geo/entity/mother_golem.geo.json`, `animations/entity/mother_golem.animation.json` e `textures/entity/mother_golem.png` (recarregáveis ao vivo com `F3 + T`).

**Observação:**


---

## Etapa 25 — Reforma Visual (Leva 1: 70 Sprites Pixel-Art + 10 Estruturas Modeladas e Animadas + Oclusão)

### 25.1 Sprites Pixel-Art 32×32 dos 70 Itens (Inventário, Mão e JEI)
- Abra a **aba criativa do Golemmancy** e o **JEI** e confira os **70 novos sprites pixel-art** (ferramentas, Batuta, Livro de Golemancia, Cérebros, Núcleos, 4 Borboletas, todas as peças de braço/perna/coração, armas, ferramentas de pecuária e os 7 Golems Montados):
  - Confira nitidez, contraste e ausência de bordas/artefatos indesejados;
  - Segure ferramentas/armas na mão (ex.: Batuta, Chave Inglesa, Lança-Chamas, Machado, Espada, Varinha de Recolher) e confira a pose em 1ª e 3ª pessoa (`handheld`).

**Observação:**

### 25.2 10 Novas Estruturas com Modelo Montado + Animações (Rodas, Pistões, Engrenagens e Líquidos)
- Monte e coloque para trabalhar (`LIT=true`) cada uma das **10 novas estruturas** (testando girar para diferentes direções e conferindo que todos os Portos de Golem/Rotação/Upgrade continuam acessíveis!):
  - **Gerador de Energia (`power_generator`):** grande **roda de madeira/latão** girando + **engrenagem traseira** girando;
  - **Carregador 1 vaga (`charging_station`):** **engrenagem central** girando na plataforma + **2 bobinas/pistões** de cobre subindo/descendo alternadamente;
  - **Bomba de Suco (`juice_pump`), Bomba de Água (`water_pump`) e Bomba de Lava (`lava_pump`):** **pistão/êmbolo** bombeando + **coluna de líquido** (Suco verde-dourado, Água azul ou Lava laranja) **subindo e descendo** dentro do visor + **engrenagem frontal** girando;
  - **Suqueira (`juicer`):** **prensa superior** esmagando + **nível de Suco** subindo e descendo na cuba + **engrenagem no topo**;
  - **Decantador (`decanter`):** **agitador/hélice** girando dentro da cuba + **líquido alquímico** oscilando + **engrenagem na cúpula**;
  - **Montadora de Golems (`golem_assembler`):** **2 braços/pistões articulados** descendo alternadamente sobre o pedestal + **núcleo** girando/pulsando + **engrenagem superior**;
  - **Mineradora Inicial (`basic_miner`):** **broca giratória** descendo e subindo + **engrenagem do guincho** girando;
  - **Processador de Madeira (`wood_processor`):** **lâmina de serra circular** girando rápido + **engrenagem frontal**.

**Observação:**

### 25.3 Otimização de Desempenho (Oclusão e Culling)
- Coloque várias estruturas animadas trabalhando numa sala fechada e afaste-se para trás de uma parede (> 10 blocos) ou olhe para o lado oposto:
  - Confira no **`F3`** que o FPS permanece alto e estável (sem pop-in quando você se aproxima < 10 blocos ou entra na sala!).

**Observação:**


---

## Etapa 26 — UI Steampunk por Código, JEI Separado por Estação, Livro Corrigido e Programação Expandida

### 26.1 Abas Separadas no JEI (17 abas dedicadas por bloco/estação)
- Aperte **`U`** ou **`R`** no JEI sobre diferentes máquinas e ferramentas (**Suqueira**, **Decantador**, **Eletrificador**, **Processador de Madeira**, **Farm Aquática**, **Mobtrap**, **Cultivador de Cérebros**, **Portal Dimensional**, **Martelo**, **Tesoura**, **Gerador**, **Cadeira de Controle**):
  - Confira que cada estação/grupo agora abre na **própria aba do JEI** (com ícone e receitas individuais separadas, em vez de uma única aba genérica para o mod todo) e com cabeçalho/slots em estilo Steampunk!

**Observação:**

### 26.2 Livro de Golemancia (Sem Ofuscamento + 12 Tutoriais Didáticos)
- Clique direito no **Livro de Golemancia**:
  - Confira que o livro inteiro (pergaminho, índice lateral, texto, ícones e nós de pesquisa) está **100% nítido e sem ofuscamento/blur por cima**;
  - Confira o destaque claro da aba ativa (**Guia do Mod** vs **Pesquisa**), os novos capítulos **`Programação Avançada`** e **`Upgrades e Mundo`**, os subtítulos em negrito com sublinhado, a barra de rolagem visual e os botões **`◀ Ant.`** / **`Próx. ▶`**!

**Observação:**

### 26.3 Tema Steampunk 100% por Código em Todas as Telas
- Abra várias telas do mod (**Peças do Golem**, **Filtro**, **Cadeira de Controle**, **Fornão**, **Mesa Avançada**, **Montadora**, **Gerador**, **Mineradora**, **Interface de Armazenamento**, **Suqueira**, **Decantador**, **Eletrificador**):
  - Confira o visual Steampunk unificado desenhado por código (chapa escura quente, moldura dupla de cobre/latão com rebites, botões chanfrados com brilho dourado no hover, slots metálicos/dourados e textos claros com ótimo contraste);
  - Na tela de **Peças do Golem**, clique no botão de **Distribuição (`▾`)** e confira o novo **menu suspenso (select)** listando todos os modos e perfis de porcentagem (`50/50`, `70/30`, `80/20`, `60/25/15`, `50/30/20`) diretamente!

**Observação:**

### 26.4 Programação Avançada (Selects Reais + 16 Ações + 16 Condições Lógicas)
- Abra a tela de **Programação Avançada** de um golem com **Cérebro Avançado** (botão **`Prog`** ou Batuta modo **`Programa`**):
  - Confira o resumo no topo (`Col:X · Ent:Y · Cam:Z` + status do Armário de Peças) e os **menus suspensos (`▾`)** em Condição, Ação e Parâmetro (Duração / Ponto `#1..#8` / Modo de Distribuição) com **hover dourado**, rolagem e **tooltip explicando cada opção**;
  - Teste até **12 passos** e novas ações/condições no **Modo Runas**:
    - **`Acionar Ponto #`** com uma alavanca ou porta marcada num Waypoint (Batuta modo `Caminho`) → veja o golem ir até o ponto e puxar a alavanca sozinho;
    - **`Redstone Ponto #`** → faça o golem executar uma ação apenas quando uma alavanca/sinal de redstone estiver ligado naquele Waypoint;
    - **`Modo Distribuição`**, **`Seguir Caminho`**, **`Ir à Coleta #`**, **`Ir à Entrega #`**, **`Ir Recarregar`**, **`Patrulhar/Combate`**, **`Inimigos Perto`**, **`Se Chovendo`**, **`Vida < 50%`**, **`Com Carga` / `Carga Vazia`**.

**Observação:**


---

## Etapa 27 — Polimento de Telas, Dropdowns em Todas as Máquinas, Sprites 16×16, Animação Única por Estrutura e Novos Modelos de Golems

### 27.1 Tela de Programação (Botão `◀ Voltar` + Mais Espaço)
- Abra um golem com **Cérebro Avançado** → clique em **`Prog`** para entrar na tela de Programação:
  - Confira o novo botão **`◀ Voltar`** no canto superior esquerdo — ao clicar, ele deve retornar diretamente para a tela de **Peças do Golem** sem precisar fechar e reabrir!
  - Confira que a tela está mais larga (`316 × 252`), com linhas mais folgadas e **nenhum texto sobrepondo botões, contadores ou slots**;
  - Teste abrir os menus suspensos (`▾`) de Condição, Ação e Parâmetro para confirmar que não ficam cortados nem tampando fora da tela.

**Observação:**

### 27.2 Menus Suspensos (Select) em Todas as Máquinas e Telas Mais Folgadas
- Abra as telas que antes tinham botões que trocavam opções "no escuro" e confira que **todas agora abrem uma lista completa (select)** onde você vê e clica direto na opção desejada:
  - **Processador de Madeira** (Tábuas, Gravetos, Descascado, Lajes);
  - **Mobtrap** (Overworld, Nether, End/Raro);
  - **Suqueira** e **Decantador** (todas as receitas com descrição);
  - **Cultivador de Cérebros** (Cérebro Simples / Cérebro Avançado);
  - **Portal Dimensional** (Blob Nível 1 / 2 / 3);
  - **Montadora de Golems** (lista de todas as receitas de golems e peças com seleção direta);
  - **Bancada de Pesquisa** (lista dos 24 projetos com ícones `✓ / • / ×` e ramo);
  - **Mesa Avançada** (menu de receitas especiais de Líquido/RF);
  - **Interface de Entrega** (seletor `Manter: 16 / 32 / 64`);
  - **Estoque de Energia (RF)** (modo `Entrada` / `Saída`);
  - **Transporte Distante** (modo `Envio` / `Recebimento`);
  - **Filtro de Ponto** (Permitir/Bloquear e Modo de Coleta/Entrega via select).
- Confira também nas demais telas (**Peças do Golem**, **Fornão**, **Gerador**, **Carregador**, **Mineradoras**, **Eletrificador**, **Farm Aquática**, **Bombas**, **Estoques**, **Upgrades**, **Conector**, **Montador da Golem Mãe**) se as margens aumentadas deixaram todos os textos encaixados sem vazar ou encostar nas bordas.

**Observação:**

### 27.3 Sprites Pixel-Art 16×16 Nítidos em Todos os 70 Itens
- Abra a **aba criativa do Golemmancy** e o **JEI** e passe o olho pelos **70 itens** (ferramentas, Batuta, Livro, peças de braço/perna/coração, borboletas e os **7 Golems Montados**):
  - Confira que agora **todos são pixel-art nítidos em 16×16** (estilo vanilla do Minecraft, sem borrão, sem bordas cortadas nem aspecto de imagem de alta resolução reduzida).

**Observação:**

### 27.4 Estruturas Simplificadas (Exatamente 1 Componente Animado por Estrutura)
- Monte e ligue (`LIT=true`) as estruturas animadas — especialmente o **Fornão** (`chamas` pulsando na boca), **Manivela** (`eixo_roda`), **Gerador** (`roda`), **Carregador** (`engrenagem`), **Bombas** (`liquido` subindo/descendo), **Suqueira** (`prensa`), **Decantador** (`agitador`), **Montadora** (`braco`), **Mineradora Inicial** (`broca`) e **Processador de Madeira** (`serra`):
  - Confira o visual mais limpo e coerente (1 única peça principal animada por estrutura) e o FPS ainda mais liso.

**Observação:**

### 27.5 Novos Modelos 3D dos 7 Golems com Texturas Próprias 16×16
- Coloque lado a lado os **7 golems** (**Palha**, **Madeira**, **Lã**, **Argila**, **Cobre**, **Pedra** e **Ferro**):
  - Confira que todos agora usam **texturas pixel-art próprias 16×16** (rostos expressivos, troncos detalhados com cintos/núcleos, botas/ombreiras e **chave de corda dourada nas costas**!), em vez de blocos genéricos do Minecraft;
  - Confira os detalhes únicos de cada material: **broto de folhas** no topo do Golem de Madeira, **cesto trançado + aro dourado** no balão do Golem de Lã, **antena de cobre** na cabeça do Golem de Cobre, **crista/visor** no Golem de Ferro e proporções distintas entre todos;
  - Equipe peças (Chapéu, Cérebro, Espada, Machado, Rodas, etc.) e confirme que elas continuam encaixando bem no novo corpo.

**Observação:**

---

## Reforma Visual — Piloto: Golem de Palha

Direção decidida em 26/12 (`PROJETO.md` §9.1): o corpo usa a textura do fardo de feno do Minecraft; rosto, remendo, chave de corda, peças e ícones são pixel art próprio; 1 pixel da textura = 1 pixel do modelo. Se o piloto for aprovado, os outros golems, peças, ícones, blocos e estruturas seguem o mesmo padrão em levas.

### P.1 Corpo do Golem de Palha
- Use o **chapéu de palha** em dois fardos de feno empilhados para nascer um golem de palha.
- Confira:
  - cabeça grande e tronco fino, de **fardo de feno** (as amarras vermelhas do fardo caem na cintura, nos punhos e nos tornozelos);
  - rosto só com **dois olhos simples** (sem boca);
  - **remendo vermelho** no peito, **franjas de palha** no lugar das mãos e **chave de corda dourada** nas costas;
  - todos os pixels do mesmo tamanho (antes a textura era esticada e os pixels variavam).
- Com um **pacote de texturas** que mude o fardo de feno, o corpo do golem deve mudar junto.

**Observação:**

### P.2 Chapéu, Cesto e Plantador no Golem
- Veja o **chapéu de palha** trançado com fita vermelha na cabeça.
- Encaixe o **Cesto** e depois o **Plantador** nos braços:
  - o cesto de vime fica entre as mãos, com os braços esticados;
  - o plantador são duas enxadinhas, uma em cada mão.
- Ande com o golem e confira o balanço das pernas e dos braços.

**Observação:**

### P.3 Ícones Novos
- Na aba criativa, compare estes 6 ícones redesenhados: **Chapéu de Palha**, **Cesto**, **Plantador**, **Batuta**, **Cérebro Simples** (pote com cérebro) e **Golem de Palha Montado**.
- Diga se o estilo serve de modelo para os outros 64 ícones.

**Observação:**

## Reforma Visual — Leva 2: os Outros 6 Golems

### L2.1 Visual Novo dos Golems
- Desperte (Coração de Despertar em 2 blocos empilhados) um golem de cada: **madeira**, **lã**, **argila** (terracota), **cobre**, **pedra** e **ferro**.
- Confira os detalhes de cada um (rosto só com dois olhos):
  - **madeira:** alta e fina, broto no topo, galhinho na cabeça e um nó no peito;
  - **argila:** robusta, friso entalhado na cintura;
  - **cobre:** pequeno, antena com bulbo, mostrador e rebites no peito, olhos ciano;
  - **pedra:** larga e baixa, punhos grandes, musgo nos ombros e na cabeça;
  - **ferro:** máquina a vapor atarracada, peito de caldeira com fogo na grade, duas chaminés nas costas, antebraços grossos, olhos ciano;
  - **lã:** balão com aro dourado e gôndola de vime pendurada por cordas.
- Todos têm a **chave de corda** dourada nas costas.
- Encaixe peças (cérebros, cesto, ferramentas) e veja se continuam no lugar certo.

**Observação:**

### L2.2 O Corpo Copia o Bloco de Origem
- Desperte golems de blocos diferentes e compare:
  - **madeira** de bétula, abeto, cerejeira, mangue e caule do Nether;
  - **lã** vermelha, azul e preta;
  - **terracota** de cores diferentes;
  - **pedra**, pedregulho, pedra lisa, tijolos de pedra e ardósia;
  - **cobre** e cobre lapidado.
- Salve, saia e volte ao mundo: cada golem deve manter o visual.
- Empacote um golem e solte de novo: o visual continua o mesmo.

**Observação:**

## Reforma Visual — Leva 3: Peças no Golem

### L3.1 Materiais Novos das Peças
- Encaixe várias peças em golems diferentes: os dois **cérebros**, peças de **coração** (placa de armadura, baterias, tanque interno, motor a combustão, escudo...), as três **pernas** (rodas, pistões, boias) e peças de **braço** (luvas, balde, regador, peneira, rede, tesoura...).
- Confira que nenhuma usa mais textura de bloco do Minecraft: todas usam os materiais próprios (metal, latão, cobre, madeira, couro, tecido, vidro, redstone, pedras preciosas), com pixels do mesmo tamanho.
- As formas são as mesmas de antes. Diga quais peças merecem uma forma nova.

**Observação:**

### L3.2 Ferramentas na Mão
- Encaixe a **espada**, a **lança**, as **picaretas**, a **besta**, o **lança-chamas**, a **chave inglesa**, a **pena e tinteiro** e o **tanque de líquido**.
- A ferramenta deve ficar **na mão esquerda** do golem e balançar junto no golpe. Antes ela flutuava na frente do golem.

**Observação:**

## Reforma Visual — Telas (Base Nova)

### T.1 Visual Novo das Telas
- Abra várias estruturas e telas do golem: Grande Fornalha, Espremedor, Montadora, Cadeira de Controle, telas do golem (peças e programa) e o Livro.
- Todas devem ter a chapa de ferro escuro com moldura de latão e rebites, a plaqueta de título com o status num selo à direita, e espaços e botões no mesmo estilo.
- A **Grande Fornalha** não usa mais o fundo cinza da fornalha comum: tem chama e seta de latão próprias.
- As dicas longas viraram um **botão (i)** de latão: passe o mouse para ler. Textos cortados com "…" mostram a frase inteira ao passar o mouse.
- As máquinas (Espremedor, Decantador, Processador de Madeira, Cultivador de Cérebros, Montadora) mostram o progresso com a **seta de latão**.
- Anote qualquer texto que ainda fique por cima de outra coisa.

**Observação:**

### T.2 JEI Limpo
- Abra no JEI as receitas do Espremedor, Decantador, Eletrificador, Processador de Madeira, Fazenda Aquática, Armadilha e Cultivador de Cérebros: cada receita mostra só **entradas → seta de latão → saídas**, com a máquina sobre a seta.
- Passe o mouse no **(i)** de cada receita para ler a explicação.
- Montadora, Mesa Avançada, Mineradoras e Despertar: mesma ideia, com o tempo ou a chance escritos debaixo da seta.
- As abas antigas só de texto (Combate e Chefes, Trabalho no Mundo, Rancho e Ferramentas, Energia e Melhorias, Logística e Controle) sumiram. O texto delas aparece na **informação do item**: veja as receitas de, por exemplo, Martelo de Golem, Cadeira de Controle ou Estação de Carga e procure a aba de informação.
- **Estruturas:** a estrutura aparece montada em 3D e gira sozinha. Arraste para girar; ▲▼ mostra uma camada de cada vez. Embaixo ficam os blocos com a quantidade; a peça do operador fica no espaço dourado.

**Observação:**

## Revisão de Mecânicas (correções)

### R.1 Cheio = parar e esperar nos trabalhos de bloco e de animais
- Golem de palha com **Quebrador de Blocos**, **Pá** ou **Peneira**, área marcada e ponto de entrega: deixe-o trabalhar até encher a carga.
- Nada deve cair no chão. Com a carga cheia, ele leva tudo ao baú e volta.
- Faça o mesmo com a **Tesoura** (ovelhas) e o **Cutelo** (animais em excesso).

**Observação:**

### R.2 Bambu, cana e cacto altos
- Deixe um bambu crescer bem alto (10 blocos ou mais) numa plantação de golem de palha com o **Plantador**.
- Ele corta de cima para baixo só o que cabe na carga (8), entrega e volta para o resto. A base fica. Nenhum bambu no chão.

**Observação:**

### R.3 Carga grande salva sem travar
- Golem de ferro com **3 Barris** no coração, carregando pedregulho de um baú com muita pedra para outro.
- No meio do caminho, salve e saia do mundo, e entre de novo. Embale o golem com a **Varinha de Recolher** e solte de novo.
- O mundo deve abrir normalmente e o golem continuar com a mesma carga. Na tela de peças, a carga aparece em pilhas de até 64.

**Observação:**

### R.4 Quebrador não quebra baús; Colocador não põe muda na pedra
- Marque uma área com um baú cheio dentro e dê ao golem o **Quebrador de Blocos**. Ele quebra o resto e deixa o baú de pé, com os itens.
- Dê ao **Colocador de Blocos** mudas num baú de coleta e marque uma área de pedra. Ele não coloca as mudas ali (antes elas ficavam soltas e quebravam).

**Observação:**

### R.5 Pesquisa de um mundo não passa para outro
- Num mundo com pesquisas concluídas (ex.: +2 de carga), saia e crie um **mundo novo**. Lá os golems não devem ter o bônus.
- Volte ao primeiro mundo: o bônus deve estar de volta.

**Observação:**


## Corda e Cultivador (31/12)

### C.1 Corda do gerador até o carregador
- Monte um Gerador com um golem de palha correndo, uma linha de Caixas de Engrenagens do Porto de Rotação dele até o Porto de Rotação de um Carregador **vazio**.
- Deixe um golem com pouca corda perto: ele vai ao carregador e enche só com a rotação do gerador.
- Teste também com o carregador longe (outra chunk), saindo e voltando ao mundo.

**Observação:**

### C.2 Cultivador de Cérebros com tanque próprio
- Sem Upgrade de Líquidos: clique no Cultivador com um Balde de Suco na mão; a tela mostra "Suco: 1000 / 8000 mB".
- Ponha um Balde de Suco no espaço do balde (embaixo à esquerda): vira suco e o balde vazio aparece ao lado.
- Um golem com Tanque de Líquido levando suco até o porto enche o tanque; um golem comum pode levar Baldes de Suco e retirar os baldes vazios.

**Observação:**

### C.3 Esquema dos upgrades
- Abra a tela de qualquer estrutura: à esquerda aparece uma aba com os upgrades que ela aceita. Passe o mouse em cada um para ver o que ele faz ali.
- No JEI, a página de cada estrutura mostra a linha "Upgrades:" com os mesmos ícones e dicas.
- Encoste um Upgrade de Energia (com RF) num Carregador: os golems recarregam mais rápido. A Manivela também acelera a recarga.
- Encoste um Upgrade de Energia na Montadora: monta 50% mais rápido gastando RF.

**Observação:**

### C.4 Aba Progresso do Livro
- Abra o Livro de Golemancia: há 3 abas (Guia, Progresso, Pesquisa).
- Num mundo novo, o primeiro objetivo ("Despertar um golem de palha") pisca em dourado. Desperte o golem: ele fica verde e aparece "Progresso: ..." no chat.
- Encaixe o Cesto e o Plantador, monte o Fornão: cada objetivo se marca e o próximo passa a piscar.
- Passe o mouse num objetivo trancado: a dica diz o que falta antes.

**Observação:**

## Pesquisa e progresso (31/12)

### P.4 Travas de pesquisa da era 4+
- Num mundo novo, tente montar um Espremedor ou despertar um golem de cobre: deve aparecer "Precisa da pesquisa: ...".
- No Livro, aba Progresso: os objetivos da era 4+ têm um cadeado e o rodapé diz o que pesquisar.
- No Livro, aba Pesquisa: passe o mouse num projeto e veja a linha "Libera: ...".
- No JEI, aba das estruturas: estruturas travadas mostram um cadeado ao lado do tamanho; o (i) diz a pesquisa.
- Faça a pesquisa (no criativo dá para clicar na Bancada) e monte de novo.

**Observação:**

### P.6 Suco em mB na Bancada
- Escolha o projeto **Alquimia Suco** na Bancada: aparece a barra "Suco: 1000 mB" ao lado das amostras.
- Clique na Bancada com um Balde de Suco: o suco entra e o balde volta vazio.
- Com um golem de cobre com Tanque de Líquido, faça uma rota de uma Bomba de Suco até a Bancada.

**Observação:**

### P.7 Pesquisas que liberam receitas
- No Livro, aba Pesquisa: agora há 6 colunas; os projetos novos têm um cantinho dourado e a dica diz "Libera: ...".
- Na Mesa Avançada, escolha "2 Cestos" sem a pesquisa **Celeiro**: a tela diz "Precisa de pesquisa". No JEI aparece um cadeado.
- Faça o Celeiro e veja a Mesa produzir.

**Observação:**

### P.5 Aviso de objetivo na tela
- Desperte um golem de palha num mundo novo: aparece um aviso no canto da tela com "Feito: ..." e o próximo passo.
- Ao sair e voltar ao mundo, os objetivos antigos não devem avisar de novo.

**Observação:**

## Interface de desenvolvedor (31/12)

### DEV.1 Tela de valores
- Com cheats ligados, digite `/golemmancy dev`.
- Veja se nenhum texto passa do seu espaço (nomes, campos, padrões, botões). Passe o mouse num nome: aparece a explicação e os limites.
- Na aba do golem de palha, mude a **Carga** para 2 e clique em **Salvar**. Um golem de palha deve passar a levar só 2 itens.
- Clique em **Padrão da aba** e **Salvar**: volta ao normal.
- Sem cheats, o comando não deve existir.

**Observação:**

### DEV.2 Editor de receitas
- Na tela de valores, clique em **Receitas** (no alto, à direita).
- Passe pelas abas Bancada, Fornalha, Mesa Avançada, Montadora e Mineradoras e use a busca. Cada receita deve aparecer como no JEI.
- **Alterar:** abra a receita do Cesto, gire a roda do mouse no resultado até 2 e clique em **Salvar**. Numa mesa de trabalho, o Cesto deve sair 2 de uma vez. Depois clique em **Restaurar**.
- **Desativar:** desative uma receita e confira que a mesa de trabalho não a faz mais. **Restaurar** traz de volta.
- **Nova:** clique em **+ Nova receita**, dê um nome, clique num espaço e num item à direita (Shift + clique usa a etiqueta), marque o espaço dourado, escolha o resultado e salve.
- Na Mesa Avançada, clique no balde para trocar o líquido e no botão de pesquisa para escolher qual pesquisa a receita exige.
- Se o JEI não mostrar a mudança na hora, saia e volte ao mundo.

**Observação:**

### DEV.4 Progressão em dados (nada deve ter mudado)
- Abra o Livro: as abas Pesquisa (6 ramos, 36 projetos) e Progresso (7 eras) devem estar iguais a antes.
- Desperte golens de palha (chapéu no feno) e de madeira, lã, cobre, pedra e ferro (Coração de Despertar): tudo igual a antes.
- Passe o mouse nas peças: os números (carga do Cesto, nível dos cérebros, armadura, corda) devem ser os mesmos.
- Num mundo com cheats, mude um número em `config/golemmancy/datapack/data/golemmancy/data_maps/item/part_stats.json` (ex.: o Cesto com `"carry": 20`), use `/reload` e veja a dica do Cesto mudar.

**Observação:**

### R.8 Óleo de Semente (D93)
- Ponha 8 sementes e suco no Decantador (com Upgrade de Líquidos) e escolha a receita do Óleo de Semente.
- Coloque o Óleo de Semente numa fornalha, no Upgrade de Combustão ou na carga de um golem com Motor a Combustão: deve durar o dobro do carvão.

**Observação:**

### R.9 Inventário interno das peças (D99)
- Passe o mouse no Plantador, na Pá, na Peneira ou numa Picareta: deve mostrar "Inventário interno: +64 itens".
- Um golem com uma dessas peças deve trabalhar mais tempo antes de ir entregar.

**Observação:**

### R.10 Uma Golem Mãe por jogador (D91)
- Acorde uma Golem Mãe e, com ela viva, tente acordar outra num segundo Montador: deve aparecer o aviso em vermelho.
- Depois de vencê-la, a segunda deve acordar normalmente.

**Observação:**

### R.11 Minigame do 1º projeto do ramo (D102, destrave)
- Na Bancada montada, ponha **Fundamentos da Colheita** na fila (clique no nó do grafo).
- O botão vira **Resolver**: clique e gire as peças até ligar a entrada à saída. O caminho ligado acende em ciano.
- Ligado o circuito, a pesquisa **não** fecha sozinha: o golem com Pena e Tinteiro do ramo anda a barra até o fim.

**Observação:**

### R.12 Animações do operador (D104)
- Ponha golems para operar o Fornão (mexer as mãos), a Suqueira (bater), uma Bomba (girar) e a Farm Aquática (pulinhos). Eles só se mexem enquanto a estrutura trabalha.

**Observação:**

### E.4 RF/FE de outros mods no Carregador (D112)
- Com um mod de energia (Mekanism, Thermal...) e a pesquisa **Automação Industrial**, ligue um cabo ao Porto de Rotação de um Carregador montado. Ele deve encher (20 RF = 1 de rotação). Sem a pesquisa, o cabo não liga.

**Observação:**

### DEV.5 Página Progressão do editor
- `/golemmancy dev` → **Progressão** (canto de cima).
- Aba **Números das peças**: escolha o Cesto, troque a Carga para 20, salve. A dica do Cesto deve mostrar +20. Depois **Restaurar**.
- Aba **Projetos de pesquisa**: escolha um projeto, mude o Tempo ou as Amostras, salve e veja no Livro e na Bancada.
- Crie um projeto com **+ Novo** (digite um nome antes) e veja se ele aparece no Livro.
- Aba **Multiplicadores dos golems**: ponha Estruturas = 2 no golem de palha e veja uma estrutura trabalhar mais rápido com ele.
- `/golemmancy dev wind 10` baixa a corda dos golems por perto (para testar os Carregadores).

**Observação:**

### DEV.3 Processos das estruturas no editor
- No editor de receitas, as 7 abas novas (só com ícone) são: Suqueira, Decantador, Eletrificador, Cultivador de Cérebros, Processador de Madeira, Farm Aquática e Armadilha. Passe o mouse para ver o nome.
- **Alterar:** no Eletrificador, abra "Diamante" e mude a energia para 100. Salve e eletrifique 4 carvões: deve gastar bem menos RF. Depois clique em **Restaurar**.
- **Nova:** na Suqueira, crie uma receita (ex.: 4 melancias → 1.000 mB de suco; clique no balde da saída para escolher o líquido). Abra a Suqueira: o processo novo aparece na lista.
- **Sorteio:** na Farm Aquática, aumente o peso do Coração do Mar e veja se ele sai mais vezes.
- **Telas e JEI:** as listas de processos da Suqueira, Decantador e Cultivador e as receitas no JEI agora vêm dos dados (o nome do processo é o produto).

**Observação:**

## Golems dentro das estruturas (31/12)

### D.1 Corredor dentro da roda do Gerador
- O Gerador agora tem um vão de 2 blocos no meio (tire a tábua do centro da camada de cima, se o seu é da forma antiga).
- Atribua um golem de palha como operador: ele vai até a frente, pula para dentro da roda e corre virado para você, com o tambor girando.
- Tire o operador (Batuta, modo Rota, clique direito no controlador): ele pula de volta para fora.

**Observação:**

### D.2 Golems recarregando dentro dos Carregadores
- Deixe um golem com pouca corda perto de um Carregador com rotação: ele pula para a pastilha de cobre lá dentro, recarrega e pula para fora.
- No Duplo e no Quádruplo, cada golem fica na sua vaga (lados do meio; quatro cantos).
- Confira também: salvar e sair com um golem lá dentro; ao voltar ele deve estar do lado de fora.

**Observação:**

### M.4 Portal e balão
- Portal Dimensional: o redemoinho roxo enche as duas aberturas inteiras e pulsa devagar.
- Transporte Distante: o balão ocupa os blocos de lã da forma (sem vão por baixo) e balança só um pouco.

**Observação:**

## Modelos montados — leva 3: estruturas grandes (31/12)

### M.3 As 10 estruturas maiores que 3×3×3
- Mineradora Média e Avançada (broca girando), Eletrificador (bobina e para-raios que brilham), Carregadores de 2 e 4 vagas (bobinas que brilham), Fazenda Aquática (água e bolhas), Portal Dimensional (redemoinho roxo nas duas molduras), Transporte Distante (balão que balança), Armadilha (prensa que desce) e Montadora da Golem Mãe (braço com coroa de ouro).
- A casca segue os blocos da forma: onde a forma é vazia (o meio da Armadilha, do Portal, da Fazenda), o modelo também é vazio.
- Confira de perto e de longe: são feitas de pedaços de 3 blocos e não podem ter emendas, buracos ou piscadas.

**Observação:**

## Modelos montados — leva 2 (31/12)

### M.2 Mesa Avançada, Cultivador, Estoques e Upgrade do Nether
- Monte a Mesa Avançada (a grade acende trabalhando), o Cultivador de Cérebros (o cérebro boia e pulsa), os 6 Estoques (barris com tampa que abre, tanque com nível, bateria com luz) e o Upgrade do Nether (fogo).
- Confira se algo pisca ou fica fora do lugar, e se os portos estão onde você clica.

**Observação:**

## Girar estruturas e ajustar peças (31/12)

### G.1 Girar a forma com a Batuta
- Coloque um controlador (ex.: Fornão) e clique nele com a Batuta antes de montar.
- A forma gira 90° a cada clique; o holograma e a mensagem ("frente para o leste") acompanham.
- Construa na posição nova e monte normalmente.

**Observação:**

### G.2 Peças ajustadas à mão
- Depois de ajustar as peças no Blockbench (ver `art/README.md`), confira no jogo se cada peça ficou onde você deixou, parada e andando.

**Observação:**

## Modelos montados das estruturas (31/12)

### M.1 Os 11 modelos novos
- Monte Fornão, Suqueira, Decantador, Montadora, Gerador, Carregador, Mineradora Inicial, Processador de Madeira e as 3 Bombas.
- Cada uma vira uma máquina só, sem engrenagens, com friso de latão e os portos à vista.
- Ligadas, mexem uma parte: fogo, prensa, gota, martelo, roda, brilho, broca, serrote e balancim.
- Confira se ainda aparecem manchas escuras ou texturas piscando umas sobre as outras.
- Os portos (golem, rotação e upgrade) agora fazem parte do desenho: o bloco do porto some ao montar, mas continua no mesmo lugar e aceita cliques e golems. Ao desmontar, ele volta a aparecer.

**Observação:**

## Reforma Visual — Blocos

### B.1 Blocos novos
- Coloque os controladores das estruturas (Fornão, Espremedor, Mineradoras, Carregadores, Estoques, Bombas...): cada um tem o material da estrutura e um símbolo na frente que diz o que ele faz.
- Os portos (golem, upgrade, rotação), os upgrades e a rede de lã (interfaces, conector) têm a caixa de ferro escuro com moldura de latão.
- Ligue o Fornão, a Montadora, a Mesa Avançada e um Carregador: a frente muda quando estão trabalhando.
- Anote os símbolos que não dizem o que a máquina faz.

**Observação:**

## Reforma Visual — Ícones dos Itens

### I.1 Ícones novos
- Abra a aba criativa do Golemmancy: os 70 ícones foram redesenhados no mesmo estilo (contorno na cor do material, luz de cima).
- Golems montados: só olhos, cantos arredondados; o de ferro é a caldeira com fogo na grade.
- Anote os ícones que ficaram difíceis de reconhecer no tamanho real do inventário.

**Observação:**

### R.6 Peça que o golem não sabe usar (D115)
- Tente pôr o **Machado** num golem de pedra, argila ou palha (clique com a peça na mão e pela tela de peças). Ela não deve encaixar, e aparece "... não sabe usar esta peça".
- Passe o mouse no Machado, nas **Mãos Hábeis** e na **Pena e Tinteiro**: a dica mostra "Só para: ...".
- No golem de **lã**, só o Cesto e a Pena e Tinteiro encaixam nos braços.
- Na tela de peças, segure a peça com o mouse sobre um encaixe: a dica vermelha diz que o golem não sabe usá-la.
- Golem que já tinha uma peça dessas encaixada (mundo antigo) fica com ela; dá para tirar normalmente.

**Observação:**

### R.7 Filtro de entrega nos trabalhos (D116)
- **Tesoura:** ovelhas de duas cores e filtro de entrega só com lã azul. Só a azul é tosquiada.
- **Peneira:** área com Cascalho e Areia, filtro só com Redstone. A Areia é peneirada (tudo o que sai vai para o baú); o Cascalho fica.
- **Vara de Pesca:** filtro só com Terra. O golem não pesca.
- **Cutelo:** vacas sobrando e filtro só com Pena. Nenhuma vaca é abatida. Com Couro no filtro, ele abate e leva couro **e** carne.

**Observação:**

## Engrenagens e Create (31/12)

### E.1 Caixa de Engrenagens girando
- Ligue um Gerador a um Carregador por uma linha de Caixas de Engrenagens e ponha um golem para correr.
- As engrenagens das janelas devem girar enquanto a rotação passa e parar uns 2,5 s depois que o Carregador enche ou o golem para.

**Observação:**

### E.2 Create → Carregador
- Encoste um eixo do Create (vindo de um motor ou roda d'água) no Porto de Rotação de um Carregador montado.
- O Carregador deve encher e recarregar golems. Com as óculos de engenheiro, o porto mostra a carga.

**Observação:**

### E.3 Gerador → Create
- Encoste um eixo do Create no Porto de Rotação do Gerador e ponha um golem para correr.
- O eixo deve girar (32 RPM) e mover máquinas do Create. Quando o golem para, o eixo para.

**Observação:**

## Bancada de Pesquisa nova (31/12)

### PQ.1 Estrutura 2×1 com livro animado
- Coloque a Bancada e uma **Estante de livros** ao lado (o holograma mostra onde). Use a Batuta para girar a forma antes de montar.
- Clique na Bancada para montar: deve virar uma mesa com estante, tinteiro e livro aberto.
- Com um golem pesquisando, o livro vira as páginas. Sem a Estante, a Bancada não abre nem pesquisa.

**Observação:**

### PQ.2 Fila no grafo
- Abra a Bancada montada: à esquerda o grafo (uma linha por ramo), à direita a fila.
- Clique num projeto travado: ele entra na fila junto com o que falta antes dele. Clique de novo para tirar.
- A fila aceita até 5. Quando o 1º termina, a Bancada passa sozinha para o próximo.
- Confira se algum texto aparece cortado ou por cima de outro.

**Observação:**

### PQ.3 Só golems entregam e pesquisam
- A tela não tem espaços para o jogador pôr itens. Ponha um golem de Transporte levando as amostras do baú até a Bancada.
- Cada amostra mostra quanto já chegou (ex.: `40/128`).
- Com tudo entregue e sem golem pesquisador, o status fica **Sem pesquisador** e a barra não anda.
- Os custos dobraram: confira se o ritmo ficou bom.

**Observação:**

### PQ.4 Suco só da Bomba de Suco
- A Suqueira não faz mais Suco (só Água de algas e Lava de magma). A receita de Balde de Suco de açúcar e a de borboletas saíram.
- O Suco agora só vem da Bomba de Suco num Chunk de Suco.

**Observação:**

### PQ.5 Comando para liberar todas as pesquisas
- Com cheats ligados: `/golemmancy dev research all` conclui as 36 pesquisas; `/golemmancy dev research reset` apaga todas.

**Observação:**

### PQ.6 Crafting da Interface com qualquer madeira
- Ponha na rede tábuas de tipos diferentes (ex.: 3 de carvalho e 5 de bétula), sem 8 de um tipo só.
- Na Interface, puxe a receita do Baú pelo "+" do JEI e peça 1. A Interface deve craftar o baú usando as tábuas misturadas.

**Observação:**

## Operadores, Suqueira e Mineradoras (31/12)

### OP.1 Peça do operador por família
- Ponha golems sem peça para operar uma Bomba, a Suqueira, o Decantador, o Eletrificador, o Processador de Madeira e o Cultivador: a tela deve mostrar **peça errada**.
- Com a peça certa (Chave Inglesa; Machado no Processador; Mãos Hábeis no Cultivador), eles trabalham. O JEI mostra a peça em cada estrutura.
- Estruturas que já funcionavam com golem sem peça vão parar até o golem ganhar a peça.

**Observação:**

### OP.2 Receitas novas da Suqueira
- No JEI (ou na tela da Suqueira), confira as 9 receitas: água de algas, cacto, melancia, neve, gelo e gelo compactado; lava de magma, bloco de magma e pó de blaze + netherrack.

**Observação:**

### OP.3 Diamante mais raro
- Deixe uma Mineradora Avançada rodando um tempo: o diamante (8%) e a esmeralda (6%) devem sair bem menos que ouro e ferro. No Nether, o detrito antigo sai 3%.

**Observação:**

### DEV.6 Trabalhos no mundo e Golem Mãe em dados
- No JEI, confira as abas novas: Martelo de Golem, Peneira de Golem (com a chance de cada item), Vara de Pesca, Habitat de borboletas e Estágios da Golem Mãe.
- Ponha um golem de pedra ou de ferro ferido num Carregador com pedregulho ou lingote de ferro: ele deve se consertar (antes o porto recusava).
- No `/golemmancy dev` → Receitas, abra a aba Peneira, mude a chance do diamante no cascalho para 100%, salve e veja a Peneira dar diamante sempre. Depois clique em Restaurar.

**Observação:**

### DEV.7 Saques dos Blobs e custos das estruturas em dados
- Mate Blobs de carne dos 3 níveis: devem soltar o mesmo de antes (nível 3: 3 a 5 Essências e 1 a 2 Núcleos).
- Abra `data/golemmancy/golemmancy_multiblock/juicer.json` num datapack de teste, mude `"work_ticks"` de 90 para 20, use `/reload` e veja a Suqueira trabalhar bem mais rápido.

**Observação:**

