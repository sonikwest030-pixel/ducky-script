package com.example.device

/**
 * Serves the standalone Cyberpunk web portal HTML page rendered cleanly using DOM APIs
 * (createElement + textContent only; no innerHTML with dynamic data).
 */
object PortalWebPageHtml {
    fun buildHtml(): String = """
<!DOCTYPE html>
<html lang="ru">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>DuckyScript Studio • Веб-портал</title>
<style>
  :root {
    --bg: #07090f; --panel: #101626; --card: #151d32; --border: #283556;
    --cyan: #00e5ff; --violet: #9d4edd; --green: #00e676; --amber: #ffab40;
    --crimson: #ff3d71; --text: #eef2ff; --muted: #8b9bb8;
  }
  * { box-sizing: border-box; font-family: system-ui, -apple-system, Segoe UI, Roboto, sans-serif; }
  body { margin: 0; background: var(--bg); color: var(--text); }
  header {
    background: var(--panel); border-bottom: 1px solid var(--border);
    padding: 14px 18px; display: flex; flex-wrap: wrap; align-items: center;
    justify-content: space-between; gap: 10px;
  }
  .brand { font-weight: 800; font-size: 18px; color: var(--cyan); letter-spacing: 0.4px; }
  .pill {
    font-size: 12px; padding: 5px 10px; border-radius: 999px;
    background: #1b2440; border: 1px solid var(--border); color: var(--muted);
  }
  .pill.ok { color: var(--green); border-color: var(--green); }
  .pill.wait { color: var(--amber); border-color: var(--amber); }
  nav {
    display: flex; gap: 8px; padding: 10px 18px; background: #0c101b;
    border-bottom: 1px solid var(--border); overflow-x: auto;
  }
  .tab {
    background: var(--card); color: var(--muted); border: 1px solid var(--border);
    padding: 8px 14px; border-radius: 10px; cursor: pointer; font-weight: 600;
  }
  .tab.active { color: #07090f; background: var(--cyan); border-color: var(--cyan); }
  main { max-width: 980px; margin: 18px auto; padding: 0 14px 40px; }
  .card {
    background: var(--panel); border: 1px solid var(--border);
    border-radius: 14px; padding: 16px; margin-bottom: 14px;
  }
  h2 { margin: 0 0 10px; font-size: 17px; color: var(--text); }
  p.sub { margin: 0 0 12px; font-size: 13px; color: var(--muted); }
  .row { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
  input[type="text"], input[type="password"], textarea {
    background: var(--bg); color: var(--text); border: 1px solid var(--border);
    border-radius: 10px; padding: 10px 12px; font-size: 14px; outline: none;
  }
  input[type="text"]:focus, textarea:focus { border-color: var(--cyan); }
  button {
    background: var(--cyan); color: #07090f; border: none; border-radius: 10px;
    padding: 10px 15px; font-weight: 700; cursor: pointer; font-size: 14px;
  }
  button.secondary {
    background: var(--card); color: var(--text); border: 1px solid var(--border);
  }
  button.violet { background: var(--violet); color: var(--text); }
  button.green { background: var(--green); color: #07090f; }
  button:disabled { opacity: 0.5; cursor: not-allowed; }
  .dropzone {
    border: 2px dashed var(--border); border-radius: 12px; padding: 20px;
    text-align: center; background: #0a0e18; margin-bottom: 12px;
  }
  .dropzone.over { border-color: var(--cyan); background: #0d182b; }
  .file-item {
    display: flex; align-items: center; justify-content: space-between; gap: 10px;
    background: var(--card); border: 1px solid var(--border);
    border-radius: 10px; padding: 10px 12px; margin-top: 8px;
  }
  .file-name { font-weight: 600; word-break: break-all; }
  .file-meta { font-size: 12px; color: var(--muted); margin-top: 2px; }
  .screen-wrap {
    position: relative; background: #04060b; border: 1px solid var(--border);
    border-radius: 12px; overflow: hidden; min-height: 280px;
    display: flex; align-items: center; justify-content: center;
  }
  .screen-wrap img {
    max-width: 100%; max-height: 70vh; display: block; cursor: crosshair; user-select: none;
  }
  .live-box {
    background: #04060b; border: 1px solid var(--cyan); border-radius: 10px;
    padding: 14px; min-height: 150px; white-space: pre-wrap; word-break: break-word;
    font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; font-size: 15px;
    color: var(--green);
  }
  .pin-overlay {
    background: rgba(7,9,15,0.92); position: fixed; inset: 0; z-index: 99;
    display: none; align-items: center; justify-content: center; padding: 16px;
  }
  .hidden { display: none !important; }
</style>
</head>
<body>
<header>
  <div class="brand">DuckyScript Studio • Веб-портал</div>
  <div class="row">
    <span id="connPill" class="pill">Подключение...</span>
    <span id="ctrlPill" class="pill">Только просмотр</span>
  </div>
</header>

<nav>
  <button class="tab active" data-tab="files" id="tabBtnFiles">Файлы</button>
  <button class="tab" data-tab="screen" id="tabBtnScreen">Экран и управление</button>
  <button class="tab" data-tab="live" id="tabBtnLive">Живой текст</button>
</nav>

<main>
  <!-- FILES TAB -->
  <section id="panelFiles">
    <div class="card">
      <h2>Передача файлов на телефон и с телефона</h2>
      <p class="sub">Выберите файлы или перетащите их сюда, чтобы мгновенно отправить на смартфон, либо скачайте расшаренные файлы ниже.</p>
      <div id="dropZone" class="dropzone">
        <input type="file" id="fileInput" multiple style="margin-bottom:10px;" />
        <div class="row" style="justify-content:center;">
          <button id="uploadBtn">Отправить на телефон</button>
        </div>
        <div id="uploadStatus" class="file-meta" style="margin-top:8px;"></div>
      </div>
      <h2>Доступные файлы</h2>
      <div id="fileList"><div class="file-meta">Загрузка списка...</div></div>
    </div>
  </section>

  <!-- SCREEN + CONTROL REQUEST TAB -->
  <section id="panelScreen" class="hidden">
    <div class="card">
      <h2>Трансляция экрана и запрос управления</h2>
      <p class="sub">Экран отображается, когда на телефоне включён показ. Чтобы нажимать на экран или отправлять команды, запросите доступ — владелец телефона должен нажать «Разрешить».</p>
      <div class="row" style="margin-bottom:12px;">
        <input type="text" id="deviceNameInput" placeholder="Название вашего устройства (напр. Ноутбук)" style="flex:1; min-width:200px;" />
        <button id="requestCtrlBtn" class="violet">Запросить доступ управления</button>
      </div>
      <div id="ctrlMessage" class="file-meta" style="margin-bottom:10px;"></div>

      <div id="controlKeysBar" class="row hidden" style="margin-bottom:10px;">
        <button class="secondary" data-key="ESC">Esc</button>
        <button class="secondary" data-key="TAB">Tab</button>
        <button class="secondary" data-key="SPACE">Пробел</button>
        <button class="secondary" data-key="ENTER">Enter</button>
        <button class="secondary" data-key="BACKSPACE">Backspace</button>
        <button class="secondary" data-key="VOL_DOWN">Громк. −</button>
        <button class="secondary" data-key="VOL_UP">Громк. +</button>
      </div>

      <div class="screen-wrap">
        <img id="screenImg" alt="Экран устройства" class="hidden" />
        <div id="screenPlaceholder" class="file-meta" style="padding:24px; text-align:center;">
          Показ экрана сейчас выключен на телефоне. Включите его во вкладке «Веб-сайт».
        </div>
      </div>
    </div>
  </section>

  <!-- LIVE TYPED TEXT SYNC TAB -->
  <section id="panelLive" class="hidden">
    <div class="card">
      <h2>Живой ввод: что пишут на телефоне — сразу видно здесь</h2>
      <p class="sub">Синхронизация в реальном времени из вкладки «Живой ввод». Если доступ управления разрешён, вы тоже можете отправлять текст обратно.</p>
      <div id="liveTextBox" class="live-box">(Ожидание ввода текста...)</div>
      <div id="sendBackRow" class="row hidden" style="margin-top:12px;">
        <input type="text" id="remoteTextInput" placeholder="Написать на телефон / в активный HID..." style="flex:1;" />
        <button id="sendRemoteTextBtn" class="green">Отправить</button>
      </div>
    </div>
  </section>
</main>

<div id="pinOverlay" class="pin-overlay">
  <div class="card" style="max-width:360px; width:100%;">
    <h2>Введите PIN-код доступа</h2>
    <p class="sub">На телефоне включена защита портала PIN-кодом.</p>
    <div class="row">
      <input type="password" id="pinInput" placeholder="4 цифры" style="flex:1;" />
      <button id="pinSubmitBtn">Войти</button>
    </div>
    <div id="pinErr" class="file-meta" style="color:var(--crimson); margin-top:8px;"></div>
  </div>
</div>

<script>
(function() {
  let portalPin = localStorage.getItem('ducky_pin') || '';
  let requestId = sessionStorage.getItem('ducky_req_id') || '';
  let controlToken = sessionStorage.getItem('ducky_ctrl_token') || '';
  let activeTab = 'files';
  let screenTimer = null;

  const connPill = document.getElementById('connPill');
  const ctrlPill = document.getElementById('ctrlPill');
  const fileListEl = document.getElementById('fileList');
  const screenImg = document.getElementById('screenImg');
  const screenPlaceholder = document.getElementById('screenPlaceholder');
  const liveTextBox = document.getElementById('liveTextBox');
  const ctrlMsg = document.getElementById('ctrlMessage');
  const controlKeysBar = document.getElementById('controlKeysBar');
  const sendBackRow = document.getElementById('sendBackRow');
  const pinOverlay = document.getElementById('pinOverlay');

  function headers(extra) {
    const h = Object.assign({}, extra || {});
    if (portalPin) h['X-Portal-Pin'] = portalPin;
    if (controlToken) h['Authorization'] = 'Bearer ' + controlToken;
    return h;
  }

  function switchTab(tab) {
    activeTab = tab;
    document.getElementById('panelFiles').classList.toggle('hidden', tab !== 'files');
    document.getElementById('panelScreen').classList.toggle('hidden', tab !== 'screen');
    document.getElementById('panelLive').classList.toggle('hidden', tab !== 'live');
    document.querySelectorAll('nav .tab').forEach(b => {
      b.classList.toggle('active', b.getAttribute('data-tab') === tab);
    });
  }

  document.querySelectorAll('nav .tab').forEach(btn => {
    btn.addEventListener('click', () => switchTab(btn.getAttribute('data-tab')));
  });

  function formatBytes(b) {
    if (b < 1024) return b + ' Б';
    if (b < 1048576) return (b / 1024).toFixed(1) + ' КБ';
    return (b / 1048576).toFixed(2) + ' МБ';
  }

  function renderFiles(files) {
    while (fileListEl.firstChild) fileListEl.removeChild(fileListEl.firstChild);
    if (!files || !files.length) {
      const empty = document.createElement('div');
      empty.className = 'file-meta';
      empty.textContent = 'Пока нет расшаренных файлов.';
      fileListEl.appendChild(empty);
      return;
    }
    files.forEach(f => {
      const item = document.createElement('div');
      item.className = 'file-item';
      const left = document.createElement('div');
      const name = document.createElement('div');
      name.className = 'file-name';
      name.textContent = f.name;
      const meta = document.createElement('div');
      meta.className = 'file-meta';
      meta.textContent = formatBytes(f.size) + (f.fromVisitor ? ' • Загружен с сайта' : ' • С телефона');
      left.appendChild(name);
      left.appendChild(meta);

      const link = document.createElement('a');
      link.href = '/api/download?id=' + encodeURIComponent(f.id) + (portalPin ? '&pin=' + encodeURIComponent(portalPin) : '');
      link.setAttribute('download', f.name);
      const dlBtn = document.createElement('button');
      dlBtn.className = 'secondary';
      dlBtn.textContent = 'Скачать';
      link.appendChild(dlBtn);

      item.appendChild(left);
      item.appendChild(link);
      fileListEl.appendChild(item);
    });
  }

  async function pollState() {
    try {
      const url = '/api/state' + (requestId ? ('?requestId=' + encodeURIComponent(requestId)) : '');
      const res = await fetch(url, { headers: headers() });
      if (res.status === 401) {
        pinOverlay.style.display = 'flex';
        connPill.textContent = 'Требуется PIN';
        connPill.className = 'pill wait';
        return;
      }
      pinOverlay.style.display = 'none';
      const data = await res.json();
      connPill.textContent = 'Связь активна';
      connPill.className = 'pill ok';

      renderFiles(data.files || []);
      liveTextBox.textContent = data.liveText ? data.liveText : '(Ожидание ввода текста...)';

      if (data.controlStatus === 'APPROVED' && data.controlToken) {
        controlToken = data.controlToken;
        sessionStorage.setItem('ducky_ctrl_token', controlToken);
      } else if (data.controlStatus === 'DENIED' || data.controlStatus === 'REVOKED' || (controlToken && !data.tokenValid)) {
        controlToken = '';
        sessionStorage.removeItem('ducky_ctrl_token');
      }

      if (controlToken && data.tokenValid) {
        ctrlPill.textContent = 'Управление разрешено';
        ctrlPill.className = 'pill ok';
        ctrlMsg.textContent = 'Доступ управления одобрен владельцем телефона!';
        controlKeysBar.classList.remove('hidden');
        sendBackRow.classList.remove('hidden');
      } else if (data.controlStatus === 'PENDING') {
        ctrlPill.textContent = 'Ожидание ответа...';
        ctrlPill.className = 'pill wait';
        ctrlMsg.textContent = 'Запрос отправлен на экран телефона. Подтвердите там «Разрешить».';
        controlKeysBar.classList.add('hidden');
        sendBackRow.classList.add('hidden');
      } else {
        ctrlPill.textContent = 'Только просмотр';
        ctrlPill.className = 'pill';
        controlKeysBar.classList.add('hidden');
        sendBackRow.classList.add('hidden');
      }

      if (data.isScreenSharing) {
        screenPlaceholder.classList.add('hidden');
        screenImg.classList.remove('hidden');
        if (activeTab === 'screen') {
          screenImg.src = '/api/screen.jpg?t=' + Date.now() + (portalPin ? '&pin=' + encodeURIComponent(portalPin) : '');
        }
      } else {
        screenImg.classList.add('hidden');
        screenPlaceholder.classList.remove('hidden');
      }
    } catch (e) {
      connPill.textContent = 'Нет связи';
      connPill.className = 'pill';
    }
  }

  async function uploadFiles(fileList) {
    if (!fileList || !fileList.length) return;
    const statusEl = document.getElementById('uploadStatus');
    for (const file of fileList) {
      statusEl.textContent = 'Отправка: ' + file.name + '...';
      const res = await fetch('/api/upload?name=' + encodeURIComponent(file.name), {
        method: 'POST',
        headers: headers({ 'Content-Type': 'application/octet-stream' }),
        body: file
      });
      if (!res.ok) {
        statusEl.textContent = 'Ошибка загрузки файла ' + file.name;
        return;
      }
    }
    statusEl.textContent = 'Файлы успешно отправлены на телефон!';
    pollState();
  }

  document.getElementById('uploadBtn').addEventListener('click', () => {
    uploadFiles(document.getElementById('fileInput').files);
  });

  const dz = document.getElementById('dropZone');
  dz.addEventListener('dragover', e => { e.preventDefault(); dz.classList.add('over'); });
  dz.addEventListener('dragleave', () => dz.classList.remove('over'));
  dz.addEventListener('drop', e => {
    e.preventDefault();
    dz.classList.remove('over');
    uploadFiles(e.dataTransfer.files);
  });

  document.getElementById('requestCtrlBtn').addEventListener('click', async () => {
    const devName = document.getElementById('deviceNameInput').value.trim() || 'Браузер ПК';
    const res = await fetch('/api/control/request', {
      method: 'POST',
      headers: headers({ 'Content-Type': 'application/json' }),
      body: JSON.stringify({ deviceName: devName })
    });
    if (res.ok) {
      const data = await res.json();
      requestId = data.requestId || '';
      sessionStorage.setItem('ducky_req_id', requestId);
      ctrlMsg.textContent = 'Запрос отправлен! Нажмите «Разрешить» на телефоне.';
      pollState();
    }
  });

  screenImg.addEventListener('click', async e => {
    if (!controlToken) {
      ctrlMsg.textContent = 'Сначала запросите доступ управления.';
      return;
    }
    const rect = screenImg.getBoundingClientRect();
    const nx = Math.max(0, Math.min(1, (e.clientX - rect.left) / Math.max(1, rect.width)));
    const ny = Math.max(0, Math.min(1, (e.clientY - rect.top) / Math.max(1, rect.height)));
    await fetch('/api/control/touch', {
      method: 'POST',
      headers: headers({ 'Content-Type': 'application/json' }),
      body: JSON.stringify({ x: nx, y: ny, action: 'tap' })
    });
  });

  document.querySelectorAll('#controlKeysBar button[data-key]').forEach(btn => {
    btn.addEventListener('click', async () => {
      if (!controlToken) return;
      await fetch('/api/control/key', {
        method: 'POST',
        headers: headers({ 'Content-Type': 'application/json' }),
        body: JSON.stringify({ key: btn.getAttribute('data-key') })
      });
    });
  });

  document.getElementById('sendRemoteTextBtn').addEventListener('click', async () => {
    if (!controlToken) return;
    const inp = document.getElementById('remoteTextInput');
    const txt = inp.value;
    if (!txt) return;
    inp.value = '';
    await fetch('/api/control/text', {
      method: 'POST',
      headers: headers({ 'Content-Type': 'application/json' }),
      body: JSON.stringify({ text: txt })
    });
    pollState();
  });

  document.getElementById('pinSubmitBtn').addEventListener('click', () => {
    portalPin = document.getElementById('pinInput').value.trim();
    localStorage.setItem('ducky_pin', portalPin);
    pollState();
  });

  pollState();
  screenTimer = setInterval(pollState, 900);
})();
</script>
</body>
</html>
    """.trimIndent()
}
