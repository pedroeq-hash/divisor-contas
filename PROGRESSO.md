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

- **Milestone:** M3 — `Item`
- **Feito:** M1 `Money` e M2 `Person` completos e revisados — 26 runs, 40 assertions.
- **Próximo passo:** ciclo 1 do `Item` — cria válido (`description`, `amount`, `participants`).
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

### M3 — `Item` ⬜
Conceito: unidade atômica de rateio; `#shares`.
- [ ] cria válido
- [ ] `amount` ≤ 0 levanta
- [ ] `participants` vazio levanta
- [ ] `shares` divisão exata
- [ ] `shares` com resto (R$ 10 / 3)
- [ ] `shares` para 1 pessoa
- [ ] revisado por Claude

### M4 — `Purchase` ⬜
Conceito: agrega `Item`s de um mesmo pagador+data (uma nota).
- [ ] cria válido
- [ ] `items` vazio levanta
- [ ] `total` soma os itens
- [ ] `shares` mescla itens (soma por pessoa)
- [ ] `shares.values` soma == `total`
- [ ] `participants` sem duplicatas
- [ ] revisado por Claude

### M5 — `Ledger` ⬜
Conceito: saldos líquidos; invariante soma = zero.
- [ ] lista vazia → `balances == {}`
- [ ] uma compra, um item, 2 participantes
- [ ] invariante soma-dos-saldos = zero (vários cenários)
- [ ] cenário "pombo-correio" (`A=+50, B=0, C=−50`)
- [ ] cenário nota de mercado itemizada
- [ ] revisado por Claude

### M6 — `Transfer` + `Settlement` ⬜
Conceito: algoritmo guloso; ≤ pessoas−1 transferências.
- [ ] `Transfer` value object + `to_s`
- [ ] saldos quites → `transfers` vazio
- [ ] todo `amount` é positivo
- [ ] aplicar transferências zera todos os saldos
- [ ] `transfers.size <= pessoas_com_saldo − 1`
- [ ] "pombo-correio" → exatamente 1 transferência
- [ ] caso com 4 pessoas
- [ ] revisado por Claude

### M7 — `Session` ⬜
Conceito: máquina de estados `:open`/`:closed`; guard clauses.
- [ ] nasce `open`
- [ ] `add_purchase` acumula
- [ ] `balances` / `settlement` refletem as compras
- [ ] `close!` muda status e grava `closed_at`
- [ ] `add_purchase` após `close!` levanta
- [ ] `close!` duas vezes levanta
- [ ] revisado por Claude

### M8 — `JsonStore` ⬜
Conceito: Repository; domínio não conhece JSON.
- [ ] arquivo inexistente → estado vazio + 1 sessão aberta
- [ ] round-trip `save` → `load` equivalente
- [ ] nota itemizada sobrevive ao round-trip
- [ ] sessão fechada mantém `closed_at`
- [ ] revisado por Claude

### M9 — Sinatra + ERB ⬜
Conceito: web como mecanismo de entrega; rotas finas.
- [ ] `GET /` — sessão aberta (moradores, compras por data, plano de transferências, botão fechar)
- [ ] `POST /roommates`
- [ ] `POST /purchases` (payer, date, N itens)
- [ ] `POST /purchases/:id/delete`
- [ ] `POST /sessions/:id/close` (fecha e abre nova)
- [ ] `GET /sessions` (histórico)
- [ ] `GET /sessions/:id` (detalhe)
- [ ] views + CSS
- [ ] revisado por Claude

### M10 — Acabamento ⬜
- [ ] validações de formulário + mensagens
- [ ] checklist "marcar transferência como paga" (opcional)
- [ ] casos-limite (nota só do comprador, 1 morador, sessão vazia)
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

---

## Log de sessões

| Data | O que rolou | Próximo passo |
|---|---|---|
| 2026-09-01 | Plano fechado e aprovado. Criados `PROGRESSO.md` e `CLAUDE.md`. | Fazer M0. |
| 2026-09-02 | M0 concluído: andaime pronto, `rake test` verde, Sinatra sobe. | M1 `Money`, ciclo 1. |
| 2026-09-14 | M1 `Money` concluído e revisado (21 runs, 34 assertions, 5 commits): cents, zero, ==, frozen?, aritmética, Comparable, sinal, parse, eql?/hash, to_s, split. | M2 `Person`. |
