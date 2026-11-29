# Divisor de Contas

Divide despesas entre grupos de pessoas. Cada conta tem nome, membros fixos e compras
com itens. O app calcula quanto cada um deve e sugere o menor número de transferências
para quitar tudo.

São duas versões com as mesmas regras: um app web em Ruby (Sinatra), que roda no PC e
o celular abre pelo Wi-Fi de casa, e um app Android em Kotlin (pasta `android/`), que
roda sozinho no celular. Os dados das duas não sincronizam.

## Como usar

1. Dois cliques em `iniciar.bat` e deixe a janela aberta.
2. No PC, abra `http://localhost:4567`.
3. No celular, conectado ao mesmo Wi-Fi, abra o endereço que a janela mostra em
   "No celular" (algo como `http://192.168.1.8:4567`).

O app tem três abas no rodapé: Contas, Pessoas e Histórico. O tema segue o do
celular; o botão da lua, no topo, troca entre claro e escuro.

Fluxo: cadastre as pessoas na aba Pessoas, crie uma conta em "Nova conta" e, dentro
dela, toque em "Nova compra". Numa nota de mercado, adicione um item por linha
("Adicionar item") e desmarque quem não participa de cada um. Para dividir um valor
igualmente, use um item só.

Para corrigir uma compra, toque nela na lista da conta; "Apagar compra" fica no fim
dessa tela. Pessoas são renomeadas (lápis) ou excluídas (lixeira) na aba Pessoas. Só
dá para excluir quem não está em nenhuma conta.

O menu "⋯" no topo da conta tem "Duplicar conta" (abre uma conta nova com os mesmos
membros) e "Fechar conta" (manda para o histórico; ela não aceita mais compras).

## Ler a nota fiscal pelo QR code

Funciona com NFC-e emitida em Sergipe (o QR aponta para a Sefaz-SE).

1. Na conta, toque em "Nova compra" e depois em "Foto do QR".
2. O app lê o QR, busca a nota na Sefaz e preenche loja, data e itens, com todo
   mundo marcado em cada item.
3. Escolha quem pagou, desmarque quem não participa de cada item e lance.

Nada é gravado até você clicar em "Lançar compra". Se a nota tiver desconto, o app
avisa que a soma dos itens não bate com o valor pago, para você ajustar algum item.

Se a foto não funcionar, leia o QR com a câmera do celular, copie o link e use
"Colar link". A leitura da foto precisa de internet no celular (carrega a biblioteca
jsQR), e a busca da nota precisa de internet no PC.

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

## App Android (Obtainium)

A pasta `android/` tem uma versão do app que roda sozinha no celular, sem o PC e sem
Wi-Fi: as telas e as regras são as mesmas, e os dados ficam só no aparelho. As duas
versões não sincronizam.

Instalar:

1. Instale o [Obtainium](https://github.com/ImranR98/Obtainium) no celular.
2. Em "Adicionar app", cole `https://github.com/pedroeq-hash/divisor-contas`.
3. Permita "instalar apps desconhecidos" para o Obtainium quando o Android pedir.

O Obtainium avisa quando sai versão nova. Atualizar mantém os dados.

Para levar os dados do PC para o celular, copie `data/state.json` para o celular e,
no app, use o menu "⋮" de qualquer tela principal, "Importar backup". O mesmo menu tem
"Exportar backup". Desinstalar o app apaga os dados, então exporte antes.

A leitura da nota funciona igual à do app web: "Foto do QR" abre a câmera do celular,
e a busca na Sefaz precisa de internet. O resto funciona offline.

### Publicar uma versão

No PowerShell, na raiz do projeto:

```powershell
. .\ferramentas\env.ps1
cd android
.\gradlew :core:test :app:assembleRelease
gh release create v0.1.1 app\build\outputs\apk\release\app-release.apk --title "v0.1.1"
```

Antes, suba `versionCode` (+1) e `versionName` em `android/app/build.gradle.kts`.
Sem isso o Android recusa a atualização.

A chave de assinatura fica em `C:\dev\chaves\divisor.jks` e `divisor.properties`,
fora do repositório. Guarde uma cópia em lugar seguro: sem ela não dá para publicar
atualização, e trocar de chave obriga a desinstalar o app (e perder os dados).

## Desenvolvimento

```
bundle install
bundle exec rake test
```

O app Android: `. .\ferramentas\env.ps1`, depois `cd android` e `.\gradlew :core:test`.
O domínio em Kotlin (`android/core`) é o porte de `lib/` e das regras do `app.rb`, com
os mesmos testes; as telas (Compose) ficam em `android/app`.

O código do domínio está em `lib/` (`Money`, `Person`, `Item`, `Purchase`, `Ledger`,
`Transfer`, `Settlement`, `Tab`, `JsonStore`, `NfceReader`), a parte web em `app.rb`
e `views/`. Os testes do `NfceReader` usam `test/fixtures/nfce_se.html`, uma nota real
com chave, protocolo e nomes trocados por valores falsos.

### Regra dos dois lados

Toda regra de negócio existe duas vezes: em Ruby (`lib/` e `app.rb`) e em Kotlin
(`android/core`, classe `Divisor` para o que no Ruby fica no `app.rb`). Ao mudar uma
regra, mude nos dois e escreva o teste nos dois. O formato do `state.json` também é
o mesmo; o teste `JsonStoreTest` lê um arquivo gravado pelo Ruby
(`android/core/src/test/resources/state_ruby.json`) para garantir isso.

Dinheiro é sempre em centavos inteiros (`Integer` no Ruby, `Long` no Kotlin), nunca
número com vírgula.

### Depurar o app Android pelo cabo

Com a depuração USB ligada no celular (Opções do desenvolvedor) e o cabo no PC:

```powershell
C:\scrcpy\adb.exe logcat -v time -s Divisor:V ActivityManager:I
```

O app registra com a etiqueta `Divisor` a troca de telas, a câmera, a leitura do QR,
a busca da nota e as mensagens de erro. `ActivityManager` mostra quando o Android
abre ou encerra o app.

Para instalar uma versão de teste sem perder os dados, use o APK de release (o de
debug tem outra assinatura e obriga a desinstalar):

```powershell
.\gradlew :app:assembleRelease
C:\scrcpy\adb.exe install -r app\build\outputs\apk\release\app-release.apk
```

Celulares Samsung encerram o app para liberar memória quando a câmera abre. Por isso a
tela atual é salva e a foto do QR vai sempre para o mesmo arquivo. Para testar esse
caso, abra a câmera pelo app e rode `C:\scrcpy\adb.exe shell am kill br.divisorcontas`
antes de tirar a foto: ao voltar, o app deve estar na tela de nova compra.
