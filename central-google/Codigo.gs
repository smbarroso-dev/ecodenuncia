/**
 * EcoDenúncia — Central de dados (Google Apps Script)
 * ====================================================
 * Tudo fica guardado na conta Google do E-MAIL PADRÃO (a conta que instala este script):
 *   • Planilha "EcoDenúncia - Dados": denúncias, fotos, denunciantes, acessos e administradores;
 *   • Pasta "EcoDenúncia - Central" no Google Drive: fotos (PNG) e planilha (Excel) de cada denúncia;
 *   • E-mail para o e-mail padrão a cada nova denúncia (fotos + planilha em anexo).
 *
 * O e-mail padrão é o ADMINISTRADOR PRINCIPAL. Pelo app, ele pode cadastrar outros e-mails
 * como administradores: eles entram no painel com um código enviado ao próprio e-mail, mas os
 * dados continuam salvos só aqui, na conta padrão.
 *
 * INSTALAÇÃO (uma única vez) — passo a passo completo no README do projeto:
 *   1. Logado no e-mail padrão, acesse https://script.google.com e crie um "Novo projeto".
 *   2. Apague o conteúdo de "Código.gs" e cole TODO este arquivo. Salve.
 *   3. Selecione a função "configurar" e clique em "Executar". Autorize as permissões.
 *   4. Abra "Registro de execução" e copie a CHAVE DO APP que aparecer.
 *   5. Implantar > Nova implantação > Tipo "App da Web":
 *        Executar como: Eu  •  Quem pode acessar: Qualquer pessoa  >  Implantar.
 *   6. Copie a "URL do app da Web" (termina em /exec).
 *   7. No Android Studio, cole a URL e a chave no arquivo local.properties:
 *        CENTRAL_URL=...   e   CENTRAL_CHAVE=...
 *
 * Depois de editar este script, publique de novo em:
 *   Implantar > Gerenciar implantações > (lápis) > Versão: "Nova versão" > Implantar.
 */

const VERSAO_API = 1;

const NOMES = {
  DENUNCIAS: 'Denúncias',
  FOTOS: 'Fotos',
  DENUNCIANTES: 'Denunciantes',
  ACESSOS: 'Acessos',
  ADMINS: 'Administradores',
  CODIGOS: 'Códigos de acesso',
  SESSOES: 'Sessões',
  LGPD: 'Pedidos LGPD',
};

const CABECALHOS = {
  DENUNCIAS: ['Nº', 'UID', 'Data/hora', 'Status', 'Denunciante', 'Telefone', 'E-mail', 'Cidade do denunciante',
    'Bairro do denunciante', 'ID do aparelho', 'Latitude', 'Longitude', 'Rua', 'Bairro', 'Cidade', 'UF', 'Danos',
    'Códigos dos danos', 'Outro dano', 'Gravidade', 'Descrição', 'Qtd. fotos', 'Pasta no Drive', 'Recebida em'],
  FOTOS: ['UID da denúncia', 'Índice', 'Arquivo', 'ID do arquivo', 'ID da miniatura', 'Latitude', 'Longitude',
    'Precisão (m)', 'Data/hora', 'Endereço'],
  DENUNCIANTES: ['ID do aparelho', 'Nome', 'Telefone', 'E-mail', 'Cidade', 'Bairro', 'Consentimento em',
    'Versão do termo', 'Primeiro acesso', 'Último acesso', 'Denúncias'],
  ACESSOS: ['Data/hora', 'Tipo', 'Quem', 'Cidade', 'Bairro', 'ID do aparelho'],
  ADMINS: ['E-mail', 'Nome', 'Principal', 'Ativo', 'Adicionado por', 'Adicionado em'],
  CODIGOS: ['E-mail', 'Hash do código', 'Expira em', 'Tentativas', 'Usado'],
  SESSOES: ['Hash do token', 'E-mail', 'Expira em'],
  LGPD: ['Data/hora', 'ID do aparelho', 'Nome', 'Contato', 'Pedido'],
};

const STATUS = ['Nova', 'Em análise', 'Encaminhada', 'Concluída'];
const MIME_XLSX = 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet';
const LIMITE_ANEXOS = 20 * 1024 * 1024; // e-mail do Gmail aceita ~25 MB
const VALIDADE_CODIGO_MIN = 10;
const VALIDADE_SESSAO_DIAS = 30;

const ACOES = {
  registrarAcesso: registrarAcesso,
  enviarFoto: enviarFoto,
  enviarDenuncia: enviarDenuncia,
  solicitarExclusao: solicitarExclusao,
  adminSolicitarCodigo: adminSolicitarCodigo,
  adminValidarCodigo: adminValidarCodigo,
  adminDados: adminDados,
  adminFoto: adminFoto,
  adminAtualizarStatus: adminAtualizarStatus,
  adminAdicionar: adminAdicionar,
  adminRemover: adminRemover,
  adminSair: adminSair,
};

// =====================================================================================
// INSTALAÇÃO
// =====================================================================================

/** Execute UMA VEZ pelo editor. Cria a planilha, a pasta e a chave do app. */
function configurar() {
  const p = PropertiesService.getScriptProperties();
  const dono = Session.getEffectiveUser().getEmail().toLowerCase();

  let pasta;
  try { pasta = DriveApp.getFolderById(p.getProperty('PASTA_ID')); } catch (e) { pasta = null; }
  if (!pasta) {
    pasta = DriveApp.createFolder('EcoDenúncia - Central');
    p.setProperty('PASTA_ID', pasta.getId());
  }

  let planilha;
  try { planilha = SpreadsheetApp.openById(p.getProperty('PLANILHA_ID')); } catch (e) { planilha = null; }
  if (!planilha) {
    planilha = SpreadsheetApp.create('EcoDenúncia - Dados');
    DriveApp.getFileById(planilha.getId()).moveTo(pasta);
    p.setProperty('PLANILHA_ID', planilha.getId());
  }
  Object.keys(NOMES).forEach(function (k) { garantirAba(planilha, NOMES[k], CABECALHOS[k]); });
  const padrao = planilha.getSheets().filter(function (s) { return /^(Página|Sheet|Planilha)1$/.test(s.getName()); });
  padrao.forEach(function (s) { if (planilha.getSheets().length > 1 && s.getLastRow() === 0) planilha.deleteSheet(s); });
  ['CODIGOS', 'SESSOES'].forEach(function (k) { planilha.getSheetByName(NOMES[k]).hideSheet(); });

  if (!p.getProperty('APP_KEY')) p.setProperty('APP_KEY', Utilities.getUuid().replace(/-/g, ''));
  p.setProperty('ADMIN_PRINCIPAL', dono);

  const admins = aba('ADMINS');
  const existe = admins.getDataRange().getValues().some(function (l, i) { return i > 0 && String(l[0]).toLowerCase() === dono; });
  if (!existe) admins.appendRow([dono, 'Administrador principal (e-mail padrão)', true, true, 'instalação', new Date()]);

  MailApp.sendEmail({
    to: dono,
    subject: 'EcoDenúncia: central de dados configurada',
    name: 'EcoDenúncia',
    body: 'A central de dados do EcoDenúncia foi configurada nesta conta.\n\n' +
      'Planilha: ' + planilha.getUrl() + '\nPasta no Drive: ' + pasta.getUrl() + '\n\n' +
      'CHAVE DO APP (cole em CENTRAL_CHAVE no local.properties): ' + p.getProperty('APP_KEY') + '\n\n' +
      'Próximo passo: Implantar > Nova implantação > App da Web (Executar como: Eu; Quem pode acessar: Qualquer pessoa).',
  });

  Logger.log('==============================================');
  Logger.log('CHAVE DO APP (CENTRAL_CHAVE): ' + p.getProperty('APP_KEY'));
  Logger.log('Administrador principal: ' + dono);
  Logger.log('Planilha: ' + planilha.getUrl());
  Logger.log('Pasta no Drive: ' + pasta.getUrl());
  Logger.log('A chave também foi enviada para ' + dono);
  Logger.log('==============================================');
}

function garantirAba(planilha, nome, cabecalho) {
  let sh = planilha.getSheetByName(nome);
  if (!sh) sh = planilha.insertSheet(nome);
  if (sh.getLastRow() === 0) {
    sh.appendRow(cabecalho);
    sh.getRange(1, 1, 1, cabecalho.length).setFontWeight('bold').setBackground('#2E7D32').setFontColor('#FFFFFF');
    sh.setFrozenRows(1);
  }
  return sh;
}

// =====================================================================================
// ENTRADA HTTP
// =====================================================================================

function doGet() {
  return json({ ok: true, servico: 'EcoDenúncia', versao: VERSAO_API });
}

function doPost(e) {
  let req;
  try {
    req = JSON.parse(e.postData.contents);
  } catch (err) {
    return json({ ok: false, erro: 'requisicao_invalida', mensagem: 'Requisição inválida.' });
  }
  if (!req || req.chave !== props().getProperty('APP_KEY')) {
    return json({ ok: false, erro: 'chave_invalida', mensagem: 'Chave do app inválida.' });
  }
  const acao = ACOES[req.acao];
  if (!acao) return json({ ok: false, erro: 'acao_desconhecida', mensagem: 'Ação desconhecida.' });
  try {
    const resultado = acao(req) || {};
    resultado.ok = true;
    return json(resultado);
  } catch (err) {
    if (err && err.codigo) return json({ ok: false, erro: err.codigo, mensagem: err.message });
    console.error(err);
    return json({ ok: false, erro: 'erro_interno', mensagem: String((err && err.message) || err) });
  }
}

// =====================================================================================
// DENUNCIANTE
// =====================================================================================

/** Registra que um denunciante entrou no app e atualiza seus dados de referência. */
function registrarAcesso(r) {
  exigir(r, ['deviceId', 'nome']);
  comTrava(function () {
    const agora = new Date();
    salvarDenunciante(r, agora, 0);
    aba('ACESSOS').appendRow([agora, 'Denunciante', limpar(r.nome), limpar(r.cidade), limpar(r.bairro), limpar(r.deviceId)]);
  });
  return {};
}

/** Recebe UMA foto (PNG) de uma denúncia. Pode ser chamado de novo sem duplicar. */
function enviarFoto(r) {
  exigir(r, ['uid', 'nomeArquivo', 'png']);
  validarUid(r.uid);
  return comTrava(function () {
    const pasta = pastaDaDenuncia(r.uid);
    const nome = nomeSeguro(r.nomeArquivo);
    let arquivo = primeiroArquivo(pasta, nome);
    if (!arquivo) arquivo = pasta.createFile(Utilities.newBlob(Utilities.base64Decode(r.png), 'image/png', nome));
    let mini = null;
    if (r.miniatura) {
      const nomeMini = 'mini_' + nome.replace(/\.png$/i, '') + '.jpg';
      mini = primeiroArquivo(pasta, nomeMini) ||
        pasta.createFile(Utilities.newBlob(Utilities.base64Decode(r.miniatura), 'image/jpeg', nomeMini));
    }
    const sh = aba('FOTOS');
    const ja = sh.getDataRange().getValues().some(function (l, i) {
      return i > 0 && l[0] === r.uid && Number(l[1]) === Number(r.indice);
    });
    if (!ja) {
      sh.appendRow([r.uid, Number(r.indice), nome, arquivo.getId(), mini ? mini.getId() : '', num(r.latitude),
        num(r.longitude), num(r.precisao), data(r.dataHora), limpar(r.endereco)]);
    }
    return { arquivoId: arquivo.getId() };
  });
}

/** Recebe os dados da denúncia (depois das fotos), grava na planilha e avisa por e-mail. */
function enviarDenuncia(r) {
  exigir(r, ['uid', 'deviceId', 'denunciante', 'dataHora', 'latitude', 'longitude', 'danos', 'gravidade']);
  validarUid(r.uid);
  let numero = null;
  let nova = false;
  let pasta = null;
  comTrava(function () {
    const sh = aba('DENUNCIAS');
    const dados = sh.getDataRange().getValues();
    for (let i = 1; i < dados.length; i++) {
      if (dados[i][1] === r.uid) { numero = Number(dados[i][0]); return; } // já recebida
    }
    numero = dados.reduce(function (max, l, i) { return i > 0 ? Math.max(max, Number(l[0]) || 0) : max; }, 0) + 1;
    pasta = pastaDaDenuncia(r.uid);
    if (r.planilha) {
      const nomePlanilha = 'denuncia_' + numero + '.xlsx';
      if (!primeiroArquivo(pasta, nomePlanilha)) {
        pasta.createFile(Utilities.newBlob(Utilities.base64Decode(r.planilha), MIME_XLSX, nomePlanilha));
      }
    }
    const d = r.denunciante || {};
    const e = r.endereco || {};
    const danos = (r.danos || []).map(function (x) { return { codigo: limpar(x.codigo), rotulo: limpar(x.rotulo) }; });
    sh.appendRow([numero, r.uid, data(r.dataHora), 'Nova', limpar(d.nome), telefone(d.telefone), limpar(d.email),
      limpar(d.cidade), limpar(d.bairro), limpar(r.deviceId), num(r.latitude), num(r.longitude), limpar(e.rua),
      limpar(e.bairro), limpar(e.cidade), limpar(e.uf), danos.map(function (x) { return x.rotulo; }).join(', '),
      danos.map(function (x) { return x.codigo; }).join(','), limpar(r.outroDano), limpar(r.gravidade),
      limpar(r.descricao, 3000), Number(r.qtdFotos || 0), pasta.getUrl(), new Date()]);
    salvarDenunciante(Object.assign({ deviceId: r.deviceId }, d), new Date(), 1);
    nova = true;
  });
  if (nova) {
    try { emailNovaDenuncia(r, numero, pasta); } catch (err) { console.error('E-mail não enviado: ' + err); }
  }
  return { numero: numero };
}

/** Pedido do titular (LGPD, art. 18) para excluir seus dados pessoais. */
function solicitarExclusao(r) {
  exigir(r, ['deviceId']);
  const contato = [limpar(r.telefone), limpar(r.email)].filter(String).join(' / ');
  comTrava(function () {
    aba('LGPD').appendRow([new Date(), limpar(r.deviceId), limpar(r.nome), contato,
      limpar(r.pedido) || 'Revogação do consentimento e exclusão dos dados pessoais']);
  });
  MailApp.sendEmail({
    to: props().getProperty('ADMIN_PRINCIPAL'),
    subject: '[EcoDenúncia] Pedido de exclusão de dados (LGPD)',
    name: 'EcoDenúncia',
    body: 'Um denunciante pediu a exclusão dos seus dados pessoais.\n\n' +
      'Nome: ' + limpar(r.nome) + '\nContato: ' + (contato || '(não informado)') + '\nID do aparelho: ' + limpar(r.deviceId) +
      '\n\nO que fazer: na planilha "EcoDenúncia - Dados", apague ou anonimize os dados pessoais desse ID do aparelho ' +
      'nas abas "Denunciantes", "Denúncias" e "Acessos", e responda ao titular se houver contato.',
  });
  return {};
}

// =====================================================================================
// ADMINISTRAÇÃO (login por código enviado ao e-mail)
// =====================================================================================

function adminSolicitarCodigo(r) {
  const email = normEmail(r.email);
  const admin = buscarAdmin(email);
  if (!admin || !admin.ativo) { Utilities.sleep(800); return {}; } // resposta neutra, não revela quem é ADM
  return comTrava(function () {
    const sh = aba('CODIGOS');
    const agora = Date.now();
    const recentes = sh.getDataRange().getValues().filter(function (l, i) {
      return i > 0 && l[0] === email && ms(l[2]) - VALIDADE_CODIGO_MIN * 60000 > agora - 3600000;
    }).length;
    if (recentes >= 5) falha('limite', 'Muitos pedidos de código. Aguarde 1 hora e tente de novo.');
    const codigo = ('000000' + (parseInt(Utilities.getUuid().replace(/-/g, '').slice(0, 12), 16) % 1000000)).slice(-6);
    sh.appendRow([email, hash(codigo + '|' + email), new Date(agora + VALIDADE_CODIGO_MIN * 60000), 0, false]);
    MailApp.sendEmail({
      to: email,
      subject: 'Seu código de acesso ao painel EcoDenúncia: ' + codigo,
      name: 'EcoDenúncia',
      body: 'Seu código de acesso ao painel de administração do EcoDenúncia é:\n\n    ' + codigo + '\n\n' +
        'Ele vale por ' + VALIDADE_CODIGO_MIN + ' minutos. Se você não pediu este código, ignore este e-mail.',
    });
    return {};
  });
}

function adminValidarCodigo(r) {
  const email = normEmail(r.email);
  const codigo = String(r.codigo || '').replace(/\D/g, '');
  return comTrava(function () {
    const admin = buscarAdmin(email);
    if (!admin || !admin.ativo) falha('codigo_invalido', 'Código incorreto ou expirado.');
    const sh = aba('CODIGOS');
    const dados = sh.getDataRange().getValues();
    let linha = -1;
    for (let i = dados.length - 1; i >= 1; i--) {
      if (dados[i][0] === email && dados[i][4] !== true && ms(dados[i][2]) > Date.now()) { linha = i; break; }
    }
    if (linha < 0) falha('codigo_invalido', 'Código expirado. Peça um novo código.');
    const tentativas = Number(dados[linha][3] || 0);
    if (tentativas >= 5) falha('codigo_invalido', 'Muitas tentativas. Peça um novo código.');
    if (dados[linha][1] !== hash(codigo + '|' + email)) {
      sh.getRange(linha + 1, 4).setValue(tentativas + 1);
      falha('codigo_invalido', 'Código incorreto.');
    }
    sh.getRange(linha + 1, 5).setValue(true);
    const token = Utilities.getUuid().replace(/-/g, '') + Utilities.getUuid().replace(/-/g, '');
    aba('SESSOES').appendRow([hash(token), email, new Date(Date.now() + VALIDADE_SESSAO_DIAS * 86400000)]);
    aba('ACESSOS').appendRow([new Date(), 'ADM', email, '', '', '']);
    return { token: token, email: email, nome: admin.nome, principal: email === principal() };
  });
}

function adminDados(r) {
  const s = sessao(r);
  const denuncias = linhas('DENUNCIAS').map(function (l) {
    return {
      numero: Number(l[0]), uid: String(l[1]), dataHora: ms(l[2]), status: String(l[3] || 'Nova'),
      nome: texto(l[4]), telefone: texto(l[5]), email: texto(l[6]), cidadeDenunciante: texto(l[7]),
      bairroDenunciante: texto(l[8]), deviceId: texto(l[9]), latitude: Number(l[10]), longitude: Number(l[11]),
      rua: texto(l[12]), bairro: texto(l[13]), cidade: texto(l[14]), uf: texto(l[15]),
      danos: texto(l[17]).split(',').filter(String), outroDano: texto(l[18]), gravidade: texto(l[19]),
      descricao: texto(l[20]), qtdFotos: Number(l[21] || 0), pastaUrl: texto(l[22]),
    };
  });
  const fotos = linhas('FOTOS').map(function (l) {
    return {
      uid: String(l[0]), indice: Number(l[1]), arquivo: texto(l[2]), arquivoId: texto(l[3]), miniaturaId: texto(l[4]),
      latitude: Number(l[5]), longitude: Number(l[6]), precisao: Number(l[7] || 0), dataHora: ms(l[8]), endereco: texto(l[9]),
    };
  });
  const denunciantes = linhas('DENUNCIANTES').map(function (l) {
    return {
      deviceId: texto(l[0]), nome: texto(l[1]), telefone: texto(l[2]), email: texto(l[3]), cidade: texto(l[4]),
      bairro: texto(l[5]), consentimentoEm: ms(l[6]), versaoTermo: texto(l[7]), primeiroAcesso: ms(l[8]),
      ultimoAcesso: ms(l[9]), denuncias: Number(l[10] || 0),
    };
  });
  const acessos = linhas('ACESSOS').slice(-1000).map(function (l) {
    return { dataHora: ms(l[0]), tipo: texto(l[1]), quem: texto(l[2]), cidade: texto(l[3]), bairro: texto(l[4]) };
  });
  const admins = linhas('ADMINS').map(function (l) {
    return {
      email: texto(l[0]).toLowerCase(), nome: texto(l[1]), principal: texto(l[0]).toLowerCase() === principal(),
      ativo: l[3] === true || String(l[3]).toUpperCase() === 'TRUE', adicionadoPor: texto(l[4]), adicionadoEm: ms(l[5]),
    };
  });
  const pedidos = linhas('LGPD').map(function (l) {
    return { dataHora: ms(l[0]), deviceId: texto(l[1]), nome: texto(l[2]), contato: texto(l[3]), pedido: texto(l[4]) };
  });
  return {
    usuario: s, denuncias: denuncias, fotos: fotos, denunciantes: denunciantes, acessos: acessos,
    admins: admins, pedidosLgpd: pedidos, planilhaUrl: SpreadsheetApp.openById(props().getProperty('PLANILHA_ID')).getUrl(),
  };
}

/** Devolve uma foto (ou miniatura) em base64. Só arquivos registrados na aba "Fotos". */
function adminFoto(r) {
  sessao(r);
  const id = String(r.arquivoId || '');
  const registrado = linhas('FOTOS').some(function (l) { return l[3] === id || l[4] === id; });
  if (!id || !registrado) falha('nao_encontrado', 'Foto não encontrada.');
  const blob = DriveApp.getFileById(id).getBlob();
  return { mime: blob.getContentType(), base64: Utilities.base64Encode(blob.getBytes()) };
}

function adminAtualizarStatus(r) {
  sessao(r);
  if (STATUS.indexOf(r.status) < 0) falha('status_invalido', 'Status inválido.');
  return comTrava(function () {
    const sh = aba('DENUNCIAS');
    const dados = sh.getDataRange().getValues();
    for (let i = 1; i < dados.length; i++) {
      if (dados[i][1] === r.uid) { sh.getRange(i + 1, 4).setValue(r.status); return {}; }
    }
    falha('nao_encontrado', 'Denúncia não encontrada.');
  });
}

function adminAdicionar(r) {
  const s = sessao(r);
  const email = normEmail(r.email);
  if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) falha('email_invalido', 'E-mail inválido.');
  const nome = limpar(r.nome) || email;
  comTrava(function () {
    const sh = aba('ADMINS');
    const dados = sh.getDataRange().getValues();
    for (let i = 1; i < dados.length; i++) {
      if (String(dados[i][0]).toLowerCase() === email) {
        sh.getRange(i + 1, 2, 1, 3).setValues([[nome, email === principal(), true]]);
        return;
      }
    }
    sh.appendRow([email, nome, false, true, s.email, new Date()]);
  });
  MailApp.sendEmail({
    to: email,
    subject: 'Você agora é administrador do EcoDenúncia',
    name: 'EcoDenúncia',
    body: 'Olá, ' + nome + '!\n\n' + s.email + ' cadastrou você como administrador do EcoDenúncia.\n\n' +
      'Para entrar: abra o app EcoDenúncia, toque em "Administração (ADM)" e informe este e-mail. ' +
      'Você receberá um código de acesso aqui.\n\n' +
      'Lembre-se: o painel contém dados pessoais protegidos pela LGPD (Lei nº 13.709/2018). ' +
      'Use-os somente para apurar e encaminhar denúncias.',
  });
  return {};
}

function adminRemover(r) {
  const s = sessao(r);
  if (!s.principal) falha('sem_permissao', 'Somente o administrador principal pode remover administradores.');
  const email = normEmail(r.email);
  if (email === principal()) falha('sem_permissao', 'O administrador principal (e-mail padrão) não pode ser removido.');
  return comTrava(function () {
    const sh = aba('ADMINS');
    const dados = sh.getDataRange().getValues();
    for (let i = 1; i < dados.length; i++) {
      if (String(dados[i][0]).toLowerCase() === email) sh.getRange(i + 1, 4).setValue(false);
    }
    removerSessoesDe(email);
    return {};
  });
}

function adminSair(r) {
  const h = hash(String(r.token || ''));
  comTrava(function () {
    const sh = aba('SESSOES');
    const dados = sh.getDataRange().getValues();
    for (let i = dados.length - 1; i >= 1; i--) if (dados[i][0] === h) sh.deleteRow(i + 1);
  });
  return {};
}

// =====================================================================================
// AUXILIARES
// =====================================================================================

function sessao(r) {
  const h = hash(String(r.token || ''));
  const dados = aba('SESSOES').getDataRange().getValues();
  for (let i = dados.length - 1; i >= 1; i--) {
    if (dados[i][0] === h && ms(dados[i][2]) > Date.now()) {
      const email = String(dados[i][1]);
      const admin = buscarAdmin(email);
      if (admin && admin.ativo) return { email: email, nome: admin.nome, principal: email === principal() };
    }
  }
  falha('sessao_invalida', 'Sessão expirada. Entre novamente.');
}

function removerSessoesDe(email) {
  const sh = aba('SESSOES');
  const dados = sh.getDataRange().getValues();
  for (let i = dados.length - 1; i >= 1; i--) if (String(dados[i][1]) === email) sh.deleteRow(i + 1);
}

function buscarAdmin(email) {
  const l = linhas('ADMINS').filter(function (x) { return String(x[0]).toLowerCase() === email; })[0];
  if (!l) return null;
  return { email: email, nome: texto(l[1]), ativo: l[3] === true || String(l[3]).toUpperCase() === 'TRUE' };
}

function salvarDenunciante(r, agora, somarDenuncias) {
  const sh = aba('DENUNCIANTES');
  const dados = sh.getDataRange().getValues();
  const consentimento = r.consentimentoEm ? new Date(Number(r.consentimentoEm)) : '';
  for (let i = 1; i < dados.length; i++) {
    if (String(dados[i][0]) === String(r.deviceId)) {
      const linha = i + 1;
      sh.getRange(linha, 2, 1, 7).setValues([[limpar(r.nome), telefone(r.telefone), limpar(r.email), limpar(r.cidade),
        limpar(r.bairro), consentimento || dados[i][6], limpar(r.versaoTermo) || dados[i][7]]]);
      sh.getRange(linha, 10).setValue(agora);
      if (somarDenuncias) sh.getRange(linha, 11).setValue(Number(dados[i][10] || 0) + somarDenuncias);
      return;
    }
  }
  sh.appendRow([limpar(r.deviceId), limpar(r.nome), telefone(r.telefone), limpar(r.email), limpar(r.cidade),
    limpar(r.bairro), consentimento, limpar(r.versaoTermo), agora, agora, somarDenuncias]);
}

function emailNovaDenuncia(r, numero, pasta) {
  const d = r.denunciante || {};
  const e = r.endereco || {};
  const rotulos = (r.danos || []).map(function (x) { return limpar(x.rotulo); });
  const arquivos = [];
  const it = pasta.getFiles();
  while (it.hasNext()) {
    const f = it.next();
    if (!/^mini_/.test(f.getName())) arquivos.push(f);
  }
  arquivos.sort(function (a, b) { return a.getName().localeCompare(b.getName()); });
  const anexos = [];
  let total = 0;
  let faltaram = false;
  arquivos.forEach(function (f) {
    const tamanho = f.getSize();
    if (total + tamanho <= LIMITE_ANEXOS) {
      const nome = /\.png$/i.test(f.getName()) ? 'denuncia_' + numero + '_' + f.getName() : f.getName();
      anexos.push(f.getBlob().setName(nome));
      total += tamanho;
    } else {
      faltaram = true;
    }
  });
  const lat = Number(r.latitude).toFixed(6);
  const lng = Number(r.longitude).toFixed(6);
  const local = [limpar(e.rua), limpar(e.bairro), [limpar(e.cidade), limpar(e.uf)].filter(String).join(' – ')]
    .filter(String).join(', ');
  const corpo = [
    'Nova denúncia ambiental registrada pelo aplicativo EcoDenúncia.',
    '',
    'Denúncia nº: ' + numero,
    'Data/hora: ' + Utilities.formatDate(data(r.dataHora), Session.getScriptTimeZone(), 'dd/MM/yyyy HH:mm:ss'),
    '',
    'LOCAL',
    'Endereço aproximado: ' + (local || '(não identificado)'),
    'Coordenadas: ' + lat + ', ' + lng,
    'Ver no mapa: https://www.google.com/maps/search/?api=1&query=' + lat + ',' + lng,
    '',
    'CLASSIFICAÇÃO',
    'Danos: ' + rotulos.join(', ') + (r.outroDano ? ' (outro: ' + limpar(r.outroDano) + ')' : ''),
    'Gravidade: ' + limpar(r.gravidade),
    'Descrição: ' + (limpar(r.descricao, 3000) || '(sem descrição)'),
    '',
    'DENUNCIANTE (dados pessoais protegidos pela LGPD — uso restrito)',
    'Nome: ' + limpar(d.nome),
    'Telefone: ' + (limpar(d.telefone) || '(não informado)'),
    'E-mail: ' + (limpar(d.email) || '(não informado)'),
    'Cidade/bairro: ' + [limpar(d.bairro), limpar(d.cidade)].filter(String).join(', '),
    '',
    'Fotos e planilha: ' + pasta.getUrl(),
    faltaram ? '(Alguns anexos não couberam no e-mail: veja todos na pasta acima.)' : '',
  ].join('\n');
  MailApp.sendEmail({
    to: principal(),
    subject: '[EcoDenúncia] Denúncia nº ' + numero + ' – ' + rotulos.join(', '),
    name: 'EcoDenúncia',
    body: corpo,
    attachments: anexos,
  });
}

function pastaDaDenuncia(uid) {
  const raiz = DriveApp.getFolderById(props().getProperty('PASTA_ID'));
  const denuncias = subpasta(raiz, 'Denúncias');
  return subpasta(denuncias, uid);
}

function subpasta(pai, nome) {
  const it = pai.getFoldersByName(nome);
  return it.hasNext() ? it.next() : pai.createFolder(nome);
}

function primeiroArquivo(pasta, nome) {
  const it = pasta.getFilesByName(nome);
  return it.hasNext() ? it.next() : null;
}

let _planilha = null;
function aba(chave) {
  if (!_planilha) {
    const id = props().getProperty('PLANILHA_ID');
    if (!id) falha('nao_configurada', 'Execute a função "configurar" no editor do Apps Script.');
    _planilha = SpreadsheetApp.openById(id);
  }
  return _planilha.getSheetByName(NOMES[chave]) || garantirAba(_planilha, NOMES[chave], CABECALHOS[chave]);
}

function linhas(chave) {
  return aba(chave).getDataRange().getValues().slice(1).filter(function (l) { return l.join('') !== ''; });
}

function comTrava(funcao) {
  const trava = LockService.getScriptLock();
  trava.waitLock(30000);
  try { return funcao(); } finally { trava.releaseLock(); }
}

function props() { return PropertiesService.getScriptProperties(); }
function principal() { return String(props().getProperty('ADMIN_PRINCIPAL') || '').toLowerCase(); }

function json(objeto) {
  return ContentService.createTextOutput(JSON.stringify(objeto)).setMimeType(ContentService.MimeType.JSON);
}

function falha(codigo, mensagem) {
  const e = new Error(mensagem || codigo);
  e.codigo = codigo;
  throw e;
}

function exigir(r, campos) {
  campos.forEach(function (c) {
    if (r[c] === undefined || r[c] === null || r[c] === '') falha('requisicao_invalida', 'Campo obrigatório ausente: ' + c);
  });
}

function validarUid(uid) {
  if (!/^[0-9a-f-]{36}$/i.test(String(uid))) falha('requisicao_invalida', 'Identificador inválido.');
}

/** Texto limpo e seguro para a planilha (evita fórmulas maliciosas começando com =, +, -, @). */
function limpar(v, max) {
  let s = String(v === undefined || v === null ? '' : v).trim().slice(0, max || 500);
  if (/^[=+\-@]/.test(s)) s = "'" + s;
  return s;
}

function telefone(v) {
  const s = limpar(v);
  return s ? "'" + s.replace(/^'/, '') : '';
}

function texto(v) { return v === undefined || v === null ? '' : String(v); }
function normEmail(v) { return String(v || '').trim().toLowerCase(); }
function nomeSeguro(v) { return String(v || 'arquivo').replace(/[^\w.\-]/g, '_').slice(0, 80); }
function num(v) { const n = Number(v); return isFinite(n) ? n : ''; }
function data(v) { const n = Number(v); return isFinite(n) && n > 0 ? new Date(n) : new Date(); }

function ms(v) {
  if (v instanceof Date) return v.getTime();
  if (!v) return 0;
  const t = new Date(v).getTime();
  return isNaN(t) ? 0 : t;
}

function hash(s) {
  const bytes = Utilities.computeDigest(Utilities.DigestAlgorithm.SHA_256, s, Utilities.Charset.UTF_8);
  return bytes.map(function (b) { return ('0' + (b & 0xff).toString(16)).slice(-2); }).join('');
}
