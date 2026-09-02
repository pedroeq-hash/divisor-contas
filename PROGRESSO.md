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

- **Milestone:** M0 — Setup
- **Próximo passo:** criar Gemfile, Rakefile, `.gitignore`, `test/test_helper.rb`,
  `app.rb`, pastas; rodar `bundle install` e `bundle exec rake test` (0 testes, verde).
- **Bloqueios:** nenhum.

---

## Milestones

### M0 — Setup ⬜
- [ ] pastas `lib/ test/ views/ public/ data/`
- [ ] `Gemfile` + `bundle install`
- [ ] `Rakefile`
- [ ] `.gitignore`
- [ ] `test/test_helper.rb`
- [ ] `app.rb` mínimo responde "ok" em `http://localhost:4567`
- [ ] `bundle exec rake test` verde (0 testes)
- [ ] `git init` + primeiro commit

### M1 — `Money` (value object) ⬜
Conceito: centavos inteiros, imutável, igualdade por valor.
- [ ] guarda valor em `cents`
- [ ] `Money.zero`
- [ ] `==` / diferença por `cents`
- [ ] imutável (`frozen?`)
- [ ] `+`
- [ ] `-`
- [ ] `-@` (negação)
- [ ] `*` por `Integer`
- [ ] `Comparable` (`<=>`) → `positive?` / `negative?` / `zero?`
- [ ] `parse` de `"12,34"`, `"12.34"`, `"12"`
- [ ] `parse` de lixo levanta erro
- [ ] `eql?` / `hash` — serve de chave de Hash
- [ ] `to_s` → `"R$ 12,34"`
- [ ] `split(n)` — soma bate, resto distribuído, tamanho certo *(chamar Claude)*
- [ ] revisado por Claude

### M2 — `Person` ⬜
Conceito: identidade (igualdade por `id`, não por nome).
- [ ] cria e lê `id` / `name`
- [ ] igualdade por `id`
- [ ] `to_s` → `name`
- [ ] serve de chave de Hash
- [ ] revisado por Claude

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
- **Testes:** Minitest. Rodar contínuo com `bundle exec rerun -x -- rake test`.
- **Idioma dos nomes de classe:** _(definir — inglês ou português)_

---

## Log de sessões

| Data | O que rolou | Próximo passo |
|---|---|---|
| 2026-09-01 | Plano fechado e aprovado. Criados `PROGRESSO.md` e `CLAUDE.md`. | Fazer M0. |
