/* One script for all pages; each block runs only if its page elements exist. */
const $ = s => document.querySelector(s);

/* ---------- HOME: upload ---------- */
(function () {
  const input = $('#fileInput'); if (!input) return;
  const zone = $('#dropzone'), info = $('#fileInfo'), err = $('#clientError'), btn = $('#startBtn');
  const MAX = 10 * 1024 * 1024;
  const size = b => b < 1024 ? b + ' B' : b < 1048576 ? (b / 1024).toFixed(1) + ' KB' : (b / 1048576).toFixed(1) + ' MB';
  function reset() { input.value = ''; info.hidden = true; zone.hidden = false; btn.disabled = true; }
  function show() {
    const f = input.files[0]; if (!f) return reset();
    err.hidden = true;
    const ok = /\.(pdf|txt)$/i.test(f.name);
    if (!ok || f.size === 0 || f.size > MAX) {
      err.textContent = !ok ? 'Only PDF and TXT files are supported.' : f.size === 0 ? 'That file is empty.' : 'File is larger than 10 MB.';
      err.hidden = false; return reset();
    }
    $('#fileName').textContent = f.name; $('#fileSize').textContent = size(f.size);
    info.hidden = false; zone.hidden = true; btn.disabled = false;
  }
  input.addEventListener('change', show);
  $('#removeFile').addEventListener('click', reset);
  ['dragenter', 'dragover'].forEach(e => zone.addEventListener(e, ev => { ev.preventDefault(); zone.classList.add('drag'); }));
  ['dragleave', 'drop'].forEach(e => zone.addEventListener(e, ev => { ev.preventDefault(); zone.classList.remove('drag'); }));
  zone.addEventListener('drop', ev => { input.files = ev.dataTransfer.files; show(); });
  $('#uploadForm').addEventListener('submit', () => { btn.textContent = 'Reading your notes…'; });
})();

/* ---------- CONFIGURE ---------- */
(function () {
  const hidden = $('#numQuestions'); if (!hidden) return;
  const custom = $('#customCount');
  document.querySelectorAll('input[name=countChoice]').forEach(r => r.addEventListener('change', () => {
    const isCustom = r.value === 'custom' && r.checked;
    custom.hidden = !isCustom;
    if (r.checked && !isCustom) hidden.value = r.value;
    if (isCustom) { custom.focus(); hidden.value = custom.value || 10; }
  }));
  custom.addEventListener('input', () => { hidden.value = Math.max(1, Math.min(50, parseInt(custom.value) || 1)); });
  $('#configForm').addEventListener('submit', () => { $('#genBtn').disabled = true; $('#genBtn').textContent = 'Generating…'; });
})();

/* ---------- QUIZ ---------- */
(function () {
  if (typeof QUIZ === 'undefined' || !$('#qText')) return;
  const answers = QUIZ.map(() => ''); let cur = 0;
  const grid = $('#navGrid');
  QUIZ.forEach((_, i) => { const b = document.createElement('button'); b.type = 'button'; b.textContent = i + 1; b.onclick = () => go(i); grid.appendChild(b); });
  const labels = { MCQ: 'MULTIPLE CHOICE', FILL: 'FILL IN THE BLANK', SHORT: 'SHORT ANSWER' };

  function go(i) { cur = i; render(); }
  function render() {
    const q = QUIZ[cur], area = $('#answerArea'); area.innerHTML = '';
    $('#qCounter').textContent = `Question ${cur + 1} of ${QUIZ.length}`;
    $('#qType').textContent = labels[q.type]; $('#qText').textContent = q.text;
    if (q.type === 'MCQ') {
      q.options.forEach((opt, k) => {
        const b = document.createElement('button'); b.type = 'button';
        b.className = 'option' + (answers[cur] === opt ? ' sel' : '');
        b.innerHTML = '<b>' + 'ABCD'[k] + '</b>'; b.append(opt);
        b.onclick = () => { answers[cur] = opt; render(); };
        area.appendChild(b);
      });
    } else {
      const el = document.createElement(q.type === 'SHORT' ? 'textarea' : 'input');
      if (q.type === 'FILL') el.type = 'text';
      el.placeholder = q.type === 'SHORT' ? 'Write your answer…' : 'Type the missing word…';
      el.value = answers[cur];
      el.oninput = () => { answers[cur] = el.value; refresh(); };
      area.appendChild(el); el.focus();
    }
    $('#prevBtn').disabled = cur === 0;
    $('#nextBtn').disabled = cur === QUIZ.length - 1;
    refresh();
  }
  function refresh() {
    const done = answers.filter(a => a.trim()).length;
    $('#answeredCount').textContent = `${done} of ${QUIZ.length} answered`;
    $('#bar').style.width = (done / QUIZ.length * 100) + '%';
    [...grid.children].forEach((b, i) => { b.className = (answers[i].trim() ? 'done ' : '') + (i === cur ? 'cur' : ''); });
  }
  $('#prevBtn').onclick = () => go(cur - 1);
  $('#nextBtn').onclick = () => go(cur + 1);

  const dlg = $('#confirmDlg');
  $('#submitBtn').onclick = () => {
    const left = answers.filter(a => !a.trim()).length;
    $('#confirmText').textContent = left ? `You have ${left} unanswered question${left > 1 ? 's' : ''}. Submit anyway?` : 'All questions are answered. Ready to see your results?';
    dlg.showModal();
  };
  $('#cancelSubmit').onclick = () => dlg.close();
  $('#confirmSubmit').onclick = () => {
    const form = $('#submitForm'); form.innerHTML = '';
    answers.forEach(a => { const i = document.createElement('input'); i.type = 'hidden'; i.name = 'answers'; i.value = a; form.appendChild(i); });
    form.submit();
  };
  render();
})();
