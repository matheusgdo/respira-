# Roteiro de estudo do Respira

A pasta principal é `app/src/main/java/br/respira/lembrete`. Comece com as classes pequenas e depois abra a interface.

## 1. Preveja o próximo aviso

Leia o construtor de `Plan`. Identifique o horário inicial, o intervalo, a confirmação e o último aviso enviado. Monte um teste de mesa para início às 8h, intervalo de 60 minutos, toque em adiar às 8h55 e confirmação às 9h12.

| Hora | Evento | Próximo resultado |
| --- | --- | --- |
| 07h59 | App aberto | Primeiro aviso às 8h |
| 08h00 | Alarme | Aguardar até 9h |
| 08h55 | Adiar | Avisar às 9h10 |
| 09h10 | Alarme | Aguardar até 10h10 |
| 09h12 | Confirmar | Encerrar os avisos de uso de hoje |

O agendamento interno da meia-noite serve para atualizar a data. Não confunda essa mudança com um novo aviso.

Teste a classe com um JDK, mesmo sem o Android Studio. Na raiz do projeto, crie a pasta `out` e execute estes comandos.

```sh
javac -encoding UTF-8 -d out app/src/main/java/br/respira/lembrete/Plan.java test/PlanTest.java
java -cp out br.respira.lembrete.PlanTest
```

## 2. Siga um toque no botão

Procure o método `Engine.confirm`. Repare na diferença entre retornar um booleano, salvar uma informação e exibir uma mensagem. Por que dois toques rápidos não criam duas linhas no histórico?

- `Main` é a tela. `Alarm` recebe alarmes e ações vindas da notificação.
- `Widget` monta o conteúdo da tela inicial. `Compact` herda o comportamento para a segunda opção de tamanho.
- `Engine` consulta o plano, atualiza os registros, agenda o próximo alarme e sincroniza as duas apresentações do widget.
- `History` agrupa os dados por dia. A classe interna `Month` calcula as estatísticas do mês selecionado.
- `Inhaler` representa uma bombinha. Compare `confirm` e `record` e observe como os dois usam `debit`. Teste em papel um saldo inicial de 20, duas confirmações iguais no mesmo dia e um toque em desfazer. Depois introduza um ajuste manual e compare o resultado.
- `Extras` cuida dos novos campos de backup. Por que o identificador do evento é importante ao importar o mesmo arquivo duas vezes?
- `Supply` acompanha o estoque e a validade. `Palette` reúne as cores e a seleção de tema.
- `Archive` valida e combina backups. `Report` produz o relatório em PDF.

## 3. Faça uma alteração pequena

Acrescente uma quinta cor em `Palette`, crie os dois fundos do widget em `res/drawable` e ligue-os aos vetores em `Widget`. Atualize a faixa de valores aceita pelo backup em `Archive`. Teste a restauração dessa nova cor e confira os dois widgets.

## 4. Documente uma mudança de verdade

Registre o problema, a hipótese, o que mudou e como verificou o resultado. Use capturas com dados inventados.
