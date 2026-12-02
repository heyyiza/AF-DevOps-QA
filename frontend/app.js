const API = '/api';
const POLL_MS = 2000;

const $ = (id) => document.getElementById(id);
const STATUS_LABEL = {
  PENDING: 'Na fila',
  PROCESSING: 'Treinando',
  COMPLETED: 'Concluido',
  FAILED: 'Falhou',
};

function setPill(el, up, text) {
  el.className = 'pill ' + (up ? 'up' : 'down');
  el.lastChild.textContent = ' ' + text;
}

async function checkHealth() {
  // API (gateway -> training-service)
  try {
    const r = await fetch(`${API}/treinamentos`, { cache: 'no-store' });
    setPill($('pill-api'), r.ok, r.ok ? 'API no ar' : 'API com erro');
  } catch {
    setPill($('pill-api'), false, 'API fora do ar');
  }
  // Servico de ML (gateway -> ml-service)
  try {
    const r = await fetch(`${API}/ml/health`, { cache: 'no-store' });
    const body = r.ok ? await r.json() : null;
    const up = !!body && body.status === 'UP';
    setPill($('pill-ml'), up, up ? 'ML no ar' : 'ML fora do ar');
  } catch {
    setPill($('pill-ml'), false, 'ML fora do ar');
  }
}

function fmtDate(iso) {
  return new Date(iso).toLocaleString('pt-BR');
}

function render(items) {
  const list = $('list');
  $('empty').hidden = items.length > 0;
  list.replaceChildren(...items.map((t) => {
    const li = document.createElement('li');
    li.className = 'item ' + t.status.toLowerCase();

    const head = document.createElement('div');
    head.className = 'item-head';
    const name = document.createElement('strong');
    name.textContent = t.modelName;
    const badge = document.createElement('span');
    badge.className = 'badge ' + t.status.toLowerCase();
    badge.textContent = STATUS_LABEL[t.status] || t.status;
    head.append(name, badge);

    const bar = document.createElement('div');
    bar.className = 'bar';
    const fill = document.createElement('div');
    fill.style.width = t.progress + '%';
    bar.append(fill);

    const msg = document.createElement('div');
    msg.className = 'msg';
    let text = `${t.progress}% - ${t.message || ''}`;
    if (t.status === 'COMPLETED' && t.accuracy != null) {
      text += ` (acuracia ${(t.accuracy * 100).toFixed(1)}%)`;
    }
    if (t.status === 'PENDING' && !t.queued) {
      text += ' - aguardando reenvio ao broker';
    }
    msg.textContent = text;

    const meta = document.createElement('div');
    meta.className = 'meta';
    meta.textContent = `${t.requestedBy} - ${fmtDate(t.createdAt)} - id ${t.id.slice(0, 8)}`;

    li.append(head, bar, msg, meta);
    return li;
  }));
  $('updated').textContent = 'Atualizado as ' + new Date().toLocaleTimeString('pt-BR');
}

async function refresh() {
  try {
    const r = await fetch(`${API}/treinamentos`, { cache: 'no-store' });
    if (r.ok) render(await r.json());
  } catch { /* indicador de API ja mostra o problema */ }
}

$('form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const fb = $('feedback');
  fb.className = 'feedback';
  fb.textContent = 'Enviando...';
  try {
    const r = await fetch(`${API}/treinamentos`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        modelName: form.modelName.value.trim(),
        requestedBy: form.requestedBy.value.trim(),
      }),
    });
    if (r.status === 202) {
      const t = await r.json();
      fb.className = 'feedback ok';
      fb.textContent = t.queued
        ? 'Solicitacao aceita e enviada para a fila.'
        : 'Solicitacao aceita! O broker esta indisponivel; ela sera enviada assim que ele voltar.';
      form.modelName.value = '';
      refresh();
    } else {
      fb.className = 'feedback err';
      fb.textContent = 'Nao foi possivel solicitar (HTTP ' + r.status + ').';
    }
  } catch {
    fb.className = 'feedback err';
    fb.textContent = 'API indisponivel. Tente novamente.';
  }
});

checkHealth();
refresh();
setInterval(refresh, POLL_MS);
setInterval(checkHealth, 5000);
