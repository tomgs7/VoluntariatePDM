# TAREFAS — estado do projeto Voluntaria-te

Análise de 11/12/2026, feita a partir de todo o código, do `LEIA-ME.md` e do `firestore.rules`.
Não alterei código nenhum.

**Legenda:**
- **[ESSENCIAL]** é para fazer de certeza.
- **[SE DER TEMPO]** vale a pena, mas só depois do essencial.
- **[NÃO VALE A PENA]** custa muito para o que acrescenta ou não é possível no plano gratuito.

Os caminhos Java são relativos a `app/src/main/java/pt/ubi/voluntariate/`. Os layouts estão em
`app/src/main/res/layout/`.

**Resumo do estado:** a base está sólida. A arquitetura MVVM é limpa e o Firebase só é usado em
`data/`. As inscrições e as presenças usam transações, as escutas são removidas em `onCleared()` e
o binding é posto a `null` em `onDestroyView()`. Ao ler o código não encontrei crashes garantidos.
Os problemas reais são três:
- regras do Firestore permissivas em alguns pontos;
- estado perdido ao rodar o ecrã;
- falhas que acontecem sem o utilizador saber.

Faltam 4 funcionalidades que o próprio LEIA-ME promete. O maior buraco para a nota são os testes:
só existe o `ExampleUnitTest` do template (`2 + 2 == 4`).

---

## 1. Bugs e problemas (por gravidade)

### Gravidade alta

| # | Problema | Onde | Correção | Tempo |
|---|---|---|---|---|
| 1.1 | **Um utilizador pode dar a si próprio o selo "Instituição verificada", mudar de `tipo` ou começar com horas.** O `create` de `users` só verifica `souEu(uid)`. O `update` só bloqueia `horasConfirmadas` e `participacoes`, por isso deixa mexer em `verificada` e em `tipo`. | `firestore.rules:28` e `:31-34` | No `create`: exigir `verificada == false`, `horasConfirmadas == 0`, `participacoes == 0` e `tipo in ['voluntario','instituicao']`. No `update` do próprio: acrescentar `'verificada'` e `'tipo'` à lista de campos proibidos. | 0,5 h **[ESSENCIAL]** |
| 1.2 | **Uma inscrição pode ser criada com `presenca: 'confirmada'`, ou sem ocupar vaga.** O `create` de `signups` só verifica `souEu(uid)`. Quem chamar a API diretamente aparece na lista da instituição acima do número de vagas, ou com a presença já marcada. | `firestore.rules:61` | Exigir `request.resource.data.presenca == 'pendente' && request.resource.data.horas == 0`. Opcional: `getAfter()` à necessidade para confirmar que o uid ficou em `inscritosUids`. | 0,5–1 h **[ESSENCIAL]** |
| 1.3 | **Um toque errado em "Veio" ou "Faltou" não se desfaz.** Os botões não pedem confirmação. A transação recusa uma 2.ª marcação, por isso uma falta marcada por engano nunca mais pode virar presença, e vice-versa. | `ui/common/SignupAdapter.java:65-66`, `data/NeedRepository.java:152-183` | Mais simples: um diálogo de confirmação, sobretudo no "Faltou". Melhor: um Snackbar com "Desfazer" que só envia a escrita ao fim de 4 s. | 1 h **[ESSENCIAL]** |

### Gravidade média

| # | Problema | Onde | Correção | Tempo |
|---|---|---|---|---|
| 1.4 | **Publicar perde o dia, as horas e as vagas ao rodar o ecrã.** Está registado no LEIA-ME. Pior ainda: se o ecrã rodar com o seletor de data ou de hora aberto, o seletor volta a aparecer, mas sem o listener. O utilizador escolhe e não acontece nada. | `ui/institution/PublishFragment.java:37-39` (estado em campos), `:103` e `:122` (listeners perdidos) | Passar o estado para um `PublishViewModel` ou para o `onSaveInstanceState`. Em `onViewCreated`, voltar a ligar os listeners com `getChildFragmentManager().findFragmentByTag("data"/"hora")`. | 1,5–2 h **[ESSENCIAL]** |
| 1.5 | **Os avisos aos voluntários falham sem ninguém saber, e a app diz "Avisámos" na mesma.** `batch.commit()` e o `get()` dos voluntários não têm `addOnFailureListener`. A mensagem de sucesso aparece antes de se saber se os avisos foram escritos. | `data/NotificationRepository.java:77` e `:81-97`, `ui/institution/InstitutionViewModel.java:95` | Acrescentar um listener de falha que, no mínimo, registe o erro em `Log.w`. Trocar a mensagem para "Publicado!" ou só dizer "Avisámos N voluntários" quando o commit terminar. | 1 h **[ESSENCIAL]** |
| 1.6 | **Os avisos a mais de 450 pessoas são cortados sem nenhum aviso.** | `data/NotificationRepository.java:66` | Dividir em vários batches. Para o projeto chega deixar um comentário. | 0,5 h [SE DER TEMPO] |
| 1.7 | **O detalhe fica em branco para sempre se a necessidade não existir** (link de um aviso antigo) **ou se não houver `uid`.** `listenNeed` ignora `!doc.exists()` e o ecrã não tem indicador de carregamento. | `data/NeedRepository.java:71`, `ui/detail/NeedDetailViewModel.java:38`, `ui/detail/NeedDetailActivity.java:62` | Chamar `l.onError("Esta ação já não existe.")` quando o documento não existir. Mostrar um ProgressBar até chegar a 1.ª resposta. | 1 h **[ESSENCIAL]** |

### Gravidade baixa

| # | Problema | Onde | Correção | Tempo |
|---|---|---|---|---|
| 1.8 | **Os erros e o carregamento em "As minhas inscrições" não aparecem.** O `erro` nunca é observado e não há ProgressBar. Sem rede, aparece "Ainda não tens inscrições", o que é falso. | `ui/volunteer/MySignupsViewModel.java:23,47`, `ui/volunteer/MySignupsFragment.java:69-70` | Observar o `erro`, mostrar um Snackbar e um ProgressBar até à 1.ª resposta. | 0,5 h **[ESSENCIAL]** |
| 1.9 | **As causas escolhidas perdem-se ao rodar o ecrã no Registo.** O mesmo acontece no Perfil às alterações ainda não guardadas: os chips são criados sem id, por isso o Android não guarda o estado deles. | `ui/auth/RegisterActivity.java:39-44`, `ui/volunteer/ProfileFragment.java:47-52` e `:33` | Dar ids fixos aos chips, guardar a lista no `onSaveInstanceState` ou guardá-la no ViewModel. | 1 h [SE DER TEMPO] |
| 1.10 | **As listas não se atualizam com o passar do tempo.** O `listenUpcoming` fixa `Timestamp.now()` quando a escuta começa, e textos como "Faltam 2 h" só mudam quando chega um snapshot novo. | `data/NeedRepository.java:49`, `ui/common/NeedAdapter.java:86` | Em `onResume`, chamar `adapter.notifyDataSetChanged()`. Opcional: um `Handler` que faça o mesmo a cada minuto. | 0,5 h [SE DER TEMPO] |
| 1.11 | **A lista de avisos não tem limite.** Lê sempre todos os avisos desde sempre, e as regras proíbem apagá-los. | `data/NotificationRepository.java:39` | Usar `.limit(50)`. Isto obriga a `orderBy("criadaEm")`, que juntamente com o `whereEqualTo` exige um índice composto (a consola dá o link). Alternativa: filtrar na app os avisos dos últimos 30 dias. | 0,5 h [SE DER TEMPO] |
| 1.12 | `markRead`/`markAllRead` não tratam erros. | `data/NotificationRepository.java:99-112` | Acrescentar `addOnFailureListener` com `Log.w`. | 0,25 h [SE DER TEMPO] |
| 1.13 | Quando o `Erros.traduzir` não conhece o erro, devolve a mensagem em inglês do Firebase. | `data/Erros.java:50` | Devolver "Ocorreu um erro. Tenta outra vez." e registar o original em `Log`. | 0,25 h [SE DER TEMPO] |
| 1.14 | Não é possível publicar ações que passem da meia-noite (por exemplo 22h–2h): "A hora de fim tem de ser depois da hora de início". | `ui/institution/PublishFragment.java:164-169` | Se o fim for antes do início, somar 1 dia ao fim. | 0,5 h [SE DER TEMPO] |
| 1.15 | O diálogo de cancelar uma necessidade perde o texto ao rodar o ecrã, e o log mostra `WindowLeaked`. | `ui/institution/SignupsActivity.java:119-135` | Usar um `DialogFragment`. Não é prioritário. | [NÃO VALE A PENA] |
| 1.16 | "Taxa de vagas cheias" também conta ações futuras, que ainda podem encher. | `ui/institution/InstitutionViewModel.java:138-146` | Contar só as que já terminaram. | 0,25 h [SE DER TEMPO] |
| 1.17 | O LEIA-ME diz que os marcos são "1.ª ação, 5 h, 10 h, 25 h". O código usa `{5, 10, 25, 50, 100}`. | `ui/volunteer/ProfileFragment.java:28-29`, `LEIA-ME.md` secção 5 | Alinhar o texto com o código. | 5 min **[ESSENCIAL]** |
| 1.18 | **Para quem implementar "Editar":** `Need.equals()` não compara `local`, `descricao`, `categoria` nem `motivoCancelamento`. Depois de uma edição, o DiffUtil pode não redesenhar a linha. | `model/Need.java:88-96` | Acrescentar esses campos ao `equals`. | 10 min (faz parte da 2.2) |

**Limitações das regras já conhecidas e que podem ficar como estão** (estão no LEIA-ME e precisam de
Cloud Functions):
- qualquer utilizador autenticado pode somar horas a outro;
- um voluntário pode mexer em `inscritosUids`;
- qualquer utilizador autenticado pode criar avisos;
- a criação de necessidades não verifica `tipo == 'instituicao'`.

Este último ponto **dá para fechar** com
`get(/databases/$(database)/documents/users/$(request.auth.uid)).data.tipo == 'instituicao'`,
mas só faz sentido depois de corrigir a 1.1. Leva 15 min. **[ESSENCIAL]**

---

## 2. Funcionalidades em falta

### Funcionalidades que o LEIA-ME marca como "Por fazer"

| # | Funcionalidade | O que é | Ficheiros | Dificuldade | Horas | Prioridade |
|---|---|---|---|---|---|---|
| 2.1 | **Certificado de horas em PDF** | Um botão no Perfil gera um PDF com o nome, o total de horas e a lista de ações confirmadas, usando `android.graphics.pdf.PdfDocument`. Depois é partilhado com `Intent.ACTION_SEND` através de um `FileProvider`. Para as ações confirmadas: `listenMySignups` + `get()` de `signups/{uid}` de cada uma, onde `presenca == 'confirmada'`. | novo `util/CertificadoPdf.java`, `ui/volunteer/ProfileFragment.java` + `ProfileViewModel.java`, `fragment_profile.xml`, `AndroidManifest.xml` (provider), novo `res/xml/file_paths.xml` | Média | 4–6 | **[ESSENCIAL]**: usa uma API do Android, demonstra-se bem e é útil para o voluntário |
| 2.2 | **Editar necessidade** | A instituição muda o título, a descrição, o local e as horas, e aumenta as vagas, mas nunca para menos do que `inscritos`. Os inscritos recebem um aviso "A ação mudou". Reutiliza o formulário Publicar com um argumento `needId`. | `ui/institution/PublishFragment.java` (ou um novo `EditNeedActivity`), `data/NeedRepository.java` (novo `update`), `SignupsActivity.java` (botão), `model/Need.java` (equals) | Média | 4–5 | **[ESSENCIAL]** |
| 2.3 | **Repetir necessidade** | O botão "Repetir" abre o Publicar já preenchido com uma cópia, e só falta escolher o dia. | `SignupsActivity.java`, `PublishFragment.java` (aceitar argumentos) | Fácil | 1,5–2 | **[ESSENCIAL]**: quase de borla depois da 2.2 |
| 2.4 | **Lista de espera** (versão simples) | Numa ação esgotada, o botão passa a "Avisa-me se abrir vaga" e guarda o uid num array `espera` da necessidade. Quando alguém cancela, `cancelSignup` avisa quem está em `espera`, e o primeiro a tocar fica com a vaga. **Não** tentar passar a pessoa para inscrita automaticamente: as regras não deixam criar o `signup` de outra pessoa. | `ui/detail/NeedDetailActivity.java` + `ViewModel`, `data/NeedRepository.java` (ou um novo `data/EsperaRepository.java`), `model/Need.java` (campo `espera`), `firestore.rules` (permitir `soMudou(['espera'])` só com o próprio uid) | Média | 4–5 | [SE DER TEMPO] |
| 2.5 | **Mensagens da ação** (chat) | A subcoleção `needs/{id}/mensagens` é lida em tempo real pelos inscritos e pela instituição. Leva um RecyclerView e uma caixa de texto. | novo `ui/chat/ChatActivity.java` + `ChatViewModel.java` + `MensagemAdapter.java`, novo `data/MensagemRepository.java`, novo `model/Mensagem.java`, `activity_chat.xml`, `item_mensagem.xml`, `firestore.rules` | Média | 6–8 | [SE DER TEMPO]: impressiona, mas é a mais longa |

### Funcionalidades que fazem sentido numa app destas

| # | Funcionalidade | O que é | Ficheiros | Dificuldade | Horas | Prioridade |
|---|---|---|---|---|---|---|
| 2.6 | **Alertas fora do sino (notificações do sistema)** | O enunciado diz que "os voluntários recebem alertas", mas hoje só há o sino dentro da app. **(a)** Com a app aberta, um aviso novo no listener mostra uma notificação local (`NotificationCompat`, canal e permissão `POST_NOTIFICATIONS`). **(b)** Com a app fechada, um `WorkManager` periódico (15 min) faz `get()` aos avisos não lidos e mostra-os. **Funciona no plano Spark** e não precisa de FCM. | novo `util/Alertas.java`, novo `util/AlertasWorker.java`, nova `VoluntariaApp.java` (Application: canal + agendar o worker), `AndroidManifest.xml`, `app/build.gradle.kts` + `libs.versions.toml` (`androidx.work:work-runtime`) | Média | (a) 2 + (b) 3 | **[ESSENCIAL]** pelo menos a (a). A (b) vale muito na nota |
| 2.7 | **Lembrete antes da ação** | Ao inscrever-se, é agendado um `OneTimeWorkRequest` para 2 h antes do início ("Hoje às 18h: Recolha de alimentos"). Ao cancelar, o pedido é cancelado pela tag `needId`. | `util/Alertas.java`, `NeedDetailViewModel.java` | Fácil–média | 2 | [SE DER TEMPO]: barato depois da 2.6 |
| 2.8 | **Adicionar ao calendário / abrir no mapa / partilhar** | No detalhe: `Intent.ACTION_INSERT` com `CalendarContract.Events`; `geo:0,0?q=<local>`; `ACTION_SEND` com o texto da ação. Não precisam de permissões nem de bibliotecas. | `ui/detail/NeedDetailActivity.java`, `activity_need_detail.xml` | Fácil | 1,5 (as 3) | **[ESSENCIAL]**: 3 recursos do Android em hora e meia |
| 2.9 | **Recuperar palavra-passe** | "Esqueci-me da palavra-passe" no login chama `FirebaseAuth.sendPasswordResetEmail`. | `ui/auth/LoginActivity.java`, `AuthViewModel.java`, `data/AuthRepository.java`, `activity_login.xml` | Fácil | 1 | **[ESSENCIAL]**: o professor vai notar se faltar |
| 2.10 | **Editar perfil** (nome; para as instituições, morada e descrição) | Hoje só se mudam as causas. | `ui/volunteer/ProfileFragment.java`, `ui/institution/InstitutionProfileFragment.java`, `data/AuthRepository.java` | Fácil | 2 | [SE DER TEMPO] |
| 2.11 | "Como correu?" (avaliação de 1 a 5 depois da ação) | Um campo `avaliacao` no `signup`, visível à instituição. | `NeedDetailActivity`, `SignupAdapter`, `firestore.rules` | Fácil–média | 3 | [SE DER TEMPO] |
| 2.12 | Distância / localização | Exigiria a biblioteca `play-services-location`, geocodificar as moradas e calcular distâncias. | vários | Difícil | 8+ | **[NÃO VALE A PENA]** |
| 2.13 | Check-in por QR | Precisa da câmara e de uma biblioteca de leitura de QR (ML Kit ou ZXing), mais a lógica de validação. | vários | Difícil | 6–8 | **[NÃO VALE A PENA]** |
| 2.14 | Fotos ou logótipos | Precisa do Firebase Storage, que está fora do plano. Guardar imagens em base64 no Firestore é uma má prática. | — | — | — | **[NÃO VALE A PENA]** |
| 2.15 | Horário preferido (manhã/tarde/noite), verificação de NIF, push FCM | Acrescentam pouco ou exigem Cloud Functions. | — | — | — | **[NÃO VALE A PENA]** |

---

## 3. Melhorias de qualidade

### UX

- **[ESSENCIAL] Estados de carregamento e de erro.** O Início já tem ProgressBar e estado vazio. Faltam em
  "As minhas inscrições" (1.8), no Detalhe (1.7), nos Avisos e no Painel: hoje, se a lista vier vazia por
  falta de rede, aparece "nada". Regra a seguir: ProgressBar até à 1.ª resposta e Snackbar no erro. ~1,5 h
  ao todo.
- **[ESSENCIAL] Rodar o ecrã:** ver 1.4 e 1.9. Testar todos os ecrãs com a rotação automática ligada antes
  da entrega. ~0,5 h só de teste.
- **[SE DER TEMPO] Acessibilidade:**
  - os `ImageButton` têm `contentDescription` (bom), mas "Menos" e "Mais" em `fragment_publish.xml:127,146`
    estão escritos diretamente no layout e dizem pouco. Melhor: "Menos uma vaga" e "Mais uma vaga";
  - alguns alvos de toque são pequenos: o voltar em `activity_login.xml:11-12` tem 40 dp, o
    "Veio"/"Faltou" em `item_signup.xml:48,57` tem 40 dp, e o Mais/Menos tem 44 dp. O mínimo recomendado é
    48 dp;
  - a bolinha de "não lida" (`item_notification`) só se percebe pela cor. Dar-lhe um `contentDescription`
    ("Não lida").

  Correr o *Accessibility Scanner* uma vez. ~1 h.
- **[SE DER TEMPO]** Confirmação antes de terminar sessão e o botão "Desfazer" do 1.3.

### Código

- **[SE DER TEMPO] Textos para o `strings.xml`.** O `strings.xml` só tem 8 strings. Há ~80
  `android:text`/`hint` escritos diretamente nos layouts e ~200 textos no Java. Passar tudo é chato (5–6 h).
  Abordagem realista:
  1. textos dos layouts para o `strings.xml` (o Android Studio faz isto com Alt+Enter → *Extract string
     resource*);
  2. contagens para `plurals` (`Formatos.faltam`, `Formatos.pessoas`): é o que mostra que se conhece o
     mecanismo;
  3. as mensagens das transações em `data/` podem ficar, porque o repositório não deve depender de
     `Context`. Justifica-se no relatório.

  Para evitar conflitos no git, **cada pessoa cria o seu ficheiro**: `values/strings_voluntario.xml`,
  `values/strings_instituicao.xml` e `values/strings_comum.xml`.
- **[SE DER TEMPO] Duplicação:**
  - `texto(CharSequence)` aparece em `LoginActivity:66` e em `PublishFragment:193`;
  - "pôr a 1.ª letra em maiúscula" aparece em `NeedDetailActivity:70` e em `HomeFragment:138`;
  - a contagem de não lidas aparece em `HomeViewModel:84-88` e em `InstitutionViewModel:70-73`;
  - a criação de chips de causas aparece em 4 sítios.

  Mover para `util/Formatos` e criar um `util/Chips.criar(...)`. ~1 h, e facilita os testes.
- **[SE DER TEMPO]** `new Locale("pt","PT")` está obsoleto (`Formatos.java:15`). Usar
  `Locale.forLanguageTag("pt-PT")`. 5 min.
- **[NÃO VALE A PENA]** Migrar para Kotlin, Compose, Hilt ou Navigation Component. Não é o momento.

### Desempenho

- O Início escuta **todas** as necessidades futuras de todas as instituições (`NeedRepository:49`), e a
  publicação lê todos os voluntários de uma causa (`NotificationRepository:82`). Numa demonstração não há
  problema. No relatório, dizer que numa app real se paginava (`limit`) e se filtrava por região.
  **Explicar, não mudar.**
- Os avisos não têm limite (1.11).

### Segurança

- **[ESSENCIAL]** As correções 1.1 e 1.2, e a verificação de `tipo` no `create` das necessidades.
  **Depois de alterar o `firestore.rules`, é preciso publicá-lo na consola.**
- **[SE DER TEMPO]** `android:allowBackup="true"` (`AndroidManifest.xml:9`). Ponderar `false`, para não ir
  a sessão do Firebase nos backups.
- Já está bem feito, e convém dizê-lo no relatório:
  - não há segredos no repositório;
  - o `google-services.json` é público por natureza;
  - as horas só são escritas pela instituição dona;
  - as inscrições não ultrapassam as vagas;
  - as inscrições só se cancelam enquanto a presença está pendente.

---

## 4. O que valorizaria a nota

O que um professor de PDM costuma procurar, por ordem de custo/benefício:

1. **[ESSENCIAL] Testes unitários a sério (3–4 h).** Hoje não há nenhum. JUnit em `app/src/test/`, sem
   emulador:
   - `FormatosTest`: `hora()` ("18h", "10h30"), `horas(2.5)` → "2,5 h", `faltam()`, `pessoas()`,
     `iniciais()` ("Rita Marques" → "RM", nome vazio → "?");
   - `NeedTest`: `vagasLivres()`, `isEsgotada()`, `duracaoHoras()` (10h30–13h = 2,5), `jaComecou()`,
     `isInscrito(null)`;
   - **extrair as regras da inscrição** (as verificações dentro de `NeedRepository.signUp`, linhas 202-209)
     para uma função pura, por exemplo `Need.motivoParaNaoInscrever(uid)`, que devolve `null` ou a
     mensagem, e testá-la: cancelada, esgotada, já começou, já inscrito;
   - **extrair o filtro do Início** (`HomeViewModel.recalcular`, linhas 97-118) para uma função estática e
     testar "Para ti", "Tudo" e uma categoria.

   Se o `Formatos.relativo` falhar por usar `android.text.format.DateUtils`, não o testar, ou acrescentar
   `testOptions { unitTests.isReturnDefaultValues = true }`.
2. **[ESSENCIAL] Notificações locais (2.6a), e se possível com o WorkManager (2.6b).** É o recurso do Android
   que mais combina com a proposta da app.
3. **[ESSENCIAL] Intents implícitas (2.8):** calendário, mapa e partilhar. Têm um custo muito baixo e
   mostram que se domina o sistema de intents.
4. **[ESSENCIAL] Certificado em PDF (2.1):** usa uma API do Android, ficheiros e um `FileProvider`.
5. **[SE DER TEMPO]** 1 ou 2 testes instrumentados com Espresso, por exemplo "o login com email inválido
   mostra erro", em `app/src/androidTest/`. ~2 h.
6. **[ESSENCIAL] Documentação para o relatório.** O LEIA-ME já é muito bom. Faltam:
   - um **diagrama da arquitetura** (Activity/Fragment → ViewModel → Repository → Firestore);
   - um **diagrama do modelo de dados**;
   - um **diagrama de sequência da inscrição**, que mostra a transação e o porquê de não haver vagas a
     mais;
   - **capturas de ecrã** de cada fluxo;
   - uma secção "**Testes**", com o que é testado e como correr;
   - uma tabela "**Requisitos vs implementado**".

   Usar Mermaid no Markdown ou o draw.io. ~3 h.
7. **Boas práticas que já existem e que se devem _mostrar_ no relatório e na apresentação:**
   - MVVM + LiveData + View Binding;
   - o `Event` para mensagens únicas;
   - transações contra *race conditions*;
   - escutas removidas em `onCleared` para poupar bateria e dados;
   - o modo offline com a faixa "Sem ligação";
   - edge-to-edge com `WindowInsets` (`util/Janela`);
   - DiffUtil nos adapters;
   - R8 com regras de keep.
8. **[NÃO VALE A PENA]** Sensores (por exemplo, abanar para atualizar): é um truque sem sentido aqui, e o
   tempo real já resolve. A câmara sem Storage não tem utilidade. A localização é cara (2.12).

---

## 5. Divisão por 3 pessoas

Princípio: **cada pessoa tem a sua pasta**. As funcionalidades novas vão para **ficheiros novos**
(repositórios e ecrãs novos) para não haver duas pessoas a editar o mesmo ficheiro. Os poucos ficheiros
partilhados (`AndroidManifest.xml`, `build.gradle.kts`, `firestore.rules`, `NeedRepository.java`) têm **um
dono só**, e os outros pedem-lhe as alterações. Strings: um ficheiro `values/strings_*.xml` por pessoa.
Cada pessoa trabalha numa branch `feature/...`, com pull requests pequenos e frequentes.

### Pessoa A: plataforma, dados e testes
Dona de: `firestore.rules`, `data/`, `model/`, `util/`, `ui/auth/`, `AndroidManifest.xml`, `build.gradle.kts`,
`app/src/test/`.

| Ordem | Tarefa | Horas |
|---|---|---|
| 1 | Regras: 1.1, 1.2 e `tipo` no `create` de necessidades. Publicar na consola e avisar o grupo | 1,5 |
| 2 | 1.5 (falhas nos avisos), 1.7 (parte do repositório: `onError` quando o documento não existe), 1.13 | 1,5 |
| 3 | Extrair as regras da inscrição e o filtro do Início para funções puras e escrever os testes unitários (secção 4.1) | 4 |
| 4 | 2.9 Recuperar palavra-passe; 1.9 (chips do Registo) | 2 |
| 5 | 2.6 Notificações locais (a) + WorkManager (b): `VoluntariaApp`, `util/Alertas`, `util/AlertasWorker`, manifest, gradle | 5 |
| 6 | [SE DER TEMPO] 1.11 limite dos avisos; `strings_comum.xml` + `plurals` no `Formatos` | 2 |
| | **Total essencial** | **~14 h** |

### Pessoa B: lado do voluntário
Dona de: `ui/volunteer/`, `ui/detail/`, `ui/common/NeedAdapter.java` e os layouts correspondentes.

| Ordem | Tarefa | Horas |
|---|---|---|
| 1 | 1.8 (erros e carregamento nas Inscrições), 1.7 (parte da UI: ProgressBar e mensagem no Detalhe), 1.17 | 1,5 |
| 2 | 2.8 Calendário + mapa + partilhar, no Detalhe | 1,5 |
| 3 | 2.1 Certificado PDF: novo `util/CertificadoPdf.java` (ficheiro novo, sem conflito). Pedir à A o `<provider>` no manifest | 5 |
| 4 | 2.7 Lembrete antes da ação, usando o `util/Alertas` da A (depois de a A terminar o passo 5) | 2 |
| 5 | [SE DER TEMPO] 2.4 Lista de espera: lógica num novo `data/EsperaRepository.java` e regra pedida à A | 4–5 |
| 6 | [SE DER TEMPO] 1.9 (chips do Perfil), 1.10, acessibilidade dos layouts do voluntário, `strings_voluntario.xml` | 2 |
| | **Total essencial** | **~10 h** (+ lista de espera = ~15 h) |

### Pessoa C: lado da instituição e documentação
Dona de: `ui/institution/`, `ui/notifications/`, `ui/common/SignupAdapter.java`, os layouts correspondentes
e o `LEIA-ME.md` (relatório).

| Ordem | Tarefa | Horas |
|---|---|---|
| 1 | 1.4 Publicar ao rodar o ecrã (novo `PublishViewModel`) + seletores; 1.3 confirmação/desfazer em Veio/Faltou | 3 |
| 2 | 2.2 Editar necessidade (o novo método `update` vai para o `NeedRepository`: combinar com a A ou pô-lo num `data/EdicaoRepository.java` novo) + 1.18 | 4,5 |
| 3 | 2.3 Repetir necessidade | 1,5 |
| 4 | Documentação: diagramas, capturas de ecrã, secção de testes, tabela de requisitos (secção 4.6) | 3 |
| 5 | [SE DER TEMPO] 2.5 Mensagens da ação: tudo em ficheiros novos `ui/chat/`, `data/MensagemRepository`, `model/Mensagem` | 6–8 |
| 6 | [SE DER TEMPO] 1.14, 1.16, acessibilidade dos layouts da instituição, `strings_instituicao.xml` | 2 |
| | **Total essencial** | **~12 h** |

### Ordem recomendada para o grupo

1. **Primeiro (dia 1):** a A corrige e publica as regras. A B e a C corrigem os bugs dos seus ecrãs. São
   tarefas pequenas, independentes, e deixam a app estável para a demonstração.
2. **Depois:** as funcionalidades essenciais em paralelo: notificações (A), PDF e intents (B), editar e
   repetir (C). Pontos de sincronização:
   - a A junta o `provider` (B) e o `util/Alertas` (para a B usar no lembrete);
   - a C combina com a A onde fica o `update` da necessidade.
3. **Depois:** testes (A) e documentação (C). A B testa a app toda a rodar o ecrã e sem rede.
4. **Só no fim, se houver tempo:** lista de espera (B), chat (C), strings e acessibilidade (todos).
5. **Antes de entregar:** `gradlew lint assembleDebug test` sem erros, regras publicadas, LEIA-ME
   atualizado (tabela da secção 5) e um teste completo com dois emuladores, como descreve a secção 2 do
   LEIA-ME.
