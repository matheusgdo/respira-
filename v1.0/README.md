# Respira 1.0 · Lembretes diários

O Respira repete um aviso até que a pessoa confirme o uso diário da bombinha. A confirmação pode ser feita pelo widget ou pela notificação, mesmo com a tela do aplicativo fechada.

**Java · Android 8.0 ou superior · Uso offline**

<p align="center">
  <img src="docs/inicio.png" width="30%" alt="Ativação dos lembretes">
  <img src="docs/hoje.png" width="30%" alt="Aviso pendente">
  <img src="docs/confirmado.png" width="30%" alt="Confirmação registrada">
</p>

*Telas de demonstração com dados fictícios em Android simulado.*

## Como funciona

1. Toque em **Ativar lembretes**, permita as notificações e escolha o primeiro horário.
2. Selecione o intervalo de 15, 30, 60 ou 120 minutos. Por padrão, os avisos começam às 8h e se repetem a cada hora até as 23h.
3. Confirme em **Já usei hoje** pelo app, pela notificação ou pelo widget. Descartar a notificação mantém os próximos avisos.
4. Em caso de toque acidental, **Desfazer confirmação** retoma os lembretes do dia. Só a última confirmação fica salva. Desfazer não recupera um registro anterior.

**Exemplo de teste** — Com o primeiro aviso às 8h, intervalo de uma hora e confirmação às 8h20, o aviso das 9h é cancelado. À meia-noite, o app inicia um novo dia no fuso do aparelho.

## Caminho da confirmação

[Main.java](app/src/main/java/br/respira/lembrete/Main.java) e [Widget.java](app/src/main/java/br/respira/lembrete/Widget.java) mostram o estado atual. [Alarm.java](app/src/main/java/br/respira/lembrete/Alarm.java) recebe ações da notificação e eventos do sistema. [Engine.java](app/src/main/java/br/respira/lembrete/Engine.java) consulta [Plan.java](app/src/main/java/br/respira/lembrete/Plan.java), grava a confirmação em `SharedPreferences` e atualiza os avisos.

O botão **Testar notificação** permite conferir a permissão sem alterar o registro. O [guia de uso](docs/USO.md) explica como configurar o widget e verificar os avisos.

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

A versão 1.0 usa o mesmo identificador de pacote em debug e em distribuição. Para testar sem interferir em uma instalação existente, use um emulador. O Gradle Wrapper foi acrescentado a esta cópia para uniformizar a compilação das três versões.

## Privacidade e limites

O aplicativo guarda os dados localmente e não solicita acesso à internet. O Android pode atrasar avisos por restrições de bateria. O horário salvo corresponde ao toque de confirmação. O app não detecta o uso real nem determina doses.

Projeto de estudo desenvolvido com auxílio de IA.
