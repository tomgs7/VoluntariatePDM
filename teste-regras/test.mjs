// Testes das regras do Firestore (firestore.rules) no emulador. Correr com: npm install && npm test
// Cada escrita imita a que a app faz (NeedRepository / AuthRepository).
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import { doc, setDoc, getDoc, getDocs, collection, query, orderBy, updateDoc, writeBatch,
  increment, arrayUnion, arrayRemove, serverTimestamp, Timestamp, setLogLevel } from 'firebase/firestore';
setLogLevel('silent'); // os "negado" esperados não enchem o ecrã de erros
import fs from 'fs';

const env = await initializeTestEnvironment({ projectId: 'demo-voluntariate',
  firestore: { rules: fs.readFileSync('../firestore.rules', 'utf8'), host: '127.0.0.1', port: 8085 } });
const db = (uid) => env.authenticatedContext(uid).firestore();
const inst = db('inst'), inst2 = db('inst2'), ana = db('ana'), rui = db('rui');
let n = 0;
const ok = async (t, p) => { await assertSucceeds(p); console.log('OK permitido:', t); n++; };
const no = async (t, p) => { await assertFails(p); console.log('OK negado:   ', t); n++; };

// ---------- contas ----------
const user = (nome, tipo, extra = {}) => ({ nome, email: nome + '@t.pt', tipo, causas: [],
  horasConfirmadas: 0.0, participacoes: 0, morada: null, descricao: null, verificada: false, ...extra });
await no('conta com selo verificada', setDoc(doc(ana, 'users/ana'), user('Ana', 'voluntario', { verificada: true })));
await no('conta com tipo inventado', setDoc(doc(ana, 'users/ana'), user('Ana', 'admin')));
await no('conta já com horas', setDoc(doc(ana, 'users/ana'), user('Ana', 'voluntario', { horasConfirmadas: 50 })));
await ok('Ana regista-se', setDoc(doc(ana, 'users/ana'), user('Ana', 'voluntario')));
await ok('Rui regista-se', setDoc(doc(rui, 'users/rui'), user('Rui', 'voluntario')));
await ok('instituição regista-se', setDoc(doc(inst, 'users/inst'), user('Banco', 'instituicao')));
await ok('instituição 2 regista-se', setDoc(doc(inst2, 'users/inst2'), user('Canil', 'instituicao')));
await no('Ana dá a si o selo verificada', updateDoc(doc(ana, 'users/ana'), { verificada: true }));
await no('Ana muda de tipo', updateDoc(doc(ana, 'users/ana'), { tipo: 'instituicao' }));
await no('Ana dá horas a si própria', updateDoc(doc(ana, 'users/ana'), { horasConfirmadas: 99 }));
await ok('Ana muda as causas', updateDoc(doc(ana, 'users/ana'), { causas: ['Animais'] }));

// ---------- necessidades ----------
const agora = Date.now(), H = 3600e3;
const need = (dono, inicio, fim, extra = {}) => ({ titulo: 'Caixas', descricao: '', categoria: 'Alimentar',
  local: 'Covilhã', instituicaoId: dono, instituicaoNome: 'Banco', inicio: Timestamp.fromMillis(inicio),
  fim: Timestamp.fromMillis(fim), vagas: 2, inscritos: 0, inscritosUids: [], urgente: false,
  estado: 'aberta', criadaEm: Timestamp.now(), ...extra });
await no('voluntário publica necessidade', setDoc(doc(ana, 'needs/x'), need('ana', agora - H, agora + H)));
await no('instituição publica em nome de outra', setDoc(doc(inst, 'needs/x'), need('inst2', agora - H, agora + H)));
await ok('instituição publica n1 (daqui a 1 h, 2 h)', setDoc(doc(inst, 'needs/n1'), need('inst', agora + H, agora + 3 * H)));
await ok('instituição publica n2 (amanhã)', setDoc(doc(inst, 'needs/n2'), need('inst', agora + 24 * H, agora + 26 * H)));
await no('outra instituição edita n1', updateDoc(doc(inst2, 'needs/n1'), { titulo: 'x' }));

// ---------- inscrições (NeedRepository.signUp / cancelSignup) ----------
const signup = (nome) => ({ nome, inscritoEm: Timestamp.now(), presenca: 'pendente', horas: 0.0, checkinEm: null, qrToken: null });
const inscrever = (d, uid, needId, s = signup(uid), extra = {}) => { const b = writeBatch(d);
  b.update(doc(d, `needs/${needId}`), { inscritos: increment(1), inscritosUids: arrayUnion(uid), ...extra });
  b.set(doc(d, `needs/${needId}/signups/${uid}`), s); return b.commit(); };
const cancelar = (d, uid, needId) => { const b = writeBatch(d);
  b.update(doc(d, `needs/${needId}`), { inscritos: increment(-1), inscritosUids: arrayRemove(uid) });
  b.delete(doc(d, `needs/${needId}/signups/${uid}`)); return b.commit(); };
await no('inscrição já com presença', inscrever(ana, 'ana', 'n1', { ...signup('Ana'), presenca: 'confirmada' }));
await no('inscrição com horas', inscrever(ana, 'ana', 'n1', { ...signup('Ana'), horas: 5 }));
await no('inscrição já com check-in', inscrever(ana, 'ana', 'n1', { ...signup('Ana'), checkinEm: Timestamp.now() }));
await no('inscrição sem ocupar vaga', setDoc(doc(ana, 'needs/n1/signups/ana'), signup('Ana')));
await no('ocupar vaga sem inscrição', updateDoc(doc(ana, 'needs/n1'), { inscritos: increment(1), inscritosUids: arrayUnion('ana') }));
await no('Rui mete a Ana na lista', updateDoc(doc(rui, 'needs/n1'), { inscritos: increment(1), inscritosUids: arrayUnion('ana') }));
await no('contador diferente da lista', inscrever(ana, 'ana', 'n1', signup('Ana'), { inscritos: 0 }));
await ok('Ana inscreve-se em n1', inscrever(ana, 'ana', 'n1'));
await ok('Rui inscreve-se em n1', inscrever(rui, 'rui', 'n1'));
await no('acima das vagas', inscrever(inst2, 'inst2', 'n1'));
await no('Rui tira a Ana da lista', updateDoc(doc(rui, 'needs/n1'), { inscritos: increment(-1), inscritosUids: arrayRemove('ana') }));
await ok('Rui inscreve-se em n2', inscrever(rui, 'rui', 'n2'));
await ok('Rui cancela n2', cancelar(rui, 'rui', 'n2'));
await ok('Rui volta a inscrever-se em n2', inscrever(rui, 'rui', 'n2'));
await ok('instituição publica n3 (a decorrer) e n4 (fechada)', (async () => {
  await setDoc(doc(inst, 'needs/n3'), need('inst', agora - H, agora + H));
  await setDoc(doc(inst, 'needs/n4'), need('inst', agora + 24 * H, agora + 26 * H, { estado: 'fechada' }));
})());
await no('inscrever-se numa ação que já começou', inscrever(ana, 'ana', 'n3'));
await no('inscrever-se com as inscrições fechadas', inscrever(ana, 'ana', 'n4'));
await ok('n1 começa (a instituição acerta a hora)', updateDoc(doc(inst, 'needs/n1'),
  { inicio: Timestamp.fromMillis(agora - H), fim: Timestamp.fromMillis(agora + H) }));

// ---------- leitura das inscrições e do código do QR ----------
await no('Rui lê a inscrição da Ana', getDoc(doc(rui, 'needs/n1/signups/ana')));
await no('Rui lista as inscrições', getDocs(query(collection(rui, 'needs/n1/signups'), orderBy('inscritoEm'))));
await ok('Ana lê a sua inscrição', getDoc(doc(ana, 'needs/n1/signups/ana')));
await ok('instituição lista as inscrições', getDocs(query(collection(inst, 'needs/n1/signups'), orderBy('inscritoEm'))));
await no('voluntário lê o código do QR', getDoc(doc(ana, 'needs/n1/privado/qr')));
await no('voluntário cria o código do QR', setDoc(doc(ana, 'needs/n1/privado/qr'), { token: 'meu' }));
await no('outra instituição lê o código', getDoc(doc(inst2, 'needs/n1/privado/qr')));
await ok('instituição cria os códigos', (async () => {
  await setDoc(doc(inst, 'needs/n1/privado/qr'), { token: 'SEGREDO' });
  await setDoc(doc(inst, 'needs/n2/privado/qr'), { token: 'T2' });
})());

// ---------- presença pelo QR (NeedRepository.checkIn) ----------
const checkin = (d, uid, needId, token, horas = 2, extraUser = {}) => { const b = writeBatch(d);
  b.update(doc(d, `needs/${needId}/signups/${uid}`), { presenca: 'confirmada', horas, checkinEm: serverTimestamp(), qrToken: token });
  b.update(doc(d, `users/${uid}`), { horasConfirmadas: increment(horas), participacoes: increment(1), ultimaConfirmacao: needId, ...extraUser });
  return b.commit(); };
await no('QR com código errado', checkin(ana, 'ana', 'n1', 'ERRADO'));
await no('QR a dar 10 h numa ação de 2 h', checkin(ana, 'ana', 'n1', 'SEGREDO', 10));
await no('perfil soma mais horas do que a inscrição', checkin(ana, 'ana', 'n1', 'SEGREDO', 2, { horasConfirmadas: increment(50) }));
await no('horas sem marcar presença', updateDoc(doc(ana, 'users/ana'), { horasConfirmadas: increment(2), participacoes: increment(1), ultimaConfirmacao: 'n1' }));
await no('check-in com hora inventada', updateDoc(doc(ana, 'needs/n1/signups/ana'), { presenca: 'confirmada', horas: 2, checkinEm: Timestamp.fromMillis(0), qrToken: 'SEGREDO' }));
await no('Rui marca a presença da Ana', checkin(rui, 'ana', 'n1', 'SEGREDO'));
await no('instituição marca a presença à mão', updateDoc(doc(inst, 'needs/n1/signups/ana'), { presenca: 'confirmada', horas: 2 }));
await no('Rui dá horas à Ana', updateDoc(doc(rui, 'users/ana'), { horasConfirmadas: increment(2), participacoes: increment(1), ultimaConfirmacao: 'n1' }));
await ok('Ana lê o QR certo: presença + 2 h', checkin(ana, 'ana', 'n1', 'SEGREDO'));
await no('ler o QR outra vez', checkin(ana, 'ana', 'n1', 'SEGREDO'));
await no('cancelar depois da presença', cancelar(ana, 'ana', 'n1'));
const a = (await getDoc(doc(ana, 'users/ana'))).data();
if (a.horasConfirmadas !== 2 || a.participacoes !== 1) throw new Error('contadores errados: ' + JSON.stringify(a));
console.log('   Ana ficou com', a.horasConfirmadas, 'h e', a.participacoes, 'participação');
await no('check-in antes de a ação começar', checkin(rui, 'rui', 'n2', 'T2'));
await ok('instituição cancela n1', updateDoc(doc(inst, 'needs/n1'), { estado: 'cancelada', motivoCancelamento: 'chuva' }));
await no('check-in numa ação cancelada', checkin(rui, 'rui', 'n1', 'SEGREDO'));

// ---------- avisos ----------
await ok('instituição avisa a Ana', setDoc(doc(inst, 'notifications/a1'), { paraUid: 'ana', titulo: 't', texto: 'x', needId: 'n1', criadaEm: Timestamp.now(), lida: false }));
await no('Rui lê o aviso da Ana', getDoc(doc(rui, 'notifications/a1')));
await no('Ana muda o texto do aviso', updateDoc(doc(ana, 'notifications/a1'), { texto: 'y' }));
await ok('Ana marca o aviso como lido', updateDoc(doc(ana, 'notifications/a1'), { lida: true }));

console.log(`\n${n} testes passaram`);
await env.cleanup();
process.exit(0);
