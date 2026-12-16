# Progresso — Divisor de Contas

Acompanhamento do roteiro. Plano completo em
`C:\Users\pedro\.claude\plans\quero-criar-um-app-lucky-grove.md`.

## Como usar

- Marque `[x]` cada ciclo de TDD que fechar **verde**.
- Só marque **"revisado por Claude"** depois que eu conferir o código.
- O bloco **Agora** no topo diz sempre qual é o próximo passo.
- No fim de cada sessão, adicione uma linha em **Log de sessões**.

## Estado

| Símbolo | Significado |
|---|---|
| ⬜ | não começado |
| 🟨 | em andamento |
| ✅ | pronto e revisado |

---

## Agora

- **Status:** em uso. App web (118 testes) e app Android publicados; v0.1.5 (125 testes no `:core`) publicada.
- **Como usar:** web: `iniciar.bat` (ver `README.md`). Android: Obtainium com `https://github.com/pedroeq-hash/divisor-contas`.
- **Próximo passo:** usar no dia a dia; bugs: conectar o celular no cabo e pedir para ler o logcat (tag `Divisor`).
- **Testes com servidor:** usar `PORT=4600` e `DIVISOR_DATA` no scratchpad; a 4567 é o servidor real do Pedro.
- **Bloqueios:** `rerun` não funciona no Ruby 4.0/Windows; usar `t` = `bundle exec rake test` na mão.

---

## Milestones

### M0 — Setup ✅
- [x] `Gemfile` + `bundle install` (21 gems)
- [x] `Rakefile`
- [x] `.gitignore`
- [x] `test/test_helper.rb`
- [x] `app.rb` mínimo responde "ok" em `http://localhost:4567`
- [x] `bundle exec rake test` verde (0 testes)
- [x] `git init` + primeiro commit
- [ ] pastas `lib/ views/ public/ data/` (criar `lib/` no M1; resto depois)

### M1 — `Money` (value object) ✅
Conceito: centavos inteiros, imutável, igualdade por valor.
- [x] guarda valor em `cents`
- [x] `Money.zero`
- [x] `==` / diferença por `cents`
- [x] imutável (`frozen?`)
- [x] `+`
- [x] `-`
- [x] `-@` (negação)
- [x] `*` por `Integer`
- [x] `Comparable` (`<=>`, `<` `>` `sort`)
- [x] `positive?` / `negative?` / `zero?`
- [x] `parse` de `"12,34"`, `"12.34"`, `"12"`
- [x] `parse` de lixo levanta erro
- [x] `eql?` / `hash` — serve de chave de Hash
- [x] `to_s` → `"R$ 12,34"`
- [x] `split(n)` — soma bate, resto distribuído, tamanho certo
- [x] revisado por Claude

### M2 — `Person` ✅
Conceito: identidade (igualdade por `id`, não por nome).
- [x] cria e lê `id` / `name`
- [x] igualdade por `id`
- [x] `to_s` → `name`
- [x] serve de chave de Hash
- [x] revisado por Claude

### M3 — `Item` ✅
Conceito: unidade atômica de rateio; `#shares`.
- [x] cria válido
- [x] `amount` ≤ 0 levanta
- [x] `participants` vazio levanta
- [x] `shares` divisão exata
- [x] `shares` com resto (R$ 10 / 3)
- [x] `shares` para 1 pessoa
- [x] revisado por Claude

### M4 — `Purchase` ✅
Conceito: agrega `Item`s de um mesmo pagador+data (uma nota).
- [x] cria válido
- [x] `items` vazio levanta
- [x] `total` soma os itens
- [x] `shares` mescla itens (soma por pessoa)
- [x] `shares.values` soma == `total`
- [x] `participants` sem duplicatas
- [x] revisado por Claude

### M5 — `Ledger` ✅
Conceito: saldos líquidos; invariante soma = zero.
- [x] lista vazia → `balances == {}`
- [x] uma compra, um item, 2 participantes
- [x] invariante soma-dos-saldos = zero (vários cenários)
- [x] cenário "pombo-correio" (`A=+50, B=0, C=−50`)
- [x] cenário nota de mercado itemizada
- [x] revisado por Claude

### M6 — `Transfer` + `Settlement` ✅
Conceito: algoritmo guloso; ≤ pessoas−1 transferências.
- [x] `Transfer` value object + `to_s`
- [x] saldos quites → `transfers` vazio
- [x] todo `amount` é positivo
- [x] aplicar transferências zera todos os saldos
- [x] `transfers.size <= pessoas_com_saldo − 1`
- [x] "pombo-correio" → exatamente 1 transferência
- [x] caso com 4 pessoas (valores exatos; depende do `Transfer#==`)
- [x] `Transfer`: igualdade por valor (`==`), um teste por campo
- [x] `Transfer`: `eql?`/`hash` (feito, testado via busca em Hash)
- [x] `Transfer`: imutável (`freeze` no `initialize`, teste `frozen?`)
- [x] `Settlement`: soma dos saldos ≠ zero levanta `ArgumentError`; `{}` é válido
- [x] revisado por Claude

**Refactor do `Settlement` (decidido):**
- [x] Guard clause no `initialize`: soma dos saldos ≠ zero levanta `ArgumentError` (evita loop infinito em `transfers`). Soma via `sum(Money.zero)`, então `{}` é válido.
- [x] `balances.dup` é cópia rasa e está correto (ver Decisões).
- [x] Nomes: locais em PT, API em EN (ver Decisões). `transfer_array` virou `transfer_lista`.

> A partir do M7, o código foi escrito pelo Claude (ver Decisões, 2026-11-28).
> "Revisado por Pedro" fica para ele marcar depois de ler.

### M7 — `Tab` ✅
Conceito: conta nomeada e independente, com membros fixos; máquina de estados
`:open`/`:closed`; guard clauses. Fechar só arquiva, não reabre sozinha.
- [x] cria válida (`name`, `members`, nasce `open`)
- [x] `members` vazio levanta
- [x] `add_purchase` acumula
- [x] `add_purchase` de quem não é membro levanta
- [x] `balances` inclui membro sem movimento (`Money.zero`)
- [x] `balances` / `settlement` refletem as compras
- [x] `remove_purchase`
- [x] `close!` muda status e grava `closed_at`
- [x] `add_purchase` após `close!` levanta
- [x] `close!` duas vezes levanta
- [ ] revisado por Pedro

### M8 — `JsonStore` ✅
Conceito: Repository; domínio não conhece JSON. Guarda `people` + lista plana
de `tabs` (sem "conta atual").
- [x] arquivo inexistente → estado vazio (`people: []`, `tabs: []`)
- [x] round-trip `save` → `load` equivalente
- [x] várias `Tab`s simultâneas (uma aberta, uma fechada) sobrevivem com `member_ids`/`status` corretos
- [x] nota itemizada sobrevive ao round-trip
- [x] `Tab` fechada mantém `closed_at`
- [x] escrita atômica (`.tmp` + rename) e backup `.bak` do anterior
- [ ] revisado por Pedro

### M9 — Sinatra + ERB ✅
Conceito: web como mecanismo de entrega; rotas finas; sem "conta atual" única.
- [x] `GET /` — lista `Tab`s abertas + form "nova conta" (nome + seleção de membros)
- [x] `POST /people` (era `/roommates`)
- [x] `POST /tabs` (cria conta: `name`, `member_ids[]`)
- [x] `GET /tabs/:id` — detalhe (membros, compras por data, plano de transferências, botão fechar se `open?`)
- [x] `POST /tabs/:id/purchases` (payer, date, N itens)
- [x] `POST /tabs/:id/purchases/:purchase_id/delete`
- [x] `POST /tabs/:id/close` (só arquiva, não abre outra)
- [x] `GET /tabs` (histórico — todas, abertas e fechadas)
- [x] views (`layout.erb`, `index.erb`, `tab.erb`, `tabs.erb`, `erro.erb`) + CSS mobile-first
- [x] acesso pelo celular na rede local (`bind 0.0.0.0`, URL impressa ao subir)
- [ ] revisado por Pedro

### M10 — Acabamento ✅
- [x] validações de formulário + mensagens (422 com página de erro, nada é gravado)
- [x] valor aceita `12`, `12,5`, `12,50`, `12.50`, `R$ 1.234,56`
- [ ] checklist "marcar transferência como paga" (fora; só se o uso pedir)
- [x] botão "duplicar conta" (copia `name` + `members` pro form de criação)
- [x] casos-limite (`Tab` com 1 membro, fechar `Tab` vazia, 2 `Tab`s abertas não se misturam)
- [x] `web_test.rb` com `rack-test`
- [x] teste ponta-a-ponta com servidor real: cadastro, compra, acesso pelo IP da rede, reinício preserva dados, fechar bloqueia compra
- [x] `iniciar.bat` + `README.md` (firewall, atalho na inicialização, backup)
- [ ] revisado por Pedro

### Rodada 2 — pedidos depois do uso 🟨
- [x] pessoas: página `/people`, renomear (vale em todas as contas) e excluir quem não está em conta
- [x] editar compra (`Tab#replace_purchase` + `GET .../edit` e `POST .../:purchase_id`)
- [x] form de compra virou partial (`_compra_form.erb`), usado na criação e na edição
- [x] botão "×" para remover item; linha de item vazia é ignorada
- [x] não deixa desmarcar o último participante de um item (aviso em balão)
- [x] NFC-e por QR code (Sefaz-SE): página vem pronta do servidor, sem captcha.
      `NfceReader` (regex sobre o layout nacional, sem gem nova) + `POST /tabs/:id/nfce`
      preenche o form sem gravar; só aceita hosts da Sefaz-SE; avisa se itens ≠ valor pago
- [x] leitura testada com a nota real (servidor + HTTPS) e com fixture anonimizada
- [ ] testar no celular: "×", aviso do último participante, editar compra, foto do QR

### Rodada 3 — redesenho de UX/UI 🟨
Design: https://claude.ai/artifact/9oi929Efx3FhBbTjBtuFbr (telas em claro e escuro).
- [x] cabeçalho com contexto (voltar + "Conta"/"Conta Casa" + título) em toda tela interna
- [x] abas inferiores (Contas, Pessoas, Histórico) nas telas principais
- [x] nova conta e nova compra em telas próprias (`GET /tabs/new`, `GET /tabs/:id/purchases/new`)
- [x] conta: total, "Para quitar", saldos em cartões, compras clicáveis, "+ Nova compra" fixo
- [x] menu "⋯" (duplicar, fechar) e confirmação de fechar em folha (`<dialog>`)
- [x] form de compra: pessoas como botões (destaque por cor, sem check), "×" na linha do item,
      total ao vivo no rodapé fixo, "Apagar compra" na edição
- [x] tema claro/escuro: segue o sistema; botão da lua grava a escolha (`localStorage`)
- [x] CSS reescrito com tokens; campo + botão em grade (não quebram linha)
- [x] `PORT` configurável (testes na 4600 não caem no servidor real)
- [ ] testar no celular nos dois temas: navegação, "⋯", fechar conta, chips, "×", balão, total ao vivo

### Rodada 4: app Android pelo Obtainium 🟨
Versão que roda sozinha no celular (dados no aparelho, sem sincronizar com o PC).
Toolchain e fluxo de release copiados do tv-facil (`C:\dev\android-tools`, chave fora do repo).
- [x] `android/core`: porte de `lib/` + regras do `app.rb` (`Divisor`), mesmos testes (118)
- [x] lê e grava o `state.json` no mesmo formato do app Ruby (teste com arquivo gerado pelo Ruby)
- [x] `android/app`: telas Compose, backup (exportar/importar), NFC-e por foto do QR (zxing)
- [x] chave em `C:\dev\chaves\divisor.jks` + `divisor.properties`
- [x] repo público `pedroeq-hash/divisor-contas`; `CLAUDE.md` e "Gabriela" tirados do histórico
- [x] release v0.1.0 com o APK assinado; CI roda `:core:test` e os testes Ruby
- [x] Pedro: guardar cópia da chave e do `divisor.properties` no gerenciador de senhas (base64 numa nota do Bitwarden)
- [x] Pedro: instalar pelo Obtainium e testar: backup importado com saldos iguais ao PC, QR real ok
- [ ] testar: importar `state.json` do PC e comparar saldos; compra manual; foto de QR real;
      editar/apagar compra; fechar conta; modo avião; tema escuro
- [x] v0.1.1: tema (sistema/claro/escuro) no menu ⋮, aviso de sair sem salvar nos forms, aviso de nota já lançada (mesma loja, data e total)
- [x] atualizar por cima sem perder dados (v0.1.1 pelo Obtainium e v0.1.2 pelo adb)
- [x] v0.1.2: foto do QR volta para a nova compra mesmo quando a Samsung encerra o app com a câmera aberta; registro com a tag `Divisor` para depurar pelo cabo
- [ ] **Rever em 2027:** verificação de desenvolvedor do Google para sideload em celular
      certificado. Saída: conta gratuita de "distribuição limitada" registrando
      `br.divisorcontas` com a chave atual, ou instalar por ADB (ver nota do tv-facil)

---

## Decisões e convenções

- **TDD sempre:** Red → Green → Refactor. Um caso de teste por vez.
- ~~**Pedro escreve todo o código.**~~ Valeu até o M6. **Em 2026-11-28** Pedro priorizou a pós
  em dados e a busca de vaga, e pediu que Claude terminasse o app (M7–M10) para uso diário.
- **Uso (2026-11-28):** app roda no PC, celular acessa pelo Wi-Fi de casa. JSON local basta;
  sem deploy, sem login.
- **Dinheiro:** sempre centavos `Integer`, nunca `Float`.
- **Value objects** (`Money`, `Transfer`) são imutáveis (`freeze`) e comparados por valor.
- **Testes:** Minitest. `rerun` não funciona no Ruby 4.0/Windows — roda na mão com
  `function t { bundle exec rake test }` na sessão do PowerShell.
- **Idioma dos nomes de classe:** inglês (`Money`, `Person`...), como já vem sendo feito.
- **Nomes (decidido no M6):** API pública e classes em inglês (`balances`, `transfers`, `payer`,
  `amount`); nomes de teste e variáveis locais dentro de métodos em português (`credito`,
  `pessoa_maior_credor`). Não misturar os dois idiomas no mesmo identificador.
- **Cópia rasa (`dup`) é segura enquanto `Money` for imutável:** `Settlement#transfers` faz
  `balances.dup` e só reatribui chaves da cópia (`copia[x] -= valor` cria um `Money` novo),
  nunca modifica um `Money`. Se `Money` deixar de ser imutável, isso vira bug silencioso.
- **Redução de coleção sempre com valor inicial:** `sum(Money.zero)`, nunca `reduce(:+)`, senão
  a coleção vazia devolve `nil` (bug pego no guard do `Settlement`; mesmo padrão do `Purchase#total`).
- **Validar onde o dado entra quando o erro vira travamento:** `Settlement` valida soma zero no
  `initialize` porque saldos inválidos causariam loop infinito, ao contrário de `payer`/`date`
  no `Purchase` (YAGNI).
- **Escopo (2026-09-15):** o app suporta **várias `Tab`s simultâneas** (contas nomeadas
  com membros fixos, ex. "Casa" e "Rolê de sexta"), não uma conta única da casa.
  Fechar uma `Tab` só arquiva, nunca reabre outra sozinha. Detalhes no plano
  (seção Context, revisão de escopo) e nos milestones M7–M9 abaixo.

---

## Log de sessões

| Data | O que rolou | Próximo passo |
|---|---|---|
| 2026-09-01 | Plano fechado e aprovado. Criados `PROGRESSO.md` e `CLAUDE.md`. | Fazer M0. |
| 2026-09-02 | M0 concluído: andaime pronto, `rake test` verde, Sinatra sobe. | M1 `Money`, ciclo 1. |
| 2026-09-14 | M1 `Money` concluído e revisado (21 runs, 34 assertions, 5 commits): cents, zero, ==, frozen?, aritmética, Comparable, sinal, parse, eql?/hash, to_s, split. | M2 `Person`. |
| 2026-09-16 | M2 `Person` concluído e revisado (26 runs, 40 assertions). Revisão de escopo: app vai suportar várias `Tab`s simultâneas (era `Session` única). Plano, `PROGRESSO.md` e `CLAUDE.md` atualizados; M3–M6 não são afetados. | M3 `Item`, ciclo 1. |
| 2026-09-18 | M3 `Item` concluído e revisado (32 runs, 49 assertions): validação, `#shares` via `zip`+`to_h`. Decisão registrada: sem type-check de elementos em `participants` (YAGNI). | M4 `Purchase`, ciclo 1. |
| 2026-09-21 | M4 `Purchase` concluído e revisado (38 runs, 57 assertions): `total` via `sum` com seed `Money.zero`, `shares` via `reduce`+`merge` com bloco, `participants` via `flat_map`+`uniq` (dedup por `eql?`/`hash` do `Person`, payoff do M2). Só validado `items` vazio — mesma lógica YAGNI do M3 pra `payer`/`date`/`store`. | M5 `Ledger`, ciclo 1. |
| 2026-09-28 | M5 `Ledger` concluído e revisado (45 runs, 65 assertions): `balances` via crédito (payer ganha `total`) menos débito (`shares` negados), mesclados com `merge`+bloco; `people` via `map`+`flat_map`+`uniq`. Cinco cenários testados, incluindo "pombo-correio" (prova concreta da ideia central do projeto) e nota de mercado itemizada. | M6 `Transfer`+`Settlement`, ciclo 1. |
| 2026-10-07 | M6 `Transfer` + `Settlement` concluído e revisado (suíte verde). `Transfer` virou value object de verdade: `==` por campo (bug de `=` no lugar de `==` achado e corrigido), `eql?`/`hash` testados via busca em Hash, `freeze`. `Settlement`: guloso com cópia rasa segura (`Money` imutável), guard clause no `initialize` (soma ≠ zero → `ArgumentError`, evita loop infinito), `sum(Money.zero)` em vez de `reduce(:+)` (pegou o caso `{}`). Decisões de nomes e de `dup` anotadas. | M7 `Tab`, ciclo 1. |
| 2026-11-28 | Mudança de estratégia: Claude implementou M7–M10. `Tab` (validação de membros, `balances` com todos os membros, `close!`), `JsonStore` (escrita atômica + `.bak`), app Sinatra com 5 views e CSS mobile-first, `iniciar.bat`, `README.md`. 90 runs, 152 assertions. Testado com servidor real pelo IP da rede. | Pedro: liberar firewall (README), usar e anotar o que faltar. |
| 2026-11-28 | Rodada 2, itens 1–3: renomear/excluir pessoa, editar compra, remover item, trava do último participante. 102 runs, 180 assertions. | Spike NFC-e SE com link de QR real. |
| 2026-11-28 | Rodada 2, item 4: leitura de NFC-e de Sergipe pelo QR (foto com jsQR no navegador ou link colado) pré-preenche a compra. 112 runs, 211 assertions. | Pedro testar no celular. |
| 2026-11-28 | Rodada 3: redesenho de todas as telas (design no Artifact, depois no app), tema claro/escuro. 116 runs, 233 assertions. Incidente: um teste de fumaça caiu no servidor real (porta 4567) e criou 3 pessoas de teste; removidas pela rota de exclusão, dados conferidos. `PORT` agora é configurável. | Pedro reiniciar o `iniciar.bat` e testar no celular. |
| 2026-11-29 | Rodada 4: app Android em Kotlin (porte do domínio e das regras com 118 testes, telas Compose, backup, NFC-e por QR). Repo público criado; `CLAUDE.md` e um nome real tirados do histórico (backup em `C:\codes\divisor-contas-antes-da-limpeza.bundle`). Release v0.1.0 assinado. Não testado em aparelho ainda. | Pedro instalar pelo Obtainium e testar. |
| 2026-11-29 | Pedro testou a v0.1.0: importação e QR ok. v0.1.1: seletor de tema, confirmação de sair sem salvar, aviso de compra repetida (`Divisor.compraParecida`, 121 testes). | Pedro atualizar e testar. |
| 2026-11-29 | Bug: depois da foto do QR o app voltava para Contas. Logcat mostrou o lmkd da Samsung encerrando o app com a câmera aberta. v0.1.2 salva a pilha de telas e acha a foto pelo caminho fixo; testado no celular derrubando o app com `am kill` durante a câmera (nota lida, 7 itens). | Usar; bugs pelo logcat. |
| 2026-12-02 | v0.1.3: teclado não tampa mais o campo (`imePadding` no `Conteudo`) e botão Enviar nas transferências (folha de compartilhar do Android, texto em `Divisor.textoTransferencias`, 122 testes). Só no Android; não testado no aparelho. | Pedro atualizar e testar teclado e envio. |
| 2026-12-10 | QR parou (`SSLHandshake`): a Sefaz-SE passou a redirecionar `http://www.nfce.se.gov.br` para o mesmo host em HTTPS com certificado autoassinado (FortiWEB) antes de `nfce.sefaz.se.gov.br`. `enderecoDireto`/`endereco_direto` vai direto ao host final, nos dois lados; testado contra a Sefaz real pelo Ruby. Campo de valor no Android preenche da direita para a esquerda (`Divisor.digitarValor`, dígitos = centavos). 117 testes Ruby, 124 no `:core`. Release v0.1.4 publicado. | Pedro atualizar e testar QR e campo de valor. |
| 2026-12-16 | QR voltou a dar "não tem itens" uma vez. Diagnóstico pelo cabo (build com log temporário, já removido): a mesma leitura funcionou, 7 itens; a causa da falha anterior não ficou registrada. v0.1.5: quando a página não tem itens, o erro mostra o aviso da Sefaz (`div.avisoErro`, ex. QR inválido, nota ainda não disponível), nos dois lados. 118 testes Ruby, 125 no `:core`. | Usar; se falhar, anotar o aviso que aparece. |
