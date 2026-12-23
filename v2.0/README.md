# Respira 2.0 · Histórico e calendário

A versão 2.0 transforma a última confirmação em um histórico por data. O calendário mostra quais dias têm registro e permite consultar o horário de cada confirmação.

**Java · Android 8.0 ou superior · Uso offline**

<p align="center">
  <img src="docs/hoje.png" width="30%" alt="Calendário mensal">
  <img src="docs/escuro.png" width="30%" alt="Confirmação no tema escuro">
  <img src="docs/estoque.png" width="30%" alt="Contador manual">
</p>

*Telas de demonstração com dados fictícios em Android simulado.*

## Novidades em relação à 1.0

- **Hoje** mostra o percentual mensal, a média dos horários e a sequência de dias com confirmação. A migração aproveita a última confirmação disponível na 1.0.
- **Bombinha** reúne nome, saldo e validade de um cadastro. O estoque é manual e permanece igual depois de uma confirmação.
- **Ajustes** permite escolher tema, cor, mensagem e dois tamanhos de widget. O intervalo vai de 15 a 720 minutos. A notificação permite adiar o aviso em 15 minutos dentro do mesmo dia.
- **Dados** exporta relatórios em PDF ou CSV e permite criar ou restaurar um backup JSON.

**Exemplo de teste** — Com intervalo de uma hora, adie às 8h55. O próximo aviso passa para 9h10. Se houver confirmação às 9h12, o aviso das 10h10 fica cancelado e o saldo permanece igual.

## Como o histórico funciona

[Plan.java](app/src/main/java/br/respira/lembrete/Plan.java) calcula o próximo aviso. [Engine.java](app/src/main/java/br/respira/lembrete/Engine.java) registra a confirmação com a data local. [History.java](app/src/main/java/br/respira/lembrete/History.java) organiza as datas e calcula as estatísticas. Dias passados sem registro entram no cálculo mensal a partir do início do acompanhamento, mesmo com os avisos pausados.

[Supply.java](app/src/main/java/br/respira/lembrete/Supply.java) verifica o saldo e a validade. [Archive.java](app/src/main/java/br/respira/lembrete/Archive.java) valida o backup e combina os históricos. Quando uma data já existe, o registro local prevalece. A restauração substitui o cadastro, o saldo e os ajustes.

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
