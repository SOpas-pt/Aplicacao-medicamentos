# Lembrete de Medicamentos

App Android (Java, API 29+) que lembra a hora de cada medicamento, regista as tomas e avisa um cuidador
por SMS quando uma toma é esquecida. Mini-projeto coletivo de Programação de Dispositivos Móveis (UBI).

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

- O SMS e os alarmes com o ecrã bloqueado devem ser testados num telemóvel real com cartão SIM.
- Ficaram de fora: leitura por voz, foto da caixa, código de barras e painel remoto para o cuidador.
- O `TesteActivity` ("Painel de teste") existe só para demonstração e avaliação.
