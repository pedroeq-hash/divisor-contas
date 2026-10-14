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

- **Milestone:** M7 — `Tab`
- **Feito:** M1 `Money`, M2 `Person`, M3 `Item`, M4 `Purchase`, M5 `Ledger`, M6 `Transfer` + `Settlement` completos e revisados (suíte verde).
- **Próximo passo:** ciclo 1 da `Tab` — cria válida (`name`, `members`, nasce `open`).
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

### M7 — `Tab` (era `Session` — ver revisão de escopo 2026-09-15) ⬜
Conceito: conta nomeada e independente, com membros fixos; máquina de estados
`:open`/`:closed`; guard clauses. Fechar só arquiva, não reabre sozinha.
- [ ] cria válida (`name`, `members`, nasce `open`)
- [ ] `members` vazio levanta
- [ ] `add_purchase` acumula
- [ ] `balances` / `settlement` refletem as compras
- [ ] `close!` muda status e grava `closed_at`
- [ ] `add_purchase` após `close!` levanta
- [ ] `close!` duas vezes levanta
- [ ] revisado por Claude

### M8 — `JsonStore` ⬜
Conceito: Repository; domínio não conhece JSON. Guarda `people` + lista plana
de `tabs` (sem "conta atual").
- [ ] arquivo inexistente → estado vazio (`people: []`, `tabs: []`)
- [ ] round-trip `save` → `load` equivalente
- [ ] várias `Tab`s simultâneas (uma aberta, uma fechada) sobrevivem com `member_ids`/`status` corretos
- [ ] nota itemizada sobrevive ao round-trip
- [ ] `Tab` fechada mantém `closed_at`
- [ ] revisado por Claude

### M9 — Sinatra + ERB ⬜
Conceito: web como mecanismo de entrega; rotas finas; sem "conta atual" única.
- [ ] `GET /` — lista `Tab`s abertas + form "nova conta" (nome + seleção de membros)
- [ ] `POST /people` (era `/roommates`)
- [ ] `POST /tabs` (cria conta: `name`, `member_ids[]`)
- [ ] `GET /tabs/:id` — detalhe (membros, compras por data, plano de transferências, botão fechar se `open?`)
- [ ] `POST /tabs/:id/purchases` (payer, date, N itens)
- [ ] `POST /tabs/:id/purchases/:purchase_id/delete`
- [ ] `POST /tabs/:id/close` (só arquiva, não abre outra)
- [ ] `GET /tabs` (histórico — todas, abertas e fechadas)
- [ ] views (`index.erb`, `tab.erb`, `tabs.erb`) + CSS
- [ ] revisado por Claude

### M10 — Acabamento ⬜
- [ ] validações de formulário + mensagens
- [ ] checklist "marcar transferência como paga" (opcional)
- [ ] botão "duplicar conta" (copia `name` + `members` pro form de criação)
- [ ] casos-limite (nota só do comprador, `Tab` com 1 membro, fechar `Tab` vazia, 2 `Tab`s abertas não se misturam)
- [ ] `web_test.rb` com `rack-test`
- [ ] teste ponta-a-ponta do plano (Verification) passa
- [ ] revisado por Claude

---

## Decisões e convenções

- **TDD sempre:** Red → Green → Refactor. Um caso de teste por vez.
- **Pedro escreve todo o código.** Claude dá conceito, interface, lista de casos e revisão.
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
