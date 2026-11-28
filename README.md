# Divisor de Contas

App web em Ruby (Sinatra) para dividir despesas entre grupos de pessoas. Cada conta
tem nome, membros fixos e compras com itens. O app calcula quanto cada um deve e
sugere o menor número de transferências para quitar tudo.

## Como usar

1. Dois cliques em `iniciar.bat` e deixe a janela aberta.
2. No PC, abra `http://localhost:4567`.
3. No celular, conectado ao mesmo Wi-Fi, abra o endereço que a janela mostra em
   "No celular" (algo como `http://192.168.1.8:4567`).

Fluxo: cadastre as pessoas, crie uma conta escolhendo os membros e lance as compras.
Numa nota de mercado, adicione um item por linha ("+ item") e desmarque quem não
participa de cada um. Para dividir um valor igualmente, use uma linha só.

Fechar uma conta manda ela para o histórico, e ela não aceita mais compras.
"Duplicar conta" abre o formulário de criação com o mesmo nome e os mesmos membros.

## Liberar o celular (uma vez)

Se o celular não abrir a página, o firewall do Windows está bloqueando a porta.
Abra o PowerShell como administrador e rode:

```powershell
New-NetFirewallRule -DisplayName "Divisor de Contas" -Direction Inbound -Protocol TCP -LocalPort 4567 -Action Allow -Profile Private
```

A regra vale só para redes marcadas como privadas. Confira se o Wi-Fi de casa está
como "Rede privada" nas configurações de rede do Windows.

## Subir junto com o PC (opcional)

Tecla Windows + R, digite `shell:startup` e crie ali um atalho para `iniciar.bat`.

## Dados

Tudo fica em `data/state.json`, que não vai para o git. A cada gravação, a versão
anterior é copiada para `data/state.json.bak`. Para fazer backup, copie a pasta `data/`.

O endereço do celular depende do IP que o roteador dá ao PC e pode mudar. Se parar de
abrir, confira o endereço na janela do `iniciar.bat`.

## Desenvolvimento

```
bundle install
bundle exec rake test
```

O código do domínio está em `lib/` (`Money`, `Person`, `Item`, `Purchase`, `Ledger`,
`Transfer`, `Settlement`, `Tab`, `JsonStore`), a parte web em `app.rb` e `views/`.
