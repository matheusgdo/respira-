# Respira

Aplicativo Android em Java para lembrar o uso diário de uma bombinha. A confirmação pode vir da tela do app, de uma notificação ou de um widget. Depois do primeiro registro do dia, os avisos da rotina param até o dia seguinte.

**Android 8.0+ · Java · Armazenamento local · Sem conta ou conexão obrigatória**

| [1.0 · Lembrete diário](v1.0/) | [2.0 · Calendário](v2.0/) | [2.1 · Várias bombinhas](v2.1/) |
| :---: | :---: | :---: |
| <img src="v1.0/docs/hoje.png" width="245" alt="Lembrete diário e horários na versão 1.0"> | <img src="v2.0/docs/hoje.png" width="245" alt="Calendário mensal na versão 2.0"> | <img src="v2.1/docs/estoque.png" width="245" alt="Saldos individuais na versão 2.1"> |

*Telas de demonstração com dados fictícios em Android simulado.*

## O que mudou

| Recurso | [v1.0](v1.0/README.md) | [v2.0](v2.0/README.md) | [v2.1](v2.1/README.md) |
| --- | --- | --- | --- |
| Registro | Última confirmação | Histórico por dia | Histórico diário e eventos avulsos |
| Intervalo entre avisos | 15, 30, 60 ou 120 min | De 15 a 720 min e adiamento | De 15 a 720 min e adiamento |
| Tela inicial | Um widget | Dois tamanhos de widget | Dois tamanhos de widget |
| Estoque | — | Ajuste manual | Desconto por registro e ajuste manual |
| Validade | — | Um cadastro | Alertas por cadastro e faixa de prazo |
| Dados | Preferências locais | PDF, CSV e backup JSON | Relatórios com quantidades e leitura de backups 2.0 |

## Como executar

Cada pasta é um projeto Android independente. Para experimentar a versão mais recente, abra **[v2.1](v2.1/)** no Android Studio. A pasta correta contém `settings.gradle`. Selecione o JDK 17 ou 21, instale o Android SDK 36, aguarde a sincronização e clique em **Run** com um emulador ou aparelho conectado.

Para compilar e rodar os testes Android no PowerShell, comece na raiz deste repositório.

```powershell
cd v2.1
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
```

No Linux e no macOS, entre na mesma pasta e execute `sh gradlew :app:assembleDebug :app:testDebugUnitTest`. A primeira sincronização baixa as ferramentas e dependências. O APK de teste fica em `app/build/outputs/apk/debug/` dentro da versão escolhida.

Use um emulador para comparar versões. Os builds de desenvolvimento da 2.0 e da 2.1 compartilham o identificador com sufixo `.dev`. A 1.0 usa o identificador original também em debug.

## Por onde começar a ler o código

1. [Plan.java na 1.0](v1.0/app/src/main/java/br/respira/lembrete/Plan.java) calcula o próximo horário. A regra pode ser testada com Java puro.
2. [History.java na 2.0](v2.0/app/src/main/java/br/respira/lembrete/History.java) organiza as confirmações por data e calcula os números do calendário.
3. [Inhaler.java na 2.1](v2.1/app/src/main/java/br/respira/lembrete/Inhaler.java) representa cada bombinha e registra quanto foi descontado para permitir desfazer uma ação.

O [roteiro de estudo](v2.1/docs/ESTUDO.md) acompanha um lembrete desde o agendamento até a confirmação. O [diário de desenvolvimento](v2.1/docs/DIARIO.md) reúne as mudanças das três versões.

## Privacidade e limites

O Respira usa as preferências privadas do Android e não solicita permissão de internet. Os relatórios e backups exportados podem conter informações pessoais. Guarde-os em local privado. O Android pode atrasar alarmes por restrições de energia.

O app registra ações informadas pela pessoa. Os saldos são estimativas. Os intervalos configurados controlam a repetição dos avisos e não definem doses ou horários de tratamento.

Projeto de estudo de programação orientada a objetos e desenvolvimento Android, criado com auxílio de IA.
