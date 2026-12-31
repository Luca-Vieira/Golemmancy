# Golemmancy — Fluxo do agente e boas práticas

Regras para qualquer agente de IA (Claude Code ou outro) que trabalhe neste repositório.
O que o mod é está no [`docs/PROJETO.md`](docs/PROJETO.md). **Leia-o antes da primeira tarefa.**

---

## 1. Papéis

- **O autor** decide o design: mecânicas, equilíbrio, visual, nomes, ordem do roteiro. Ele **não programa**; avalia tudo testando no jogo.
- **O agente** escreve todo o código, os testes e a documentação. Ele decide sozinho o que é **puramente técnico** (estrutura do código, algoritmos, otimizações) e leva ao autor o que é **de design**.
- **Idioma:** tudo em **português (BR)**: conversa, documentos, comentários no código e mensagens de commit. Os textos do jogo têm `pt_br` e `en_us`.

## 2. Antes de começar uma tarefa

1. Leia a parte do [`docs/PLANO.md`](docs/PLANO.md) sobre o tema e as dúvidas ligadas a ele no [`docs/DUVIDAS.md`](docs/DUVIDAS.md).
2. Veja o estado do repositório (`git status`, últimos commits). Não desfaça mudanças que você não fez.
3. Se o pedido tiver **decisões de design em aberto**, pergunte antes de programar:
   - poucas perguntas, cada uma com 2 a 4 opções;
   - a recomendada primeiro;
   - explique o que muda no jogo, não o código.
4. Se for técnico, decida e siga em frente. Conte a escolha em uma linha no final.

## 3. Fluxo de uma etapa

| # | Passo | Feito quando |
|---|---|---|
| 1 | **Planejar** | A lista de tarefas está clara e o design combinado |
| 2 | **Medir antes** (se mexer em golem, IA, tick ou desenho) | Há números de desempenho da versão atual |
| 3 | **Programar** | Compila sem avisos novos |
| 4 | **Testar** | Testes novos para o que mudou; **todos** os testes passando |
| 5 | **Medir depois** | Sem piora fora do ruído (seção 6) |
| 6 | **Documentar** | `PLANO.md`, `PROJETO.md`, traduções e dúvidas atualizados (seção 8) |
| 7 | **Commit + push** | Ramo `main` enviado ao GitHub (seção 9) |
| 8 | **Entregar** | Resumo para o autor: o que mudou no jogo, o que testar, números de desempenho. Oferecer abrir o jogo |

Uma etapa só termina com algo **testável no jogo**.

## 4. Regras do ambiente (obrigatórias)

- **Nunca compile nem rode os testes na pasta do projeto com o jogo aberto.** O Gradle reescreve as classes e o jogo do autor quebra com `NoClassDefFoundError`.
  - Antes de compilar, confira se há um Java do `runClient` rodando. Os daemons do Gradle (`GradleDaemon`) não contam.
  - Com o jogo aberto, trabalhe numa cópia:

    ```powershell
    robocopy . <pasta temporária>\build-copy /MIR /XD .git run run-gametest build .gradle
    ```

    Depois rode os testes lá. Com o jogo aberto, o desempenho medido fica ~30% pior.
- **Não baixe nada** (mods, bibliotecas, arquivos) sem perguntar ao autor, dizendo o quê, de onde e o tamanho.
- **Privacidade:** nunca envie dados pessoais do autor (e-mail, nome) para serviços de fora.
- **Git:** nunca `push --force`, nunca pular os ganchos e nunca reescrever o histórico já enviado.

## 5. Comandos

| Para quê | Comando |
|---|---|
| Abrir o jogo de teste | `.\gradlew.bat runClient` (rodar em segundo plano; o autor joga) |
| Todos os testes + desempenho | `.\gradlew.bat runGameTestServer` |
| Perfil de desempenho | `.\gradlew.bat runGameTestServer -Pprofile` (grava `run/profile.jfr`) |
| Testes com o Create (ligação do Porto de Rotação) | `.\gradlew.bat runGameTestServer -Pcreate` (põe o Create em `run-gametest/mods`; sem `-Pcreate` ele sai de lá) |
| Fotos de todas as telas e do JEI | `.\gradlew.bat runClient -Puishots` (ou `-Puishots=screen_` / `jei_`). **Peça permissão antes**; apague `run/screenshots/ui` depois de usar |
| Gerar o `.jar` | `.\gradlew.bat build` (sai em `build/libs/`) |
| Ajustar valores e criar receitas; página Progressão para pesquisas, objetivos, peças e golems (no jogo, operador) | `/golemmancy dev` (`/golemmancy dev reload` relê `config/golemmancy/values.json`; `/golemmancy dev wind <0-100> [raio]` põe a corda dos golems por perto nessa porcentagem, para testar Carregadores; `/golemmancy dev research all|reset` libera ou apaga todas as pesquisas). Valor novo ajustável: `DevValues.getInt("chave", padrão)` no código + linha em `DevValues.registerDefaults` + tradução `golemmancy.dev.value.<chave>` |

- O log dos testes, redirecionado pelo PowerShell, sai em **UTF-16**. Converta antes de procurar:

  ```bash
  iconv -f UTF-16LE -t UTF-8 gt.log > gt.txt
  ```

  Depois procure por `required tests|failed at|desempenho|\[teste\]`.
- Os testes rodam em `run-gametest`, **só com o Golemmancy**. O jogo de teste (`run/`) carrega também os mods de ajuda (JEI, KubeJS, Create).
- **Esquemáticas do autor:** quando ele disser o nome de uma estrutura, leia `run/schematics/<nome>.nbt`. É um NBT compactado em gzip, com `palette`, `blocks` e `size`.

## 6. Desempenho (prioridade do projeto)

O mundo vai ter muitos golems. Regras para todo código que roda por tick ou por quadro:

- **Nada caro a cada tick.**
  - Leia o mundo e os inventários só ao chegar no lugar, ou de tempos em tempos (~2–4 s).
  - Espalhe essas leituras entre os golems com um atraso inicial sorteado.
- **Replaneje só quando algo muda.** Use a "bandeira de repensar": o golem só escolhe uma nova tarefa depois de uma leitura da área ou de uma ação. Parado, ele não refaz a decisão a cada passo.
- **Guarde em cache o que não muda:** efeito das peças, caixa da área, receitas por item.
- **Caminhos:**
  - calcule uma vez por trecho e refaça só se acabar ou travar;
  - limite as tentativas e depois desista do alvo até a próxima leitura;
  - para trabalhar num bloco, vá até um lugar exato ao lado (`WorkSpots.standingSpot`) com `GolemNavigation.moveToBlock(alvo, velocidade, 0)`.
- **Na tela:** nada de criar objetos a cada quadro; modelos prontos; desenho caro só perto do jogador.
- **Meça antes e depois** com o teste de carga (lotes `perf_*` em `PerformanceGameTests`).
  - O computador varia ~±30% entre rodadas. Para comparar de verdade, rode a versão anterior intercalada com a nova, usando um `git worktree` do commit anterior numa pasta temporária.
  - Um comportamento novo de golem ganha um lote `perf_*` próprio (150 golems).
  - Informe os números ao autor e atualize a tabela de medições do `PROJETO.md` §10.

## 7. Boas práticas de código

### 7.1 Geral
- Siga o estilo do código ao redor. Comentários em português explicam **o porquê**, não o óbvio.
- **Toda lógica de jogo roda no servidor.** O cliente só desenha e mostra telas.
  - O que o cliente precisa ver vai por `SynchedEntityData` ou por mensagens em `network/`.
  - Código só de cliente fica em `client/`.
- **Todo texto do jogador vem de chaves de tradução**, em `pt_br.json` **e** `en_us.json`. Nada de texto fixo no código.
- **Nada de processo fixo no código (regra do autor, 31/12/2026).** Receitas, processos das estruturas, sorteios, custos e progressão ficam em **arquivos de dados** (receitas JSON em `data/golemmancy/recipe/<tipo>/`, etiquetas, arquivos de forma), editáveis por datapack e pelo `/golemmancy dev`. O código só lê os dados; o JEI e as telas mostram o que está nos dados. Processos fixos impedem criadores de modpack de mudar receitas e a progressão.
  - Processo de estrutura novo: use `MachineRecipe` (um tipo de receita por estrutura) ou crie um tipo de receita próprio, com os padrões do mod em arquivos JSON.
  - Achou algo ainda fixo no código? Avise o autor e ofereça passar para dados.
- Pense em quem vai estender com o KubeJS, mas não escreva integração com o KubeJS até o autor pedir.
- **Regras do jogo que o código respeita:**
  - **cheio = parar e esperar**: nunca derrubar itens nem derramar líquidos;
  - golem sem ordens fica no posto;
  - tudo o que o golem carrega é **gravado** no NBT e **solto ao morrer**.

### 7.2 Receitas de extensão

**Comportamento novo de golem:**
- uma classe `Goal` em `entity/ai/`, com `canUse` checando o papel (ex.: `golem.isLumberjack()`);
- registro no `registerGoals` do golem;
- se o papel novo concorre com o transporte, o `TransportItemsGoal` precisa pular esse papel.

**Peça nova:**
1. `GolemPartItem` com `PartSlot` e `Stats` em `ModItems`.
2. Modelo no golem: forma em `art/models/parts_geometry.json` (cubos + material de cada face, da biblioteca `art/textures/part_materials.py`), depois `python art/models/parts.py`. Ferramenta segurada na mão (origem do modelo na mão): etiqueta `golemmancy:held_in_hand`.
3. Modelo do item e receita.
4. Tradução do nome + linha `.desc` (para peças sem números).
5. Aba criativa.

**Golem novo:**
1. Subclasse de `BaseGolem`: vida, carga, encaixes, cérebro máximo, sons.
2. Registro em `ModEntities`, com os atributos registrados em `Golemmancy`.
3. Renderizador com `HumanoidGolemRenderer.Layout` e modelos em `models/entity/<golem>/`.
4. Ovo gerador, nascimento em `StrawHatItem.golemFor` e traduções.

**Estrutura nova:**
- forma em `data/golemmancy/golemmancy_multiblock/<nome>.json` (desenho em texto ou esquemática);
- controlador e block entity em `structure/`;
- operador e peça exigida segundo o `PLANO.md` §8.

### 7.3 Testes
- Cada funcionalidade ganha testes em `gametest/` (`@GameTestHolder`), que conferem o **resultado no mundo**: blocos, baús, carga do golem.
- **Moldes vazios** em `data/golemmancy/structure/`: `empty_7x4x7`, `empty_11x12x11` (árvores) e `empty_32x4x32` (desempenho). Para um tamanho novo, copie um molde vazio e troque só o campo `size` (NBT em gzip).
- Construa o cenário dentro do molde. A água solta se espalha: cerque-a.
- Use `helper.succeedWhen` para "acontece em algum momento" e `runAtTickTime` para "não pode acontecer".
- Um teste que falha é investigado até a causa, nunca afrouxado só para passar.

## 8. Documentação

| Mudou... | Atualize |
|---|---|
| Algo passou a existir no jogo | `PLANO.md`: marque 🔨 e descreva como funciona; adicione tópicos com espaço `**Observação:**` em `docs/TESTES-INGAME.md` |
| Etapa terminou | `PROJETO.md`: estado atual (§13) e roteiro (§14) |
| Desempenho medido | `PROJETO.md` §10 e a linha de desempenho do tema no `PLANO.md` |
| O autor respondeu uma dúvida | Aplique no `PLANO.md`; mova a dúvida do `DUVIDAS.md` para o `DUVIDAS-respondidas.md` |
| Surgiu uma pergunta de design | Nova dúvida numerada no `DUVIDAS.md` (próximo número livre) e o **(Dnn)** no `PLANO.md` |
| Comando ou ferramenta nova | `README.md` e a seção 5 deste arquivo |

**Estilo dos documentos:**
- frases curtas, listas e tabelas, linguagem simples, foco no que acontece no jogo;
- a legenda (🔨 existe · ✅ decidido · 💡 sugestão) vale em todos;
- **não renumere as seções** do `PLANO.md`: outros arquivos apontam para elas;
- sugestões do agente ficam marcadas com 💡 até o autor aprovar.

## 9. Commit e push

- **Autorizado sem perguntar** ao fim de uma etapa ou pedido concluído, com **todos os testes passando**.
- Faça um commit por etapa, com mensagem em português:
  - título curto do que mudou no jogo;
  - lista do que entrou;
  - última linha: `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- `git push origin main`. Nunca envie arquivos com segredos.

## 10. Conversa com o autor

- Explique **o que muda no jogo**, não o código. Termos técnicos só quando ajudarem, e explicados.
- Ao entregar, diga:
  - o que fazer para testar (receitas, cliques, modos da Batuta);
  - o que **não** foi verificado.
- Dê os números de desempenho com uma frase do que significam.
- Erros e testes que falharam são contados como são, com a causa.
- Não implemente ideias marcadas "a elaborar" (ex.: crafting automático por demanda) sem conversar antes.

## 11. Lista final de uma etapa

- [ ] Design combinado com o autor (ou só mudanças técnicas)
- [ ] Testes novos escritos; **todos** os testes passando
- [ ] Desempenho medido antes e depois, sem piora
- [ ] Traduções `pt_br` e `en_us` completas
- [ ] `PLANO.md`, `PROJETO.md`, `DUVIDAS.md` e `TESTES-INGAME.md` atualizados
- [ ] Commit + push
- [ ] Resumo para o autor com lista por tópicos + espaço de observações e oferta de abrir o jogo
