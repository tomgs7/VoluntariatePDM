# Voluntaria-te — projeto base (Java + Firebase)

App Android de voluntariado local: as instituições publicam necessidades e os voluntários
inscrevem-se com um toque, tudo em tempo real com Cloud Firestore.

- **Linguagem:** Java · **UI:** XML + Material Components + View Binding
- **Arquitetura:** MVVM (Activity/Fragment → ViewModel + LiveData → Repository → Firebase)
- **Backend:** Firebase Authentication (email/palavra-passe) + Cloud Firestore (plano gratuito Spark)

---

## Como abrir o projeto (depois de fazer clone do GitHub)

1. Usar um **Android Studio recente**, que suporte o AGP 9.5 / Gradle 9.6. Abrir a pasta do
   projeto com *File → Open*.
2. Instalar o **Android SDK 37** (*SDK Manager → SDK Platforms*). O Android Studio também o
   propõe no primeiro *Sync*.
3. Ter **Internet na 1.ª vez**: o Gradle descarrega as dependências e o JDK 25 que usa
   (`gradle/gradle-daemon-jvm.properties`).
4. O `local.properties` (caminho do SDK) é criado automaticamente pelo Android Studio e **não**
   vai para o repositório. O `app/google-services.json` já está no repositório.
5. **Nomes de utilizador com acentos** (ex.: `C:\Users\João\...`): o AGP recusa caminhos com
   caracteres não-ASCII. O `gradle.properties` já tem `android.overridePathCheck=true` para
   resolver isto, por isso não é preciso fazer nada.
6. Para compilar no terminal sem o Android Studio, o `JAVA_HOME` tem de apontar para um JDK
   (por exemplo, o do Android Studio: `C:\Program Files\Android\Android Studio\jbr`) e corre-se
   `.\gradlew.bat assembleDebug`.

A secção 1 descreve como o projeto foi montado de raiz e só serve de referência: quem faz clone
não precisa de a seguir. A exceção são as regras: se mudarem no `firestore.rules`, é preciso
voltar a publicá-las na consola do Firebase.

## 1. Montar o projeto no Android Studio (uns 15 min)

1. **New Project → Empty Views Activity**
   - Name: `Voluntaria-te`
   - Package name: **`pt.ubi.voluntariate`** (tem de ser exatamente este, senão os imports falham)
   - Language: **Java** · Minimum SDK: API 24
2. **Apagar** os ficheiros do template que vamos substituir:
   - `MainActivity.java` e `res/layout/activity_main.xml`
   - `res/values/themes.xml` e `res/values-night/themes.xml` (a app usa sempre o tema claro do protótipo)
3. **Copiar** o conteúdo da pasta `app/src/main/` deste zip para `app/src/main/` do projeto
   (substitui o `AndroidManifest.xml`; junta `java/` e `res/`).
4. Em `app/build.gradle.kts`, dentro de `android { }`, ativar o View Binding:
   ```kotlin
   buildFeatures {
       viewBinding = true
   }
   ```
5. **Ligar ao Firebase:** `Tools → Firebase`
   - Abrir a secção **Authentication** e carregar em **Connect to Firebase**
     (cria/escolhe o projeto na consola, descarrega o `google-services.json` e adiciona o plugin)
   - Ainda na secção Authentication: **Add the Firebase Authentication SDK to your app**
   - Na secção **Cloud Firestore**: **Add the Cloud Firestore SDK to your app**

   Se preferirem fazer à mão, as dependências são:
   ```kotlin
   implementation(platform("com.google.firebase:firebase-bom:35.1.0"))
   implementation("com.google.firebase:firebase-auth")
   implementation("com.google.firebase:firebase-firestore")
   ```
   (mais o plugin `com.google.gms.google-services` e o `google-services.json` em `app/`).
6. Na **consola do Firebase** (console.firebase.google.com):
   - *Authentication → Sign-in method →* ativar **Email/Password**
   - *Firestore Database → Create database* (localização `eur3` ou `europe-west1`)
   - *Firestore → Regras →* colar o conteúdo de **`firestore.rules`** e **Publicar**
7. **Sync Gradle** e correr.

> Não é preciso criar índices no Firestore: todas as queries filtram/ordenam por um só campo
> e a ordenação final é feita na app.

## 2. Como testar

Usem **dois emuladores** (ou emulador + telemóvel) para ver o tempo real:

1. No 1.º, criar conta como **"Represento uma instituição"** e publicar 2 ou 3 necessidades
   (uma para hoje, uma urgente, uma com 1 vaga).
2. No 2.º, criar conta como **"Quero ajudar"** escolhendo as mesmas causas.
   - O sino do voluntário mostra o aviso da nova necessidade.
   - Ao inscrever-se, o contador "2 de 3" muda logo no ecrã da instituição.
3. Para testar **presenças**: publicar uma ação que comece daqui a 2 min, inscrever o
   voluntário, esperar que comece e marcar "Veio" — as horas aparecem no perfil do voluntário.
4. Para testar **sem ligação**: ligar o modo de avião no voluntário — aparece a faixa
   "Sem ligação" e o botão de inscrição fica desativado.

## 3. Estrutura

```
pt.ubi.voluntariate
├── model/          User, Need, Signup, AppNotification, Categorias
├── data/           AuthRepository, NeedRepository, NotificationRepository (só aqui há Firebase)
├── util/           Formatos (datas "10h30 – 13h"), Navegacao, Event
└── ui/
    ├── auth/        StartActivity (splash), LoginActivity, RegisterActivity, AuthViewModel
    ├── volunteer/   VolunteerActivity + Home / MySignups / Profile (Fragment + ViewModel)
    ├── detail/      NeedDetailActivity (detalhe, inscrever, esgotado, cancelada)
    ├── institution/ InstitutionActivity + Dashboard / Publish / Profile, SignupsActivity
    ├── notifications/ NotificationsActivity (sino)
    └── common/      NeedAdapter, SignupAdapter, NotificationAdapter
```

### Modelo de dados (Firestore)

| Coleção | Campos principais |
|---|---|
| `users/{uid}` | nome, email, tipo (`voluntario`/`instituicao`), causas[], horasConfirmadas, participacoes, morada, descricao, verificada |
| `needs/{id}` | titulo, descricao, categoria, local, instituicaoId, instituicaoNome, inicio, fim, vagas, inscritos, inscritosUids[], urgente, estado (`aberta`/`fechada`/`cancelada`) |
| `needs/{id}/signups/{uid}` | nome, inscritoEm, presenca (`pendente`/`confirmada`/`faltou`), horas |
| `notifications/{id}` | paraUid, titulo, texto, needId, criadaEm, lida |

## 4. Decisões técnicas (para o relatório)

- **Transação na inscrição** (`NeedRepository.signUp`): lê o nº de inscritos e só escreve se
  houver vaga. Dois voluntários a disputar a última vaga não conseguem ficar os dois inscritos.
  As regras do Firestore também impedem `inscritos > vagas`.
- **`inscritosUids` dentro da necessidade:** permite a query "as minhas inscrições" com
  `whereArrayContains`, sem precisar de *collection group queries* nem índices.
- **Tempo real:** todos os ecrãs usam `addSnapshotListener`; as escutas são removidas em
  `ViewModel.onCleared()` para não gastar bateria/dados.
- **Offline:** o Firestore guarda cache local por omissão. `getMetadata().isFromCache()` mostra
  a faixa "Sem ligação". Inscrições usam transações, que exigem rede — por isso o botão é
  desativado offline.
- **Notificações sem Cloud Functions:** enviar push exige o plano pago (Blaze). Os avisos são
  documentos em `notifications`, escritos pela app (nova necessidade → voluntários com essa
  causa; inscrição/desistência → instituição; presença confirmada → voluntário).
- **Horas só contam quando a instituição confirma**. Uma transação atualiza a inscrição e soma
  as horas ao perfil de forma atómica, e só escreve se a presença ainda estiver `pendente`:
  um duplo toque em "Veio" não conta as horas duas vezes. As regras impedem o voluntário de
  mexer nas próprias horas.
- **Não há inscrições depois do início, nem cancelamentos depois da presença:** a transação de
  inscrição recusa ações que já começaram. A de cancelamento recusa quando a presença já foi
  marcada, e as regras só deixam apagar a inscrição enquanto `presenca == 'pendente'`.
- **Registo atómico:** se o perfil `users/{uid}` não puder ser gravado, a conta acabada de criar
  no Firebase Auth é apagada. Assim não ficam contas sem perfil.
- **Eventos únicos** (`util/Event`): mensagens de Snackbar não se repetem ao rodar o ecrã.

## 5. Estado face ao protótipo

| Funcionalidade | Estado |
|---|---|
| Splash, login, registo (voluntário/instituição) com causas | Concluída |
| Início com filtros por causa, "a tua próxima ação", estado vazio, sem ligação, a carregar | Concluída |
| Detalhe, inscrição com um toque, cancelar inscrição, esgotado, ação cancelada | Concluída |
| As minhas inscrições (próximas/passadas) | Concluída |
| Perfil do voluntário: horas confirmadas, participações, marcos, preferências de causas | Concluída |
| Painel, nova necessidade, inscritos ao vivo, fechar/reabrir, cancelar com mensagem | Concluída |
| Confirmar presenças (horas contam para o perfil) | Concluída |
| Notificações dentro da app (sino) | Concluída |
| Lista de espera | Por fazer |
| Mensagens da ação (chat) / editar e repetir necessidade | Por fazer |
| Certificado de horas em PDF (`android.graphics.pdf.PdfDocument`) | Por fazer |
| Horário preferido (manhã/tarde/noite), distância, check-in QR, "Como correu?" | Não implementado (fora do âmbito) |
| Push com a app fechada (FCM), verificação de NIF | Não implementado (exige Cloud Functions) |

### Correções feitas a 11/12/2026

| Problema | Correção | Estado |
|---|---|---|
| O build falhava em caminhos com acentos (`C:\Users\...` com á) | `android.overridePathCheck=true` no `gradle.properties` | Corrigido |
| Duplo toque em "Veio" somava as horas e as participações duas vezes | `confirmPresence` passou de WriteBatch para transação, que só escreve com a presença `pendente` | Corrigido |
| Crash (`StringIndexOutOfBounds`) com a data de início vazia no detalhe e no Início | Verificação de texto vazio antes de pôr a 1.ª letra em maiúscula | Corrigido |
| Era possível inscrever-se numa ação que já tinha começado | Verificação na transação (`"Esta ação já começou."`) e botão desativado no detalhe | Corrigido |
| Era possível cancelar a inscrição depois de a presença ser marcada | Verificação na transação de cancelamento e nas regras (`delete` só com `presenca == 'pendente'`) | Corrigido |
| Um registo que falhasse a meio deixava uma conta no Auth sem perfil | A conta é apagada (`FirebaseUser.delete()`) antes de mostrar o erro | Corrigido |
| No build de release, o R8 podia mudar os nomes dos campos dos modelos que o Firestore lê | Regra `-keep` para `pt.ubi.voluntariate.model.**` em `keepRules/rules.keep` | Corrigido |
| Falso positivo do lint no `local.properties` (`\u00E1`) | `app/lint.xml` ignora só esse caso | Corrigido |
| O formulário Publicar perde a data e as horas ao rodar o ecrã | — | Limitação conhecida |

### Limitações conhecidas

- **Perfis legíveis por qualquer utilizador autenticado:** `users/{uid}` tem `allow read: if autenticado()`,
  porque a instituição precisa de procurar os voluntários interessados numa causa para os avisar.
  Isto inclui o email. É aceitável num projeto académico; numa app real, os dados privados iriam
  para uma subcoleção protegida.
- **Publicar perde a data e as horas ao rodar o ecrã:** estes valores estão em campos do fragment
  e não no `onSaveInstanceState` nem no ViewModel.
- **As regras confiam na app em alguns pontos** (sem Cloud Functions, é difícil fazer melhor):
  - qualquer utilizador autenticado pode somar horas ao perfil de outro;
  - um voluntário pode mexer no `inscritosUids` de uma necessidade, dentro do limite de vagas;
  - qualquer utilizador autenticado pode criar necessidades e notificações.

## 6. Sugestão de divisão (3 pessoas)

- **A:** Firebase (consola, regras), `data/`, `model/`, auth — e depois o certificado PDF
- **B:** lado do voluntário (`ui/volunteer`, `ui/detail`) — e depois a lista de espera
- **C:** lado da instituição (`ui/institution`, `ui/notifications`) — e depois editar/repetir

Cada um numa branch (`feature/...`) e *pull requests* para a `main` no GitHub.
O `google-services.json` pode ir para o repositório (não é uma chave secreta); o que protege os dados são as regras do `firestore.rules`.
