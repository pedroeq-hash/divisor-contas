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

Para corrigir uma compra, use "Editar" na lista de compras da conta. Pessoas são
renomeadas ou excluídas em "Pessoas", no topo. Só dá para excluir quem não está em
nenhuma conta.

Fechar uma conta manda ela para o histórico, e ela não aceita mais compras.

## Ler a nota fiscal pelo QR code

Funciona com NFC-e emitida em Sergipe (o QR aponta para a Sefaz-SE).

1. Na conta, abra "Ler nota fiscal (QR code)" e toque em "Fotografar o QR da nota".
2. O app lê o QR, busca a nota na Sefaz e preenche loja, data e itens, com todo
   mundo marcado em cada item.
3. Escolha quem pagou, desmarque quem não participa de cada item e lance.

Nada é gravado até você clicar em "Lançar compra". Se a nota tiver desconto, o app
avisa que a soma dos itens não bate com o valor pago, para você ajustar algum item.

Se a foto não funcionar, leia o QR com a câmera do celular, copie o link e cole no
campo "Ou cole o link do QR". A leitura da foto precisa de internet no celular
(carrega a biblioteca jsQR), e a busca da nota precisa de internet no PC.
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
`Transfer`, `Settlement`, `Tab`, `JsonStore`, `NfceReader`), a parte web em `app.rb`
e `views/`. Os testes do `NfceReader` usam `test/fixtures/nfce_se.html`, uma nota real
com chave, protocolo e nomes trocados por valores falsos.
