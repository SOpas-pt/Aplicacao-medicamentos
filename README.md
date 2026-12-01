# Lembrete de Medicamentos: Parte B (alarmes e notificações)

Projeto de teste da **Pessoa B**. Tem tudo o que é da parte B no pacote `pt.ubi.pdm.lembrete.alarmes`, a funcionar sozinho, com uma base de dados de mentira (`Dados.java`). Java, API 29, sem bibliotecas de fora.

Quando o projeto do grupo existir, copia-se a parte B para lá (ver "Como juntar").

## O que está feito

| Tarefa do plano (Pessoa B) | Estado |
|---|---|
| Canal de notificações e permissão (Android 13+) | Feito. O pedido está no painel de teste; o ecrã 04 (Pessoa A) tem de o fazer |
| `AlarmScheduler`: marcar a próxima toma de cada horário | Feito |
| Avisos 20, 10 e 5 minutos antes e alarme à hora | Feito |
| Botões "Já tomei" e "Mais tarde (10 min)" | Feito |
| Ao confirmar: registar a toma e cancelar os avisos | Feito (a base de dados é provisória) |
| Atraso de 5 em 5 min; aos 45 min SMS ao cuidador e toma ESQUECIDA | Feito |
| Marcar a toma seguinte (cadeia) | Feito |
| `BootReceiver`: voltar a marcar tudo depois de reiniciar | Feito |
| Ecrã 13 (alarme em ecrã inteiro) e ecrã 14 (registado, "Enganei-me") | Feito, com o aspeto do wireframe |

**Falta:** ligar à base de dados real (Pessoa A), testar num telemóvel real e escrever a secção do relatório.

Ficou de fora do wireframe: foto da caixa, código de barras, "Ouvir outra vez" (voz) e "Próximo medicamento".

## Como experimentar

1. Android Studio → **File → Open** → esta pasta. Esperar pelo Gradle.
2. Emulador com Android 13 ou superior (testado no Android 17) → **Run**.
3. **Permitir notificações e SMS** e, se aparecer, **Permitir alarmes exatos**.
4. Escrever um número no campo (é o do cuidador, para onde vai o SMS; no emulador serve qualquer um).
5. **Toma daqui a 2 minutos** e esperar. Aparece a notificação e, com o ecrã bloqueado, o ecrã 13.
6. **Já tomei** → ecrã 14. **Toma daqui a 21 min** mostra os avisos antes da hora.
7. **Apagar tudo** limpa os medicamentos de teste. Logcat: filtro `Alarmes` ou `Dados`.

Para não esperar 45 minutos: no emulador, desligar a hora automática e avançar o relógio.

## Como juntar ao projeto do grupo

1. Copiar `app/src/main/java/pt/ubi/pdm/lembrete/alarmes/` (a pasta toda).
2. Copiar `res/layout/activity_alarme.xml`, `res/layout/activity_toma_registada.xml`, `res/values/strings_alarmes.xml`, `res/values/themes_alarmes.xml` e os 6 ficheiros `res/drawable/alarme_*.xml`.
3. No `AndroidManifest.xml` (**avisar o grupo antes**): as linhas marcadas "PARTE B" (5 permissões, `uses-feature` do telefone, 2 activities, 3 receivers).
4. **Não copiar:** `TesteActivity`, `activity_teste.xml` e `data/Medicamento.java` (usa-se a da Pessoa A).
5. Em `Dados.java` (único ficheiro que fala com a base de dados), trocar os `Log.i` pelas chamadas ao `FirestoreRepository`, e apagar o que diz "só para o ecrã de teste".

## O que cada pessoa tem de fazer

**Pessoa A**
- `Dados.java`: `criarToma` (pode correr várias vezes para a mesma toma sem mudar o estado), `confirmarToma` (descontar o stock aqui), `marcarToma(tomaId, "ATRASADA" | "ESQUECIDA")`, `obterMedicamentos`.
- **Método novo, não está no plano:** `desfazerToma(tomaId, medId, estado)`, para o "Enganei-me": repor `horaConfirmada = null` e `desvioMin`, pôr o estado e devolver o stock.
- Ecrãs 10 e 11: `AlarmScheduler.agendarMedicamento(this, med)` ao gravar, alterar ou pausar; `AlarmScheduler.cancelarMedicamento(this, med.id)` ao apagar. Se mudar um horário, apagar também a toma antiga da base de dados.
- A classe `Medicamento` tem de ter: `id`, `nome`, `dosagem`, `formato`, `quantidadePorToma`, `instrucao`, `horarios` (lista de "HH:mm") e `ativo`. Se os nomes forem outros, ajustar só em `AlarmScheduler` e `Dados`.
- Ecrã 04: pedir `POST_NOTIFICATIONS`, `SEND_SMS` e a permissão dos alarmes exatos (o código está em `TesteActivity`).

**Pessoa C**
- Ecrã 05, "Já tomei": `repo.confirmarToma(...)` e `AlarmScheduler.cancelarAvisos(this, tomaId)`.
- Ecrã 07: guardar em `prefs_lembrete` o `nome` e o `cuidadorTelefone` (o SMS usa-os). O `vozLigada` já não é preciso.
- A `MainActivity` (Hoje) é a que as notificações abrem.

**Mudança face ao plano:** `agendarMedicamento`, `cancelarMedicamento` e `cancelarAvisos` levam o `Context` como primeiro argumento.

## Decisões e limitações

- Todos os alarmes usam `setAlarmClock` e não `setExactAndAllowWhileIdle`: em repouso, este só toca uma vez de 9 em 9 minutos e os nossos avisos estão a 5 minutos uns dos outros. Aparece um ícone de despertador na barra de cima.
- Sem a permissão dos alarmes exatos, a app usa alarmes aproximados (podem atrasar-se). Se a pessoa retirar a permissão, o Android apaga os alarmes.
- Uma toma que já passou da hora (menos de 45 min) perde-se se o telemóvel reiniciar ou se o medicamento for alterado nesse momento.
- O SMS vai sem acentos: com acentos, deu erro no Android 17. Precisa de `SEND_SMS`; em Android 15 ou superior, uma app instalada por APK pode ter essa permissão bloqueada. Só um telemóvel real confirma.
- Cada toma marca 13 alarmes e o Android aceita 500 por app (cerca de 38 horários).
- Testado só no emulador. Falta testar num telemóvel real: ecrã bloqueado, reiniciado, sem internet.
