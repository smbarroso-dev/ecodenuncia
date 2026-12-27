<img src="docs/icone.png" width="80" alt="Ícone do EcoDenúncia">

# EcoDenúncia 2.0 — denúncias ambientais com fotos geolocalizadas (Android)

App Android em **Kotlin + Jetpack Compose**. Qualquer pessoa registra um dano ambiental com fotos, localização e classificação; os administradores acompanham tudo num **painel ADM** e geram **relatórios em PDF e Excel** para os órgãos competentes.

---

## O que mudou na versão 2.0

| Antes (1.0) | Agora (2.0) |
|---|---|
| Login com e-mail e senha | **Tela inicial: "Denúncia" ou "Administração (ADM)"** |
| Cadastro obrigatório | **Sem cadastro**: o denunciante informa nome, cidade e bairro (obrigatórios), telefone e e-mail (opcionais) |
| — | **Aviso de privacidade (LGPD)** com aceite, política completa e opção "Apagar meus dados" |
| Foto só com o celular em pé | **Foto em qualquer ângulo** (em pé, deitado, de cabeça para baixo), câmera **traseira ou frontal** e **zoom** |
| Carimbo só com coordenadas | Carimbo na **parte de baixo** com **rua, bairro, cidade, data, hora e coordenadas** |
| — | **Revisão da foto** logo depois de tirar ("Usar esta foto" / "Tirar outra") e visualização em tela cheia |
| E-mail enviado pelo celular (senha do Gmail dentro do app) | Dados enviados para uma **central no Google** (Planilhas + Drive) ligada a **um único e-mail padrão**, que também recebe um e-mail a cada denúncia |
| — | **Painel ADM**: resumo, denúncias com fotos e status, mapa de todas as áreas, controle de acessos, relatórios PDF/Excel e cadastro de outros administradores |

---

## Telas

<p><img src="docs/telas/tela-entrada.jpg" width="170" alt="Tela de entrada"> <img src="docs/telas/tela-identificacao.jpg" width="170" alt="Tela de identificação"> <img src="docs/telas/tela-inicio.jpg" width="170" alt="Tela inicial"> <img src="docs/telas/tela-classificacao.jpg" width="170" alt="Tela de classificação"></p>

<sub>Telas ilustrativas, reproduzidas a partir do código do app, com dados de exemplo.</sub>

## Download

O instalador (APK) fica na página de [Releases](../../releases) deste repositório.

---

# Como configurar e compilar

## Passo 1 — Criar a central de dados (uma única vez, ~10 minutos)

A central é um pequeno programa (Google Apps Script) que roda **na conta Google do e-mail padrão**. Ela guarda tudo no Google Drive dessa conta e envia os e-mails. É gratuito e não precisa de cartão.

1. Entre no navegador com o **e-mail padrão** (de preferência uma conta Gmail criada só para o projeto).
2. Acesse **https://script.google.com** → **Novo projeto**.
3. Apague o texto que aparece em `Código.gs` e **cole todo o conteúdo** do arquivo **`central-google/Codigo.gs`** deste projeto. Clique em **Salvar**.
4. No topo, escolha a função **`configurar`** e clique em **▶ Executar**.
   - Clique em **Revisar permissões**, escolha a conta, **Avançado → Acessar projeto (não seguro)** → **Permitir**. (O aviso aparece porque o script é seu e não foi verificado pelo Google.)
5. Abra o **Registro de execução** (embaixo) e copie a linha **`CHAVE DO APP`**. A chave também chega por e-mail.
   - Foram criados no seu Drive: a pasta **"EcoDenúncia - Central"** e a planilha **"EcoDenúncia - Dados"**.
6. Clique em **Implantar → Nova implantação** → ⚙️ **App da Web**:
   - **Executar como:** Eu
   - **Quem pode acessar:** Qualquer pessoa
   - **Implantar** → copie a **URL do app da Web** (termina em `/exec`).

> Se um dia você alterar o `Codigo.gs`, publique de novo em **Implantar → Gerenciar implantações → ✏️ → Versão: Nova versão → Implantar** (a URL continua a mesma).

## Passo 2 — Preencher o `local.properties`

Abra o `local.properties` (raiz do projeto), **mantenha a linha `sdk.dir`** e acrescente (modelo em `local.properties.example`):

```properties
CENTRAL_URL=https://script.google.com/macros/s/XXXXXXXX/exec
CENTRAL_CHAVE=a_chave_que_apareceu_no_registro
CONTROLADOR_NOME=Nome da escola ou instituição responsável
CONTATO_PRIVACIDADE=email.padrao@gmail.com
```

Depois: **File → Sync Project with Gradle Files** e **▶ Run**.

As chaves antigas (`SMTP_USER`, `SMTP_PASSWORD`, `EMAIL_DESTINO`, `MAPS_API_KEY`) não são mais usadas e podem ser apagadas.

## Passo 3 — Testar

| # | O que fazer | O que deve acontecer |
|---|---|---|
| 1 | Abrir o app | Tela "Como você quer entrar?" com **Denúncia** e **Administração (ADM)** |
| 2 | Denúncia → preencher dados → aceitar o aviso LGPD | Abre a área com "Denúncia" e "Análise da área" |
| 3 | Fazer uma denúncia segurando o celular **deitado** | A foto sai em pé, com rua/bairro/data/hora **embaixo**, e aparece a tela de revisão |
| 4 | Enviar a denúncia | Em instantes, chega um e-mail no e-mail padrão e uma linha nova na planilha "EcoDenúncia - Dados" |
| 5 | Voltar ao início → ADM → informar o **e-mail padrão** | Chega um código de 6 dígitos por e-mail; com ele, o painel abre |
| 6 | Painel → Relatórios → Gerar PDF | Abre a opção de enviar ou salvar o PDF |
| 7 | Painel → Administradores → adicionar outro e-mail | A pessoa recebe um e-mail e consegue entrar com o código dela |

---

## Como funciona

### Denunciante (sem cadastro)
- Na primeira vez, informa **nome completo, cidade e bairro** (obrigatórios) e **telefone/WhatsApp e e-mail** (opcionais), lê o **aviso de privacidade** e marca o aceite.
- Os dados ficam no aparelho; não é preciso informá-los de novo. Em **Meus dados** (ícone no topo) é possível corrigir ou **apagar** os dados (revogação do consentimento — envia um pedido de exclusão para a central).
- Cada entrada no modo Denúncia é registrada na central (**controle de acessos**).

### Fotos
- O app acompanha a posição física do celular: a foto sai **sempre em pé**, e o carimbo fica **sempre embaixo**.
- Botão para alternar **câmera traseira/frontal**; **zoom** com dois dedos.
- O endereço (rua, bairro, cidade) vem da **geocodificação do Android** e precisa de internet. Sem internet, a foto sai com data, hora e coordenadas e o aviso "Endereço não identificado".
- Depois de cada foto, a tela de **revisão** mostra a imagem com o endereço; toque nas miniaturas para ver de novo em tela cheia.

### Central de dados (conta do e-mail padrão)
- Planilha **"EcoDenúncia - Dados"** com as abas: Denúncias, Fotos, Denunciantes, Acessos, Administradores, Pedidos LGPD (e duas ocultas usadas no login).
- Pasta **"EcoDenúncia - Central/Denúncias/<código>"** no Drive com as fotos PNG, miniaturas e a planilha Excel de cada denúncia.
- E-mail para o e-mail padrão a cada denúncia, com as fotos e a planilha em anexo (até ~20 MB; o resto fica no link da pasta).

### Painel ADM
- **Entrada:** o ADM digita o e-mail e recebe um **código de 6 dígitos** (vale 10 min). Só e-mails cadastrados conseguem entrar. A sessão dura 30 dias neste aparelho.
- **Abas:** Resumo · Denúncias (fotos, local, classificação, denunciante, mudança de status: Nova / Em análise / Encaminhada / Concluída) · Mapa (todas as áreas, de todos os celulares) · Acessos (denunciantes, registro de entradas e pedidos LGPD) · Relatórios (PDF e Excel com filtros) · Administradores.
- **Administrador principal = e-mail padrão.** Ele pode remover outros administradores; os demais podem adicionar. Todos os dados continuam salvos só na conta padrão.

---

## Onde alterar cada coisa

| O que mudar | Onde |
|---|---|
| Endereço da central / chave / responsável LGPD | `local.properties` (raiz do projeto) |
| Tipos de dano | `app/.../data/model/Classificacao.kt` → `DanoAmbiental` |
| Status da análise (Nova, Em análise…) | `Classificacao.kt` → `StatusAnalise` **e** `central-google/Codigo.gs` → `STATUS` |
| Texto do aviso de privacidade | `app/.../ui/identificacao/TextosLgpd.kt` (depois aumente `VERSAO_TERMO` em `data/PerfilRepository.kt`) |
| Campos obrigatórios do denunciante | `ui/identificacao/IdentificacaoViewModel.kt` → `validar()` |
| Linhas do carimbo da foto | `ui/denuncia/DenunciaViewModel.kt` → `linhasDoCarimbo()` |
| Máximo de fotos / resolução | `DenunciaViewModel.MAX_FOTOS` e `MAX_LADO_PX` |
| Texto do e-mail de cada denúncia | `central-google/Codigo.gs` → `emailNovaDenuncia()` (republique o script) |
| Relatório PDF | `app/.../adm/relatorio/RelatorioPdf.kt` |
| Relatório Excel | `app/.../adm/relatorio/RelatorioExcel.kt` |
| Cores do app | `ui/theme/Theme.kt` |

## Estrutura do código

```
central-google/Codigo.gs        # central de dados (colar no script.google.com)
app/src/main/java/br/com/ecodenuncia/
├── EcoDenunciaApp.kt            # inicialização + container de dependências
├── central/                     # comunicação com a central
│   ├── CentralApi.kt            #   chamadas HTTPS
│   ├── EnvioWorker.kt           #   envio das denúncias em segundo plano
│   ├── TarefaCentralWorker.kt   #   registro de acesso e pedidos LGPD
│   └── PlanilhaDenuncia.kt      #   Excel de cada denúncia
├── adm/                         # dados do painel ADM
│   ├── AdminRepository.kt       #   login por código, fotos, status, administradores
│   ├── ModelosCentral.kt
│   └── relatorio/               #   RelatorioPdf, RelatorioExcel, filtros
├── data/                        # banco local, perfil do denunciante, denúncias
├── util/                        # GPS, endereço, imagens/carimbo, XLSX, compartilhar
└── ui/
    ├── inicio/                  # escolha Denúncia / ADM
    ├── identificacao/           # dados do denunciante + LGPD + política
    ├── dashboard/               # área do denunciante (Denúncia + Análise da área)
    ├── denuncia/                # câmera, revisão da foto, classificação
    ├── mapa/                    # análise da área
    ├── adm/                     # login ADM e painel (abas)
    └── componentes/             # mapa OSM, visualizador de foto, etc.
```

## LGPD — pontos de atenção

- O texto do aviso (`TextosLgpd.kt`) é um **modelo**: peça para a direção ou o jurídico da instituição revisar antes de usar com o público.
- O app pede só o necessário; telefone e e-mail são opcionais.
- Relatórios saem **sem dados pessoais** por padrão; incluir é uma escolha explícita do ADM.
- Pedidos de exclusão chegam por e-mail e ficam na aba **Pedidos LGPD**: atenda apagando ou anonimizando os dados na planilha.
- Menores de 18 anos devem usar com autorização do responsável (caixa de confirmação na identificação).

## Limites e cuidados

- Contas Gmail gratuitas enviam até cerca de 100 e-mails por dia pelo Apps Script (avisos de denúncia + códigos de acesso).
- A chave do app (`CENTRAL_CHAVE`) fica dentro do APK; ela evita uso casual da central, mas não é um segredo forte. O painel ADM, sim, é protegido pelo código enviado ao e-mail.
- O mapa usa os servidores públicos do OpenStreetMap (uso moderado). O crédito "© OpenStreetMap contributors" aparece no mapa.

## Versões principais

AGP 8.7.3 · Kotlin 2.1.0 · Compose BOM 2024.12.01 · Room 2.6.1 · CameraX 1.4.1 · osmdroid 6.1.20 · WorkManager 2.10.0 · minSdk 26 · targetSdk 35.

---

Desenvolvido por Sheila Barroso, em equipe · smbarroso.dev@gmail.com · [LinkedIn](https://www.linkedin.com/in/sheila-barroso-8b8027459/)
