# Lembrete de Medicamentos

App Android (Java, API 29+) que lembra a hora de cada medicamento, regista as tomas e avisa um cuidador
por SMS quando uma toma é esquecida.

**Mini-projeto coletivo de Programação de Dispositivos Móveis** · Universidade da Beira Interior, 2026/27
Docente: Professor Doutor Paulo André Pais Fazendeiro

### 📄 [Relatório (PDF)](relatorio/Relatorio_Lembrete_de_Medicamentos.pdf)

| | |
|---|---|
| Relatório em PDF | [`relatorio/Relatorio_Lembrete_de_Medicamentos.pdf`](relatorio/Relatorio_Lembrete_de_Medicamentos.pdf) |
| Fonte LaTeX | [`relatorio/main.tex`](relatorio/main.tex) · [projeto para o Overleaf](relatorio/relatorio_overleaf.zip) |
| Wireframes | [`relatorio/figuras/wireframe_completo.png`](relatorio/figuras/wireframe_completo.png) |
| Regras do Firestore | [`firestore.rules`](firestore.rules) |

### Grupo

| Aluno | Número | Parte |
|---|---|---|
| Gonçalo Marques | 52232 | A: dados, registo e medicamentos |
| Tomás Leal | 53733 | B: alarmes, notificações e SMS |
| José Rodrigues | 53590 | C: ecrã Hoje, histórico, PDF e compras |

## Funcionalidades

| Ecrã | Onde está | O que faz |
|---|---|---|
| Quem está a utilizar? | `ui/registo/PerfisActivity` | Vários perfis no mesmo telemóvel |
| 01–04 Primeira abertura | `ui/registo` | Eu tomo / cuido de alguém, dados, contacto do cuidador, permissões |
| 05 Hoje | `ui/hoje` | A toma de agora, as que faltam, a semana, ligar ao cuidador |
| 06 Medicamentos | `ui/medicamentos/MedicamentosActivity` | Lista com o stock de cada um |
| 08–10 Adicionar | `ui/medicamentos/AdicionarActivity` | Assistente de 3 passos |
| 11 Detalhe | `ui/medicamentos/DetalheActivity` | Caixa nova, pausar, apagar |
| 07 Mais | `ui/mais/MaisActivity` | Histórico, compras, cuidador, tamanho da letra, trocar de pessoa |
| 12–14 Avisos, alarme, toma registada | `alarmes` | −20/−10/−5 min, à hora, atraso de 5 em 5 min, SMS aos 45 min |
| 15 Histórico | `ui/mais/HistoricoActivity` + `analise` | Score, dias, esquecimentos, PDF, resumo |
| 16 Compras | `ui/mais/ComprasActivity` | Stock a acabar, envio por WhatsApp ou SMS |

## Como correr

1. Android Studio → **File → Open** → esta pasta.
2. Pôr o `google-services.json` do projeto Firebase em `app/` (não está no Git).
3. No Firebase: ativar **Authentication → Anónimo** e publicar as regras de [`firestore.rules`](firestore.rules).
4. **Run** num telemóvel ou emulador com Android 10 ou superior.

Para experimentar depressa: no primeiro ecrã, **Demonstração** → **Carregar dados de exemplo**
(4 medicamentos, 7 dias de histórico e os alarmes marcados a sério) ou **Toma daqui a 2 minutos**.

## Organização

```
pt.ubi.pdm.lembrete
├── data/        FirestoreRepository, Medicamento, Toma, Perfil, PrefsHelper   (dados)
├── alarmes/     AlarmScheduler, receivers, notificações, SMS, ecrãs 13 e 14    (lógica dos avisos)
├── analise/     ScoreCalculator, Stock, RelatorioPdf                           (lógica, Java puro)
├── ui/          registo, hoje, medicamentos, mais, BarraNavegacao              (interface)
└── util/        Letra (tamanho da letra), Texto (horas, datas, dose)
```

Testes unitários (`app/src/test`): `./gradlew testDebugUnitTest`.

## Limitações

- Testado só no emulador (Android 17, API 37), com o acordo do docente: o grupo não tem telemóvel Android.
  O SMS, os alarmes com o ecrã bloqueado, o reinício e o modo sem internet foram testados no emulador.
- Ficaram de fora: leitura por voz, foto da caixa, código de barras e painel remoto para o cuidador.
- O `TesteActivity` ("Painel de teste") existe só para demonstração e avaliação.
