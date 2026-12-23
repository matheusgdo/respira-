# Respira 2.1 · Estoque por bombinha

A versão 2.1 separa a rotina diária dos usos eventuais. Cada bombinha tem saldo, limite de estoque e validade próprios. A confirmação diária desconta a quantidade configurada uma única vez por dia.

**Java · Android 8.0 ou superior · Uso offline**

<p align="center">
  <img src="docs/hoje.png" width="30%" alt="Calendário e próximo aviso">
  <img src="docs/estoque.png" width="30%" alt="Bombinhas diária e eventual">
  <img src="docs/escuro.png" width="30%" alt="Confirmação em tema escuro">
</p>

*Telas de demonstração com dados fictícios em Android simulado.*

## Novidades em relação à 2.0

| Ação | Efeito no histórico e no estoque |
| --- | --- |
| Confirmar pelo app, widget ou notificação | Registra a rotina diária e desconta os jatos configurados quando há saldo informado. |
| Confirmar outra vez no mesmo dia | Mantém o primeiro registro e o saldo. |
| Registrar uso eventual | Cria uma entrada com hora e quantidade. Só altera o saldo do cadastro escolhido. |
| Desfazer um registro | Devolve o desconto aplicado, respeitando correções manuais posteriores. |

Em **Bombinhas**, edite os cadastros de exemplo, informe o saldo e a validade e confira os alertas. As faixas de validade são 30, 14, 7 e 1 dia, a data de vencimento e o período posterior. Os alertas de estoque e validade podem continuar ativos com a rotina diária pausada.

**Exemplo de teste** — Configure um saldo fictício de 20 e uma baixa de 2 por confirmação. Confirme pelo app e depois pelo widget. O saldo continua em 18. Desfaça a confirmação sem ajustes intermediários e verifique se o saldo volta a 20.

## Como o código evita descontos duplicados

[Engine.java](app/src/main/java/br/respira/lembrete/Engine.java) verifica se [Plan.java](app/src/main/java/br/respira/lembrete/Plan.java) aceita a confirmação daquela data. Só então [Inhaler.java](app/src/main/java/br/respira/lembrete/Inhaler.java) salva o registro e desconta o saldo disponível. Cada uso eventual recebe um identificador próprio. [History.java](app/src/main/java/br/respira/lembrete/History.java) mantém esses eventos fora das estatísticas diárias.

## Migração e relatórios

Antes de atualizar, salve um backup em **Dados → Criar backup em JSON**. A migração mantém as confirmações antigas sem descontar jatos retroativamente. Os relatórios PDF e CSV distinguem registros diários e eventuais. [Archive.java](app/src/main/java/br/respira/lembrete/Archive.java) e [Extras.java](app/src/main/java/br/respira/lembrete/Extras.java) leem os backups 2.0 e 2.1. Confira os saldos e os ajustes depois da restauração.

[Guia de uso](docs/USO.md) · [Roteiro de estudo](docs/ESTUDO.md) · [Diário da versão](docs/DIARIO.md)

## Compilar e testar

Abra no Android Studio a pasta desta versão, que contém [settings.gradle](settings.gradle). Use JDK 17 ou 21 e Android SDK 36. O projeto inclui o Gradle Wrapper 8.13 e usa o Android Gradle Plugin 8.11.1. A primeira sincronização precisa de internet.

No PowerShell, execute os comandos nesta pasta.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

No Linux ou macOS, use `sh gradlew` no lugar de `.\gradlew.bat`. O APK de desenvolvimento é gerado em `app/build/outputs/apk/debug/`.

Para testar somente o cálculo de horários, basta um JDK. Crie a pasta `out` se ela ainda não existir e execute os dois comandos abaixo.

```sh
javac -encoding UTF-8 -d out app/src/main/java/br/respira/lembrete/Plan.java test/PlanTest.java
java -cp out br.respira.lembrete.PlanTest
```

Veja os [testes de horário](test/PlanTest.java) e os [testes Android com Robolectric](app/src/test/java/br/respira/lembrete/AndroidTest.java).

O build de desenvolvimento usa o sufixo de pacote `.dev` e dados separados da distribuição. As versões 2.0 e 2.1 de desenvolvimento compartilham esse pacote. Os APKs e a chave de distribuição ficam fora do projeto.

## Privacidade e limites

O aplicativo guarda os dados localmente e não solicita acesso à internet. O Android pode atrasar avisos por restrições de bateria. O horário salvo corresponde ao toque de confirmação. O app não detecta o uso real nem determina doses. Relatórios e backups exportados ficam sem senha e devem ser mantidos fora do repositório.

Projeto de estudo desenvolvido com auxílio de IA.
