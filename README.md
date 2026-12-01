# Lembrete de Medicamentos: parte B + parte C juntas (teste)

Projeto de teste com a **parte B** (alarmes e notificações) e a **parte C** (ecrãs Hoje, Mais, Histórico e Compras) a funcionar juntas. O que falta é a **parte A**: no lugar da base de dados está uma versão de mentira (`data/FirestoreRepository.java`).

Java, API 29. Só leva uma biblioteca de fora, o Material (para a `BottomNavigationView`, como diz o plano).

## O que está feito

| Ecrã | Onde está | Estado |
|---|---|---|
| 05 Hoje (a toma de agora, as que faltam, a semana, ligar ao cuidador) | `ui/hoje` | Feito |
| 07 Mais (histórico, compras, cuidador, tamanho da letra) | `ui/mais/MaisActivity` | Feito |
| 15 Histórico (score, dias, esquecimentos, PDF, resumo) | `ui/mais/HistoricoActivity` + `analise` | Feito |
| 16 Compras (stock, WhatsApp e SMS) | `ui/mais/ComprasActivity` | Feito |
| 12, 13 e 14 (avisos, alarme, registado) e os alarmes todos | `alarmes` | Feito |
| Navegação com 3 separadores | `ui/BarraNavegacao` | Feito |
| 06 Medicamentos | `ui/medicamentos` | **Provisório: é da Pessoa A** |

Ficou de fora, por não estar no plano ou ter sido retirado: leitura por voz, foto da caixa, código de barras, "Mais tarde" no cartão do Hoje e o interruptor de voz no ecrã 07.

## Como experimentar

1. Android Studio → **File → Open** → esta pasta. Emulador com Android 13 ou superior → **Run**.
2. Abre o separador **Mais**, desce e carrega em **Painel de teste** → **Permitir notificações e SMS** e, se aparecer, **Permitir alarmes exatos**.
3. **Carregar dados de exemplo**: 4 medicamentos, 7 dias de histórico e os alarmes marcados a sério. Ou **Toma daqui a 2 minutos** (e **21 min**, com os pré-avisos).
4. **Abrir a app (Hoje)**. Quando um alarme toca, o ecrã Hoje, o Histórico e as Compras atualizam-se com o "Já tomei" (do cartão, da notificação ou do ecrã 13).
5. **Apagar tudo** limpa os dados e os alarmes.

Para não esperar: no emulador, desligar a hora automática e avançar o relógio.

## Provisório (a Pessoa A troca)

- `data/Medicamento.java`, `data/Toma.java` e `data/FirestoreRepository.java`: os campos e os métodos do plano, com os dados no telemóvel. A `App.java` só existe por causa deste repositório.
- `ui/medicamentos/MedicamentosActivity.java`: o ecrã 06 a sério é da Pessoa A.
- `alarmes/Dados.java`: as chamadas da parte B ao repositório (a troca é aqui).
- **Só para testes, não copiar:** `TesteActivity`, `activity_teste.xml` e a linha "Painel de teste" do ecrã 07 (`btnPainelTeste`).

## Para juntar ao projeto do grupo

1. **Parte B:** ver o README do ramo `b-alarmes` (pasta `alarmes`, layouts, textos, tema, 6 desenhos e linhas do manifesto).
2. **Parte C:** copiar `ui/hoje`, `ui/mais`, `ui/BarraNavegacao.java`, `analise`, `util`, os layouts `activity_hoje`, `hoje_*`, `item_*`, `activity_mais`, `activity_historico`, `historico_cabecalho`, `activity_compras`, `compras_*`, o menu, as cores, os `ic_*`, `dia_*` e `pilula_*`, e os ficheiros `strings_c.xml` e `themes_c.xml`.
3. No `AndroidManifest.xml` (**avisar o grupo antes**): as 4 activities da parte C e `.ui.hoje.MainActivity` como ecrã inicial.
4. O ecrã 07 guarda em `prefs_lembrete` o `cuidadorNome`, o `cuidadorTelefone` e o `tamanhoLetra` ("A", "A+" ou "A++"). O `Letra.aplicar` põe a letra escolhida em cada ecrã.
5. Pôr o `Material` nas dependências (`libs.material`).

## Pessoa A: o que tem de ter

- Os métodos do plano com os mesmos nomes: `obterMedicamentos`, `ouvirTomasDoDia`, `obterTomasEntre`, `confirmarToma`, `criarToma`, `marcarToma`, `atualizarStock`. Se as assinaturas forem outras, ajustar só nas chamadas (`Dados`, `MainActivity`, `HistoricoActivity`, `ComprasActivity`, `MaisActivity`).
- **Método novo, não está no plano:** `desfazerToma(tomaId, medId, estado)`, para o "Enganei-me".
- `confirmarToma` deve descontar o stock (o ecrã Hoje e a notificação usam o mesmo método).

## Limitações

- Testado só no emulador (Android 17). Falta um telemóvel real.
- O PDF é guardado nas Transferências (`MediaStore`) e oferecido para enviar; não foi aberto num leitor de PDF.
- O envio por WhatsApp só foi visto no caminho sem WhatsApp instalado (abre o seletor de apps).
