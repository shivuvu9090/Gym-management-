(() => {
  'use strict';

  const D = window.GC_DATA;
  const STORAGE_KEY = 'gymchief_web_state_v1';
  const DAY_MS = D.DAY_MS;

  let state = loadState();
  let activeTab = 'home';
  let memberFilter = 'all';
  let memberSearch = '';
  let moneyFilter = 'all';
  let toastTimer = null;

  function loadState() {
    try {
      const base = D.defaultState();
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return base;
      const p = JSON.parse(raw);
      return {
        ...base,
        ...p,
        profile: {
          ...base.profile,
          ...(p.profile || {}),
          waCloud: { ...base.profile.waCloud, ...(p.profile?.waCloud || {}) },
          waSentLog: p.profile?.waSentLog || {}
        },
        plans: Array.isArray(p.plans) && p.plans.length ? p.plans : base.plans,
        groups: Array.isArray(p.groups) && p.groups.length ? p.groups : base.groups,
        templates: Array.isArray(p.templates) && p.templates.length ? p.templates : base.templates,
        workouts: Array.isArray(p.workouts) && p.workouts.length ? p.workouts : base.workouts,
        diets: Array.isArray(p.diets) && p.diets.length ? p.diets : base.diets,
        products: Array.isArray(p.products) && p.products.length ? p.products : base.products,
        enquiries: Array.isArray(p.enquiries) ? p.enquiries : [],
        doorLogs: Array.isArray(p.doorLogs) ? p.doorLogs : [],
        members: Array.isArray(p.members) ? p.members : [],
        payments: Array.isArray(p.payments) ? p.payments : [],
        expenses: Array.isArray(p.expenses) ? p.expenses : []
      };
    } catch (_) {
      return D.defaultState();
    }
  }

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch (_) {
      showToast('Storage is full — please export JSON backup');
    }
  }

  function esc(v) {
    return String(v ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function uid(prefix = 'id') {
    return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;
  }

  function fmtMoney(n, forceShow = false) {
    if (state.profile.hideAmounts && !forceShow) return '₹••••';
    return '₹' + Math.round(Number(n) || 0).toLocaleString('en-IN');
  }

  function fmtDate(ts) {
    if (!ts) return '-';
    return new Date(ts).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
  }

  function daysLeft(expiryTs) {
    return Math.ceil((expiryTs - Date.now()) / DAY_MS);
  }

  function memberStatus(m) {
    const d = daysLeft(m.expiryDate);
    if (d < 0) return 'expired';
    if (d <= 7) return 'expiring';
    return 'active';
  }

  function memberDue(m) {
    return Math.max(0, (Number(m.totalFee) || 0) - (Number(m.amountPaid) || 0));
  }

  function isThisMonth(ts) {
    const d = new Date(ts);
    const now = new Date();
    return d.getMonth() === now.getMonth() && d.getFullYear() === now.getFullYear();
  }

  function nextMemberCode() {
    const nums = state.members.map((m) => parseInt(m.code, 10)).filter((n) => !isNaN(n));
    return String((nums.length ? Math.max(...nums) : 0) + 1);
  }

  function nextReceiptNo() {
    const yr = new Date().getFullYear();
    const prefix = (state.profile.receiptPrefix || 'GC').toUpperCase();
    return `${prefix}-${yr}-${String(state.payments.length + 1).padStart(3, '0')}`;
  }

  function fillTemplate(body, m) {
    return String(body)
      .replace(/\{name\}/g, m ? m.fullName : 'Member')
      .replace(/\{plan\}/g, m ? m.planName : 'Monthly')
      .replace(/\{expiry\}/g, m ? fmtDate(m.expiryDate) : fmtDate(Date.now()))
      .replace(/\{due\}/g, m ? fmtMoney(memberDue(m), true) : '₹0')
      .replace(/\{gym\}/g, state.profile.gymName || 'our gym');
  }

  function openWhatsApp(rawPhone, message) {
    const digits = String(rawPhone || '').replace(/\D/g, '');
    if (!digits) { showToast('Phone number not set'); return; }
    const full = digits.length === 10 ? `91${digits}` : digits;
    window.open(`https://wa.me/${full}?text=${encodeURIComponent(message)}`, '_blank', 'noopener');
  }

  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add('hidden'), 2600);
  }

  function applyTheme() {
    const theme = state.profile.theme === 'light' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', theme);
    const accObj = D.ACCENTS.find((a) => a.hex.toLowerCase() === (state.profile.accent || '').toLowerCase()) || D.ACCENTS[0];
    document.documentElement.style.setProperty('--accent', accObj.hex);
    document.documentElement.style.setProperty('--accent-pressed', accObj.pressed);
    const meta = document.querySelector('meta[name="theme-color"]');
    if (meta) meta.setAttribute('content', theme === 'light' ? '#F5F6F0' : '#0E1008');
  }

  function openModal(html) {
    document.getElementById('modalBody').innerHTML = html;
    document.getElementById('modalBackdrop').classList.remove('hidden');
  }

  function closeModal() {
    document.getElementById('modalBackdrop').classList.add('hidden');
  }

  function svgIcon(name) {
    const map = {
      eye: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></svg>',
      eyeOff: '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 3l18 18"/><path d="M10.6 10.6a2 2 0 0 0 2.8 2.8"/><path d="M9.9 4.2A10 10 0 0 1 12 4c6.5 0 10 8 10 8a17 17 0 0 1-3.2 4.3"/><path d="M6.6 6.6C3.9 8.4 2 12 2 12s3.5 7 10 7c1.6 0 3-.3 4.3-.9"/></svg>',
      wa: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2"><path d="M21 11.5a8.4 8.4 0 0 1-12.5 7.3L3 20l1.3-5.2A8.5 8.5 0 1 1 21 11.5z"/></svg>',
      pdf: '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><path d="M14 2v6h6M9 15h6M9 11h2"/></svg>',
      chevron: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M9 18l6-6-6-6"/></svg>'
    };
    return map[name] || '';
  }

  const moreModals = window.createMoreModals({
    getState: () => state,
    saveState, esc, uid, fmtMoney, fmtDate, daysLeft, memberStatus, memberDue,
    isThisMonth, nextMemberCode, nextReceiptNo, fillTemplate, openWhatsApp,
    openModal, closeModal, render, showToast, svgIcon,
    openPaymentModal: (id) => openPaymentModal(id)
  });

  function loadSampleMembers() {
    if (state.members.some((m) => m.isSample)) { showToast('Sample members already loaded'); return; }
    const now = Date.now();
    const samples = [
      { fullName: 'Arjun Kulkarni', phone: '9845011223', planName: 'Quarterly', startOff: -25, expOff: 65, totalFee: 2700, amountPaid: 2700, slot: 'Morning', pt: true, method: 'UPI' },
      { fullName: 'Sneha Patil', phone: '9901233445', planName: 'Monthly', startOff: -26, expOff: 4, totalFee: 1000, amountPaid: 1000, slot: 'Evening', pt: false, method: 'Cash' },
      { fullName: 'Rohit Deshmukh', phone: '9740055667', planName: 'Monthly', startOff: -35, expOff: -5, totalFee: 1000, amountPaid: 600, slot: 'Morning', pt: false, method: 'UPI' },
      { fullName: 'Kiran Gowda', phone: '9611223344', planName: 'Half Yearly', startOff: -10, expOff: 170, totalFee: 5000, amountPaid: 3500, slot: 'Night', pt: true, method: 'Cash' },
      { fullName: 'Priya Sharma', phone: '9880119988', planName: 'Monthly', startOff: -2, expOff: 28, totalFee: 1000, amountPaid: 1000, slot: 'Afternoon', pt: false, method: 'UPI' }
    ];
    let codeNum = parseInt(nextMemberCode(), 10) || 1;
    samples.forEach((s, idx) => {
      const mId = uid('m');
      state.members.push({
        id: mId, code: String(codeNum++), fullName: s.fullName, phone: s.phone,
        planName: s.planName, startDate: now + s.startOff * DAY_MS, expiryDate: now + s.expOff * DAY_MS,
        totalFee: s.totalFee, amountPaid: s.amountPaid, slot: s.slot, pt: s.pt, isSample: true
      });
      if (s.amountPaid > 0) {
        state.payments.unshift({
          id: uid('pay'), memberId: mId, memberName: s.fullName, amount: s.amountPaid,
          date: now - idx * DAY_MS, method: s.method, receipt: nextReceiptNo(), notes: `${s.planName} plan fee`, isSample: true
        });
      }
    });
    if (!state.expenses.some((e) => e.isSample)) {
      state.expenses.unshift({ id: uid('exp'), title: 'Electricity & Cleaning', category: 'Utilities', amount: 2200, date: now - 3 * DAY_MS, isSample: true });
    }
    saveState();
    render();
    showToast('Loaded 5 sample members for demo');
  }

  function clearSampleMembers() {
    state.members = state.members.filter((m) => !m.isSample);
    state.payments = state.payments.filter((p) => !p.isSample);
    state.expenses = state.expenses.filter((e) => !e.isSample);
    saveState();
    render();
    showToast('Sample data cleared');
  }

  function renderTopbar() {
    const titleEl = document.getElementById('topbarTitle');
    const subEl = document.getElementById('topbarSub');
    const actEl = document.getElementById('topbarActions');

    if (activeTab === 'home') {
      titleEl.textContent = state.profile.gymName || 'GymChief';
      subEl.textContent = 'GymChief Web · iPhone & Android';
      actEl.innerHTML = `<button class="icon-btn" id="toggleHideBtn" type="button" aria-label="Toggle privacy">${state.profile.hideAmounts ? svgIcon('eyeOff') : svgIcon('eye')}</button>`;
      document.getElementById('toggleHideBtn').onclick = () => {
        state.profile.hideAmounts = !state.profile.hideAmounts;
        saveState();
        render();
      };
    } else if (activeTab === 'members') {
      titleEl.textContent = 'Members';
      subEl.textContent = `${state.members.length} total members`;
      actEl.innerHTML = '';
    } else if (activeTab === 'money') {
      titleEl.textContent = 'Money';
      subEl.textContent = 'Payments, dues & expenses';
      actEl.innerHTML = `<button class="link-btn" id="topReportsBtn" type="button">Reports</button>`;
      document.getElementById('topReportsBtn').onclick = moreModals.openReportsModal;
    } else {
      titleEl.textContent = 'More';
      subEl.textContent = 'All features, WhatsApp & settings';
      actEl.innerHTML = '';
    }
  }

  function renderHome() {
    const monthRev = state.payments.filter((p) => isThisMonth(p.date)).reduce((s, p) => s + (Number(p.amount) || 0), 0);
    const goal = Math.max(1, Number(state.profile.monthlyGoal) || 60000);
    const pct = Math.min(100, Math.round((monthRev / goal) * 100));
    const activeCount = state.members.filter((m) => memberStatus(m) === 'active').length;
    const expiringMembers = state.members.filter((m) => memberStatus(m) === 'expiring');
    const duesMembers = state.members.filter((m) => memberDue(m) > 0);
    const duesTotal = duesMembers.reduce((s, m) => s + memberDue(m), 0);
    const ptCount = state.members.filter((m) => m.pt).length;
    const hasSample = state.members.some((m) => m.isSample);

    let html = `
      <section class="hero-card">
        <div class="hero-top">
          <div>
            <div class="hero-label">This month collected</div>
            <div class="hero-amount">${esc(fmtMoney(monthRev))}</div>
          </div>
          <span class="pill pill-olive">${pct}% of goal</span>
        </div>
        <div class="hero-goal-row">
          <span>Monthly goal: ${esc(fmtMoney(goal))}</span>
          <button class="link-btn" style="padding:0" id="editGoalBtn" type="button">Edit goal</button>
        </div>
        <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
        <button class="link-btn" style="padding:10px 0 0;font-size:12.5px" id="homeReportsBtn" type="button">See today's report &gt;</button>
      </section>

      <section class="stats-grid">
        <button class="stat-card" data-jump="active" type="button">
          <div class="stat-label">Active</div>
          <div class="stat-val c-active">${activeCount}</div>
          <div class="stat-sub">members</div>
        </button>
        <button class="stat-card" data-jump="expiring" type="button">
          <div class="stat-label">Expiring soon</div>
          <div class="stat-val c-expiring">${expiringMembers.length}</div>
          <div class="stat-sub">in next 7 days</div>
        </button>
        <button class="stat-card" data-jump="dues" type="button">
          <div class="stat-label">Dues to collect</div>
          <div class="stat-val c-expired" style="font-size:19px">${esc(fmtMoney(duesTotal))}</div>
          <div class="stat-sub">${duesMembers.length} members</div>
        </button>
        <button class="stat-card" id="homePtCard" type="button">
          <div class="stat-label">Personal training</div>
          <div class="stat-val">${ptCount}</div>
          <div class="stat-sub">clients</div>
        </button>
      </section>
    `;

    if (state.members.length === 0) {
      html += `
        <section class="empty-state">
          <h3>Ready for a live demo?</h3>
          <p>Add your first gym member or load 5 sample members in 1 tap.</p>
          <div class="btn-row" style="justify-content:center">
            <button class="btn-primary" id="sampleBtn" type="button">Show me with sample members</button>
            <button class="btn-secondary" id="emptyAddBtn" type="button">+ Add member</button>
          </div>
        </section>
      `;
    } else if (hasSample) {
      html += `
        <div class="sample-banner">
          <span>Viewing sample demo members</span>
          <button class="link-btn" id="clearSampleBtn" type="button" style="padding:4px 8px">Clear samples</button>
        </div>
      `;
    }

    const alerts = [...expiringMembers, ...duesMembers.filter((m) => !expiringMembers.some((e) => e.id === m.id))].slice(0, 4);
    if (alerts.length) {
      html += `
        <div class="flex-between" style="margin:2px 2px -4px">
          <span class="card-title-sm" style="margin:0">Auto WhatsApp queue</span>
          <button class="link-btn" style="padding:0" id="openQueueBtn" type="button">Open queue &gt;</button>
        </div>
        <div class="list-stack">
      `;
      alerts.forEach((m) => {
        const due = memberDue(m);
        const dl = daysLeft(m.expiryDate);
        const msg = due > 0 ? `Due ${fmtMoney(due, true)}` : `Expires in ${Math.max(0, dl)}d`;
        html += `
          <div class="member-row">
            <div class="avatar">${esc((m.fullName || '?').charAt(0).toUpperCase())}</div>
            <div class="member-info" style="cursor:pointer" data-open-member="${esc(m.id)}">
              <div class="member-name">${esc(m.fullName)}</div>
              <div class="member-meta">${esc(m.planName)} · <span class="${due > 0 ? 'c-expired' : 'c-expiring'}">${esc(msg)}</span></div>
            </div>
            <button class="btn-wa" data-wa-member="${esc(m.id)}" type="button">${svgIcon('wa')}<span>Remind</span></button>
          </div>
        `;
      });
      html += `</div>`;
    }

    html += `
      <section class="help-card">
        <h4>Free setup help from GymChief team</h4>
        <p>Chat with us on WhatsApp (${esc(D.SUPPORT_PHONE_DISPLAY)}). We help you add members, fees and reminders.</p>
        <div class="btn-row">
          <button class="btn-wa" id="homeWaSupport" type="button">${svgIcon('wa')}<span>Chat on WhatsApp</span></button>
          <a class="btn-secondary" href="./GymChief_Demo_Brochure.pdf" target="_blank" rel="noopener" style="text-decoration:none">${svgIcon('pdf')}<span>Demo PDF</span></a>
        </div>
      </section>
    `;

    const main = document.getElementById('mainContent');
    main.innerHTML = html;

    document.getElementById('editGoalBtn').onclick = openGoalModal;
    document.getElementById('homeReportsBtn').onclick = moreModals.openReportsModal;
    document.getElementById('homePtCard').onclick = moreModals.openPtModal;
    document.getElementById('homeWaSupport').onclick = () =>
      openWhatsApp(D.SUPPORT_WA, 'Hi GymChief team, I need help setting up my gym.');
    const oq = document.getElementById('openQueueBtn');
    if (oq) oq.onclick = moreModals.openRemindersModal;
    const sb = document.getElementById('sampleBtn');
    if (sb) sb.onclick = loadSampleMembers;
    const eb = document.getElementById('emptyAddBtn');
    if (eb) eb.onclick = openAddMemberModal;
    const cb = document.getElementById('clearSampleBtn');
    if (cb) cb.onclick = clearSampleMembers;

    main.querySelectorAll('[data-jump]').forEach((btn) => {
      btn.onclick = () => { memberFilter = btn.getAttribute('data-jump'); switchTab('members'); };
    });
    bindMemberActions(main);
  }

  function renderMembers() {
    const q = memberSearch.trim().toLowerCase();
    const list = state.members.filter((m) => {
      if (q && !`${m.fullName} ${m.phone} ${m.code} ${m.planName}`.toLowerCase().includes(q)) return false;
      const st = memberStatus(m);
      if (memberFilter === 'active') return st === 'active';
      if (memberFilter === 'expiring') return st === 'expiring';
      if (memberFilter === 'expired') return st === 'expired';
      if (memberFilter === 'dues') return memberDue(m) > 0;
      return true;
    });

    const filters = [['all', `All (${state.members.length})`], ['active', 'Active'], ['expiring', 'Expiring'], ['expired', 'Expired'], ['dues', 'Dues']];
    let html = `
      <input type="search" class="search-input" id="memberSearchInput" placeholder="Search name, phone or ID..." value="${esc(memberSearch)}" />
      <div class="chips">${filters.map(([k, lbl]) => `<button class="chip ${memberFilter === k ? 'active' : ''}" data-filter="${k}" type="button">${esc(lbl)}</button>`).join('')}</div>
    `;

    if (list.length === 0) {
      html += `<div class="empty-state"><h3>No members found</h3><p>${state.members.length === 0 ? 'Tap "+ Add member" or load sample members from Home.' : 'Try changing search or filter.'}</p></div>`;
    } else {
      html += `<div class="list-stack">`;
      list.forEach((m) => {
        const st = memberStatus(m);
        const dl = daysLeft(m.expiryDate);
        const due = memberDue(m);
        const pillCls = st === 'active' ? 'pill-active' : st === 'expiring' ? 'pill-expiring' : 'pill-expired';
        const pillTxt = st === 'expired' ? `Expired ${Math.abs(dl)}d ago` : st === 'expiring' ? `${Math.max(0, dl)}d left` : 'Active';
        html += `
          <button class="member-row" data-open-member="${esc(m.id)}" type="button">
            <div class="avatar">${esc((m.fullName || '?').charAt(0).toUpperCase())}</div>
            <div class="member-info">
              <div class="member-name">#${esc(m.code)} · ${esc(m.fullName)}</div>
              <div class="member-meta">${esc(m.phone)} · ${esc(m.planName)} (${esc(m.slot || 'Any')})</div>
            </div>
            <div class="member-right">
              <span class="pill ${pillCls}">${esc(pillTxt)}</span>
              ${due > 0 ? `<span class="c-expired" style="font-size:11.5px;font-weight:700">Due ${esc(fmtMoney(due, true))}</span>` : `<span class="c-muted" style="font-size:11px">Paid</span>`}
            </div>
          </button>
        `;
      });
      html += `</div>`;
    }

    const main = document.getElementById('mainContent');
    main.innerHTML = html;
    const searchEl = document.getElementById('memberSearchInput');
    searchEl.oninput = (e) => {
      memberSearch = e.target.value;
      const pos = e.target.selectionStart;
      renderMembers();
      const nextEl = document.getElementById('memberSearchInput');
      if (nextEl) { nextEl.focus(); nextEl.setSelectionRange(pos, pos); }
    };
    main.querySelectorAll('[data-filter]').forEach((chip) => {
      chip.onclick = () => { memberFilter = chip.getAttribute('data-filter'); renderMembers(); };
    });
    bindMemberActions(main);
  }

  function renderMoney() {
    const filteredPays = state.payments.filter((p) => {
      if (moneyFilter === 'month') return isThisMonth(p.date);
      if (moneyFilter === 'upi') return p.method === 'UPI';
      if (moneyFilter === 'cash') return p.method === 'Cash';
      return true;
    });
    const totalIn = filteredPays.reduce((s, p) => s + (Number(p.amount) || 0), 0);
    const totalRevMonth = state.payments.filter((p) => isThisMonth(p.date)).reduce((s, p) => s + (Number(p.amount) || 0), 0);
    const totalExpMonth = state.expenses.filter((e) => isThisMonth(e.date)).reduce((s, e) => s + (Number(e.amount) || 0), 0);
    const profit = totalRevMonth - totalExpMonth;

    let html = `
      <section class="hero-card">
        <div class="hero-label">Collected (${esc(moneyFilter === 'month' ? 'This month' : moneyFilter.toUpperCase())})</div>
        <div class="hero-amount">${esc(fmtMoney(totalIn))}</div>
        <div class="divider"></div>
        <div class="row-2" style="font-size:12.5px">
          <div><span class="c-muted">Expenses (month):</span><br/><strong class="c-expired">${esc(fmtMoney(totalExpMonth))}</strong></div>
          <div><span class="c-muted">Net profit (month):</span><br/><strong class="${profit >= 0 ? 'c-active' : 'c-expired'}">${esc(fmtMoney(profit))}</strong></div>
        </div>
        <div class="btn-row mt-12">
          <button class="btn-primary" style="flex:1" id="recordPayBtn" type="button">+ Record payment</button>
          <button class="btn-secondary" style="flex:1" id="addExpenseBtn" type="button">+ Add expense</button>
        </div>
      </section>
      <div class="chips">
        ${[['all', 'All'], ['month', 'This month'], ['upi', 'UPI'], ['cash', 'Cash']].map(([k, l]) =>
          `<button class="chip ${moneyFilter === k ? 'active' : ''}" data-mfilter="${k}" type="button">${esc(l)}</button>`).join('')}
      </div>
      <div class="card-title-sm">Payments (${filteredPays.length})</div>
    `;

    if (!filteredPays.length) {
      html += `<div class="empty-state"><h3>No payments yet</h3><p>Payments recorded appear here with receipt numbers.</p></div>`;
    } else {
      html += `<div class="list-stack">${filteredPays.map((p) => `
        <div class="card flex-between">
          <div><div style="font-weight:700;font-size:14.5px">${esc(p.memberName)}</div><div class="c-muted" style="font-size:12px">${esc(p.receipt || '')} · ${esc(p.method)} · ${esc(fmtDate(p.date))}</div></div>
          <div class="c-active" style="font-weight:800;font-size:15px">+${esc(fmtMoney(p.amount))}</div>
        </div>`).join('')}</div>`;
    }

    if (state.expenses.length) {
      html += `<div class="card-title-sm mt-8">Expenses (${state.expenses.length})</div><div class="list-stack">${state.expenses.map((e) => `
        <div class="card flex-between">
          <div><div style="font-weight:700;font-size:14px">${esc(e.title)}</div><div class="c-muted" style="font-size:12px">${esc(e.category)} · ${esc(fmtDate(e.date))}</div></div>
          <div class="flex-center"><strong class="c-expired">-${esc(fmtMoney(e.amount))}</strong><button class="icon-btn" data-del-exp="${esc(e.id)}" type="button" style="color:var(--muted)">×</button></div>
        </div>`).join('')}</div>`;
    }

    const main = document.getElementById('mainContent');
    main.innerHTML = html;
    document.getElementById('recordPayBtn').onclick = () => openPaymentModal();
    document.getElementById('addExpenseBtn').onclick = openExpenseModal;
    main.querySelectorAll('[data-mfilter]').forEach((c) => { c.onclick = () => { moneyFilter = c.getAttribute('data-mfilter'); renderMoney(); }; });
    main.querySelectorAll('[data-del-exp]').forEach((b) => {
      b.onclick = () => { state.expenses = state.expenses.filter((x) => x.id !== b.getAttribute('data-del-exp')); saveState(); renderMoney(); showToast('Expense removed'); };
    });
  }

  function renderMore() {
    const cloudOn = state.profile.waCloud?.enabled && state.profile.waCloud?.phoneNumberId && state.profile.waCloud?.accessToken;
    const row = (id, badge, title, sub) => `
      <button class="menu-row" id="${id}" type="button">
        <div class="menu-icon">${badge}</div>
        <div class="menu-text"><div class="menu-title">${esc(title)}</div><div class="menu-sub">${esc(sub)}</div></div>
        ${svgIcon('chevron')}
      </button>`;

    document.getElementById('mainContent').innerHTML = `
      <div class="card flex-between">
        <div class="flex-center" style="min-width:0">
          <img src="./icon-192.png" alt="GymChief" class="brand-logo" style="width:46px;height:46px;border-radius:14px" />
          <div style="min-width:0">
            <div style="font-size:16px;font-weight:800">${esc(state.profile.gymName)}</div>
            <div class="c-muted" style="font-size:12px">${esc(state.profile.upiId || 'Tap Edit to add gym phone & UPI ID')}</div>
          </div>
        </div>
        <button class="btn-secondary" id="editProfileBtn" type="button">Edit</button>
      </div>

      <div class="help-card">
        <h4>Save on iPhone Home Screen</h4>
        <p>Open in <strong>Safari</strong> → tap <strong>Share</strong> → tap <strong>"Add to Home Screen"</strong> for full-screen offline app use.</p>
      </div>

      <div class="card-title-sm">Fees and reminders</div>
      <div class="menu-group">
        ${row('mPlans', 'PL', 'Membership plans', `${state.plans.length} plans configured`)}
        ${row('mGroups', 'GR', 'Member groups', `${state.groups.length} batches (Morning / Evening)`)}
        ${row('mDues', 'DU', 'Dues', `${state.members.filter((m) => memberDue(m) > 0).length} members pending`)}
        ${row('mReminders', svgIcon('wa'), 'Send reminders (Auto Queue)', cloudOn ? 'Meta Cloud API ON · tap to auto-send' : 'Free 1-tap iPhone/Android Queue + API option')}
        ${row('mTemplates', 'TP', 'Message templates', 'Expiry, payment due, welcome & workout')}
        ${row('mQr', 'QR', 'Payment QR code', state.profile.upiId || (state.profile.qrDataUrl ? 'QR photo saved' : 'Not added yet'))}
      </div>

      <div class="card-title-sm">Training and business</div>
      <div class="menu-group">
        ${row('mPt', 'PT', 'Personal training', `${state.members.filter((m) => m.pt).length} PT clients`)}
        ${row('mEnq', 'EQ', 'Enquiries', `${state.enquiries.length} walk-in leads`)}
        ${row('mExp', 'EX', 'Expenses', `${state.expenses.length} entries recorded`)}
        ${row('mProd', 'PR', 'Products', 'Protein, supplements & quick sales')}
        ${row('mWork', 'WK', 'Workout plans', `${state.workouts.length} plans · WhatsApp share`)}
        ${row('mDiet', 'DT', 'Diet plans', `${state.diets.length} diets · WhatsApp share`)}
        ${row('mFood', 'FD', 'Food list', 'Indian high-protein & calories guide')}
        ${row('mExer', 'EL', 'Exercise library', 'Search by chest, back, legs, core')}
        ${row('mRep', 'RP', 'Reports & profit', 'Revenue, dues, profit & CSV export')}
      </div>

      <div class="card-title-sm">Data and subscription</div>
      <div class="menu-group">
        ${row('mBackup', 'BK', 'Backup and restore', 'Export or restore JSON backup file')}
        ${row('mCsv', 'CS', 'Import members (CSV)', 'Bulk import from Excel CSV')}
        ${row('mDoor', 'DR', 'Door machine', 'Check-in, allow/block & attendance logs')}
        ${row('mSub', 'SB', 'Subscription', 'Free trial · active')}
      </div>

      <div class="card-title-sm">Settings</div>
      <div class="menu-group">
        ${row('mRec', 'RC', 'Receipts and documents', `Prefix ${state.profile.receiptPrefix} · GST ${state.profile.gstPercent || 0}%`)}
        ${row('mApp', 'AP', 'Appearance and colour', `${state.profile.theme === 'light' ? 'Light' : 'Dark'} mode · Accent colour`)}
        ${row('mPin', 'LK', 'Security (Owner PIN lock)', state.profile.ownerPin ? '4-digit PIN enabled' : 'Off — tap to set PIN')}
        ${row('mGuide', 'UG', 'User guide (4 languages)', 'English, Hindi, Kannada, Malayalam')}
        ${row('mAbout', 'IN', 'About and privacy', 'Developer info & local privacy policy')}
      </div>

      <div class="card-title-sm">Help and support</div>
      <div class="menu-group">
        <a class="menu-row" href="./GymChief_Demo_Brochure.pdf" target="_blank" rel="noopener" style="text-decoration:none">
          <div class="menu-icon">${svgIcon('pdf')}</div>
          <div class="menu-text"><div class="menu-title">View / download demo PDF</div><div class="menu-sub">4-page GymChief sales &amp; live demo guide</div></div>
          ${svgIcon('chevron')}
        </a>
        ${row('mWaSup', svgIcon('wa'), 'Chat on WhatsApp', `Free help from the GymChief team · ${D.SUPPORT_PHONE_DISPLAY}`)}
        <a class="menu-row" href="mailto:${esc(D.SUPPORT_EMAIL)}?subject=GymChief%20Support" style="text-decoration:none">
          <div class="menu-icon">@</div>
          <div class="menu-text"><div class="menu-title">Contact us</div><div class="menu-sub">${esc(D.SUPPORT_EMAIL)}</div></div>
          ${svgIcon('chevron')}
        </a>
      </div>

      ${state.profile.ownerPin ? `<button class="btn-secondary w-full" id="lockNowBtn" type="button">Lock the app now</button>` : ''}
    `;

    document.getElementById('editProfileBtn').onclick = openProfileModal;
    document.getElementById('mPlans').onclick = openPlansModal;
    document.getElementById('mGroups').onclick = moreModals.openGroupsModal;
    document.getElementById('mDues').onclick = moreModals.openDuesModal;
    document.getElementById('mReminders').onclick = moreModals.openRemindersModal;
    document.getElementById('mTemplates').onclick = openTemplatesModal;
    document.getElementById('mQr').onclick = moreModals.openPaymentQrModal;
    document.getElementById('mPt').onclick = moreModals.openPtModal;
    document.getElementById('mEnq').onclick = moreModals.openEnquiriesModal;
    document.getElementById('mExp').onclick = openExpenseModal;
    document.getElementById('mProd').onclick = moreModals.openProductsModal;
    document.getElementById('mWork').onclick = moreModals.openWorkoutsModal;
    document.getElementById('mDiet').onclick = moreModals.openDietsModal;
    document.getElementById('mFood').onclick = () => moreModals.openFoodListModal('');
    document.getElementById('mExer').onclick = () => moreModals.openExerciseModal('');
    document.getElementById('mRep').onclick = moreModals.openReportsModal;
    document.getElementById('mBackup').onclick = openBackupModal;
    document.getElementById('mCsv').onclick = moreModals.openImportCsvModal;
    document.getElementById('mDoor').onclick = moreModals.openDoorMachineModal;
    document.getElementById('mSub').onclick = () => showToast('Free trial active — contact us for plans!');
    document.getElementById('mRec').onclick = moreModals.openReceiptsModal;
    document.getElementById('mApp').onclick = openAppearanceModal;
    document.getElementById('mPin').onclick = openPinModal;
    document.getElementById('mGuide').onclick = () => moreModals.openUserGuideModal('English');
    document.getElementById('mAbout').onclick = moreModals.openAboutModal;
    document.getElementById('mWaSup').onclick = () =>
      openWhatsApp(D.SUPPORT_WA, 'Hi GymChief team, I need help setting up my gym.');
    const ln = document.getElementById('lockNowBtn');
    if (ln) ln.onclick = showLockScreen;
  }

  function bindMemberActions(container) {
    container.querySelectorAll('[data-open-member]').forEach((el) => {
      el.onclick = () => openMemberDetail(el.getAttribute('data-open-member'));
    });
    container.querySelectorAll('[data-wa-member]').forEach((el) => {
      el.onclick = (e) => {
        e.stopPropagation();
        const m = state.members.find((x) => x.id === el.getAttribute('data-wa-member'));
        if (!m) return;
        const tpl = memberDue(m) > 0 ? state.templates[1] : state.templates[0];
        openWhatsApp(m.phone, fillTemplate(tpl.body, m));
      };
    });
  }

  function openAddMemberModal() {
    openModal(`
      <h3 class="sheet-title">Add new member</h3>
      <form id="addMemberForm">
        <div class="field"><label>Full name *</label><input class="input" name="name" required placeholder="e.g. Rahul Sharma" /></div>
        <div class="field"><label>Phone number *</label><input class="input" name="phone" type="tel" required placeholder="10-digit WhatsApp number" /></div>
        <div class="row-2">
          <div class="field"><label>Plan</label><select class="select" name="planId" id="addPlanSelect">${state.plans.map((p) => `<option value="${esc(p.id)}">${esc(p.name)} (${p.durationDays}d · ₹${p.price})</option>`).join('')}</select></div>
          <div class="field"><label>Batch</label><select class="select" name="slot"><option>Morning</option><option>Afternoon</option><option>Evening</option><option>Night</option></select></div>
        </div>
        <div class="row-2">
          <div class="field"><label>Total fee (₹)</label><input class="input" name="totalFee" id="addTotalFee" type="number" min="0" value="${state.plans[0]?.price || 1000}" /></div>
          <div class="field"><label>Paid now (₹)</label><input class="input" name="paidNow" id="addPaidNow" type="number" min="0" value="${state.plans[0]?.price || 1000}" /></div>
        </div>
        <div class="row-2">
          <div class="field"><label>Method</label><select class="select" name="method"><option>UPI</option><option>Cash</option></select></div>
          <div class="field"><label>Personal training?</label><select class="select" name="pt"><option value="0">No</option><option value="1">Yes</option></select></div>
        </div>
        <div class="btn-row mt-12">
          <button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button>
          <button class="btn-primary" style="flex:2" type="submit">Save member</button>
        </div>
      </form>
    `);
    document.getElementById('addPlanSelect').onchange = (e) => {
      const p = state.plans.find((x) => x.id === e.target.value);
      if (p) { document.getElementById('addTotalFee').value = p.price; document.getElementById('addPaidNow').value = p.price; }
    };
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('addMemberForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const name = String(fd.get('name') || '').trim();
      const phone = String(fd.get('phone') || '').trim();
      if (!name || !phone) return;
      const plan = state.plans.find((x) => x.id === fd.get('planId')) || state.plans[0];
      const total = Math.max(0, Number(fd.get('totalFee')) || 0);
      const paid = Math.min(total, Math.max(0, Number(fd.get('paidNow')) || 0));
      const now = Date.now();
      const mId = uid('m');
      state.members.unshift({
        id: mId, code: nextMemberCode(), fullName: name, phone, planName: plan.name,
        startDate: now, expiryDate: now + plan.durationDays * DAY_MS, totalFee: total, amountPaid: paid,
        slot: String(fd.get('slot') || 'Morning'), pt: fd.get('pt') === '1', isSample: false
      });
      if (paid > 0) {
        state.payments.unshift({
          id: uid('pay'), memberId: mId, memberName: name, amount: paid, date: now,
          method: String(fd.get('method') || 'UPI'), receipt: nextReceiptNo(), notes: `${plan.name} plan fee`, isSample: false
        });
      }
      saveState();
      closeModal();
      render();
      showToast(`${name} added!`);
    };
  }

  function openMemberDetail(memberId) {
    const m = state.members.find((x) => x.id === memberId);
    if (!m) return;
    const due = memberDue(m);
    const dl = daysLeft(m.expiryDate);
    openModal(`
      <div class="flex-between">
        <div><h3 class="sheet-title" style="margin:0">${esc(m.fullName)}</h3><div class="c-muted" style="font-size:12.5px">ID #${esc(m.code)} · ${esc(m.phone)} · ${esc(m.slot)}</div></div>
        <span class="pill ${dl < 0 ? 'pill-expired' : dl <= 7 ? 'pill-expiring' : 'pill-active'}">${dl < 0 ? 'Expired' : `${dl}d left`}</span>
      </div>
      <div class="card mt-12">
        <div class="row-2" style="font-size:13px">
          <div><span class="c-muted">Plan:</span><br/><strong>${esc(m.planName)}</strong></div>
          <div><span class="c-muted">Expires:</span><br/><strong>${esc(fmtDate(m.expiryDate))}</strong></div>
          <div class="mt-8"><span class="c-muted">Total fee:</span><br/><strong>${esc(fmtMoney(m.totalFee, true))}</strong></div>
          <div class="mt-8"><span class="c-muted">Pending due:</span><br/><strong class="${due > 0 ? 'c-expired' : 'c-active'}">${esc(fmtMoney(due, true))}</strong></div>
        </div>
      </div>
      <div class="btn-row mt-12">
        <a class="btn-secondary" style="flex:1;text-decoration:none" href="tel:${esc(m.phone)}">Call</a>
        <button class="btn-wa" style="flex:1" id="mdWaBtn" type="button">${svgIcon('wa')}<span>WhatsApp</span></button>
      </div>
      <div class="btn-row mt-8">
        <button class="btn-primary" style="flex:1" id="mdPayBtn" type="button">Record payment</button>
        <button class="btn-secondary" style="flex:1" id="mdRenewBtn" type="button">Renew plan</button>
      </div>
      <button class="btn-danger w-full mt-8" id="mdDelBtn" type="button">Delete member</button>
    `);
    document.getElementById('mdWaBtn').onclick = () => {
      const tpl = due > 0 ? state.templates[1] : state.templates[0];
      openWhatsApp(m.phone, fillTemplate(tpl.body, m));
    };
    document.getElementById('mdPayBtn').onclick = () => openPaymentModal(m.id);
    document.getElementById('mdRenewBtn').onclick = () => {
      const plan = state.plans.find((p) => p.name === m.planName) || state.plans[0];
      m.expiryDate = Math.max(Date.now(), m.expiryDate) + plan.durationDays * DAY_MS;
      m.totalFee = (Number(m.totalFee) || 0) + plan.price;
      saveState();
      showToast(`Renewed till ${fmtDate(m.expiryDate)}`);
      openMemberDetail(m.id);
      render();
    };
    document.getElementById('mdDelBtn').onclick = () => {
      if (!confirm(`Delete ${m.fullName}?`)) return;
      state.members = state.members.filter((x) => x.id !== m.id);
      saveState();
      closeModal();
      render();
      showToast('Member deleted');
    };
  }

  function openPaymentModal(preselectMemberId = '') {
    if (!state.members.length) { showToast('Add a member first'); return; }
    const first = state.members.find((x) => x.id === preselectMemberId) || state.members[0];
    openModal(`
      <h3 class="sheet-title">Record payment</h3>
      <form id="payForm">
        <div class="field"><label>Member</label><select class="select" name="memberId" id="payMemberSelect">${state.members.map((m) => `<option value="${esc(m.id)}" ${m.id === first.id ? 'selected' : ''}>${esc(m.fullName)} (Due ₹${memberDue(m)})</option>`).join('')}</select></div>
        <div class="row-2">
          <div class="field"><label>Amount (₹)</label><input class="input" name="amount" id="payAmountInput" type="number" min="1" required value="${memberDue(first) || 1000}" /></div>
          <div class="field"><label>Method</label><select class="select" name="method"><option>UPI</option><option>Cash</option></select></div>
        </div>
        <div class="field"><label>Notes</label><input class="input" name="notes" placeholder="e.g. Monthly fee" /></div>
        <div class="btn-row mt-12">
          <button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button>
          <button class="btn-primary" style="flex:2" type="submit">Save payment</button>
        </div>
      </form>
    `);
    document.getElementById('payMemberSelect').onchange = (e) => {
      const m = state.members.find((x) => x.id === e.target.value);
      if (m && memberDue(m) > 0) document.getElementById('payAmountInput').value = memberDue(m);
    };
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('payForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const m = state.members.find((x) => x.id === fd.get('memberId'));
      const amt = Math.max(0, Number(fd.get('amount')) || 0);
      if (!m || amt <= 0) return;
      m.amountPaid = (Number(m.amountPaid) || 0) + amt;
      state.payments.unshift({ id: uid('pay'), memberId: m.id, memberName: m.fullName, amount: amt, date: Date.now(), method: String(fd.get('method') || 'UPI'), receipt: nextReceiptNo(), notes: String(fd.get('notes') || ''), isSample: false });
      saveState();
      closeModal();
      render();
      showToast(`Recorded ₹${amt} from ${m.fullName}`);
    };
  }

  function openExpenseModal() {
    openModal(`
      <h3 class="sheet-title">Add expense</h3>
      <form id="expForm">
        <div class="field"><label>Expense title *</label><input class="input" name="title" required placeholder="e.g. Rent, Electricity, Trainer salary" /></div>
        <div class="row-2">
          <div class="field"><label>Amount (₹)</label><input class="input" name="amount" type="number" min="1" required /></div>
          <div class="field"><label>Category</label><select class="select" name="category"><option>Rent</option><option>Utilities</option><option>Salary</option><option>Equipment</option><option>Other</option></select></div>
        </div>
        <div class="btn-row mt-12">
          <button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button>
          <button class="btn-primary" style="flex:2" type="submit">Save expense</button>
        </div>
      </form>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('expForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const amt = Math.max(0, Number(fd.get('amount')) || 0);
      const title = String(fd.get('title') || '').trim();
      if (!title || amt <= 0) return;
      state.expenses.unshift({ id: uid('exp'), title, category: String(fd.get('category') || 'Other'), amount: amt, date: Date.now(), isSample: false });
      saveState();
      closeModal();
      render();
      showToast('Expense added');
    };
  }

  function openGoalModal() {
    openModal(`
      <h3 class="sheet-title">Monthly revenue goal</h3>
      <form id="goalForm">
        <div class="field"><label>Target amount (₹)</label><input class="input" name="goal" type="number" min="1000" value="${Number(state.profile.monthlyGoal) || 60000}" /></div>
        <div class="btn-row mt-12"><button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button><button class="btn-primary" style="flex:2" type="submit">Update goal</button></div>
      </form>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('goalForm').onsubmit = (e) => {
      e.preventDefault();
      state.profile.monthlyGoal = Math.max(1000, Number(new FormData(e.target).get('goal')) || 60000);
      saveState();
      closeModal();
      render();
      showToast('Goal updated');
    };
  }

  function openProfileModal() {
    openModal(`
      <h3 class="sheet-title">Gym profile</h3>
      <form id="profForm">
        <div class="field"><label>Gym name</label><input class="input" name="gymName" value="${esc(state.profile.gymName)}" required /></div>
        <div class="field"><label>Owner name</label><input class="input" name="ownerName" value="${esc(state.profile.ownerName)}" /></div>
        <div class="field"><label>Gym phone</label><input class="input" name="phone" value="${esc(state.profile.phone)}" /></div>
        <div class="field"><label>UPI ID</label><input class="input" name="upiId" value="${esc(state.profile.upiId)}" placeholder="yourname@upi" /></div>
        <div class="btn-row mt-12"><button class="btn-secondary" style="flex:1" type="button" id="cancelModal">Cancel</button><button class="btn-primary" style="flex:2" type="submit">Save profile</button></div>
      </form>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('profForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      state.profile.gymName = String(fd.get('gymName') || 'GymChief').trim();
      state.profile.ownerName = String(fd.get('ownerName') || '').trim();
      state.profile.phone = String(fd.get('phone') || '').trim();
      state.profile.upiId = String(fd.get('upiId') || '').trim();
      saveState();
      closeModal();
      render();
      showToast('Profile saved');
    };
  }

  function openPlansModal() {
    openModal(`
      <h3 class="sheet-title">Membership plans</h3>
      <div class="list-stack">${state.plans.map((p) => `<div class="card flex-between"><div><strong>${esc(p.name)}</strong><div class="c-muted" style="font-size:12px">${p.durationDays} days</div></div><div class="flex-center"><strong>₹${p.price}</strong><button class="icon-btn" data-del-plan="${esc(p.id)}" type="button" style="color:var(--muted)">×</button></div></div>`).join('')}</div>
      <form id="addPlanForm" class="mt-12">
        <div class="field"><label>New plan name</label><input class="input" name="name" placeholder="e.g. 2 Months" required /></div>
        <div class="row-2"><div class="field"><label>Days</label><input class="input" name="days" type="number" min="1" value="60" required /></div><div class="field"><label>Price (₹)</label><input class="input" name="price" type="number" min="0" value="1800" required /></div></div>
        <button class="btn-primary w-full" type="submit">+ Add plan</button>
      </form>
    `);
    document.querySelectorAll('[data-del-plan]').forEach((b) => {
      b.onclick = () => { if (state.plans.length <= 1) { showToast('Keep at least 1 plan'); return; } state.plans = state.plans.filter((x) => x.id !== b.getAttribute('data-del-plan')); saveState(); openPlansModal(); };
    });
    document.getElementById('addPlanForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      state.plans.push({ id: uid('p'), name: String(fd.get('name')).trim(), durationDays: Math.max(1, Number(fd.get('days')) || 30), price: Math.max(0, Number(fd.get('price')) || 0) });
      saveState();
      openPlansModal();
      showToast('Plan added');
    };
  }

  function openTemplatesModal() {
    openModal(`
      <h3 class="sheet-title">Message templates</h3>
      <p class="c-muted" style="font-size:12px;margin-top:-6px">Tags auto-fill: {name}, {plan}, {expiry}, {due}, {gym}</p>
      <form id="tplForm">${state.templates.map((t, i) => `<div class="field"><label>${esc(t.title)}</label><textarea class="textarea" name="t${i}">${esc(t.body)}</textarea></div>`).join('')}<button class="btn-primary w-full" type="submit">Save templates</button></form>
    `);
    document.getElementById('tplForm').onsubmit = (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      state.templates.forEach((t, i) => { t.body = String(fd.get(`t${i}`) || t.body); });
      saveState();
      closeModal();
      showToast('Templates saved');
    };
  }

  function openBackupModal() {
    openModal(`
      <h3 class="sheet-title">Backup &amp; restore</h3>
      <p class="c-muted" style="font-size:13px">All data saves locally on this device. Export JSON backup anytime.</p>
      <div class="btn-row mt-12">
        <button class="btn-primary w-full" id="exportJsonBtn" type="button">Download backup (.json)</button>
        <label class="btn-secondary w-full" style="cursor:pointer">Restore from JSON file<input type="file" accept="application/json,.json" id="importJsonInput" style="display:none" /></label>
      </div>
      <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('exportJsonBtn').onclick = () => {
      const blob = new Blob([JSON.stringify(state, null, 2)], { type: 'application/json' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `gymchief-backup-${new Date().toISOString().slice(0, 10)}.json`;
      a.click();
      URL.revokeObjectURL(url);
      showToast('Backup downloaded');
    };
    document.getElementById('importJsonInput').onchange = (e) => {
      const file = e.target.files?.[0];
      if (!file) return;
      const r = new FileReader();
      r.onload = () => {
        try {
          const parsed = JSON.parse(String(r.result));
          if (!parsed || typeof parsed !== 'object') throw new Error('Invalid');
          state = { ...D.defaultState(), ...parsed };
          saveState();
          applyTheme();
          closeModal();
          render();
          showToast('Backup restored!');
        } catch (_) {
          showToast('Invalid backup file');
        }
      };
      r.readAsText(file);
    };
  }

  function openAppearanceModal() {
    openModal(`
      <h3 class="sheet-title">Appearance &amp; colour</h3>
      <div class="field"><label>Theme mode</label><div class="btn-row"><button class="btn-secondary ${state.profile.theme === 'dark' ? 'btn-primary' : ''}" id="thDark" style="flex:1" type="button">Dark</button><button class="btn-secondary ${state.profile.theme === 'light' ? 'btn-primary' : ''}" id="thLight" style="flex:1" type="button">Light</button></div></div>
      <div class="field mt-12"><label>Accent colour</label><div class="swatch-row">${D.ACCENTS.map((a) => `<button class="swatch ${state.profile.accent.toLowerCase() === a.hex.toLowerCase() ? 'selected' : ''}" data-acc="${a.hex}" style="background:${a.hex}" aria-label="${a.name}" type="button"></button>`).join('')}</div></div>
      <button class="btn-primary w-full mt-12" type="button" id="cancelModal">Done</button>
    `);
    document.getElementById('cancelModal').onclick = closeModal;
    document.getElementById('thDark').onclick = () => { state.profile.theme = 'dark'; saveState(); applyTheme(); openAppearanceModal(); render(); };
    document.getElementById('thLight').onclick = () => { state.profile.theme = 'light'; saveState(); applyTheme(); openAppearanceModal(); render(); };
    document.querySelectorAll('[data-acc]').forEach((b) => { b.onclick = () => { state.profile.accent = b.getAttribute('data-acc'); saveState(); applyTheme(); openAppearanceModal(); render(); }; });
  }

  function openPinModal() {
    openModal(`
      <h3 class="sheet-title">Owner PIN lock</h3>
      <form id="pinForm">
        <div class="field"><label>Set 4-digit PIN (leave blank to disable)</label><input class="input" name="pin" type="password" inputmode="numeric" maxlength="4" value="${esc(state.profile.ownerPin || '')}" placeholder="••••" /></div>
        <div class="btn-row mt-12">${state.profile.ownerPin ? `<button class="btn-danger" id="clearPinBtn" type="button">Disable PIN</button>` : ''}<button class="btn-primary" style="flex:1" type="submit">Save PIN</button></div>
      </form>
    `);
    const cp = document.getElementById('clearPinBtn');
    if (cp) cp.onclick = () => { state.profile.ownerPin = ''; saveState(); closeModal(); render(); showToast('PIN disabled'); };
    document.getElementById('pinForm').onsubmit = (e) => {
      e.preventDefault();
      const pin = String(new FormData(e.target).get('pin') || '').replace(/\D/g, '').slice(0, 4);
      if (pin && pin.length !== 4) { showToast('Enter exactly 4 digits'); return; }
      state.profile.ownerPin = pin;
      saveState();
      closeModal();
      render();
      showToast(pin ? 'PIN lock enabled' : 'PIN disabled');
    };
  }

  function showLockScreen() {
    if (!state.profile.ownerPin) return;
    document.getElementById('pinUnlockInput').value = '';
    document.getElementById('pinError').textContent = '';
    document.getElementById('lockScreen').classList.remove('hidden');
  }

  function switchTab(tab) {
    activeTab = tab;
    document.querySelectorAll('.nav-item').forEach((n) => n.classList.toggle('active', n.getAttribute('data-tab') === tab));
    document.getElementById('fabBtn').style.display = (tab === 'home' || tab === 'members') ? 'inline-flex' : 'none';
    render();
    window.scrollTo({ top: 0, behavior: 'instant' });
  }

  function render() {
    renderTopbar();
    if (activeTab === 'home') renderHome();
    else if (activeTab === 'members') renderMembers();
    else if (activeTab === 'money') renderMoney();
    else renderMore();
  }

  document.querySelectorAll('.nav-item').forEach((n) => { n.onclick = () => switchTab(n.getAttribute('data-tab')); });
  document.getElementById('fabBtn').onclick = openAddMemberModal;
  document.getElementById('modalBackdrop').onclick = (e) => { if (e.target.id === 'modalBackdrop') closeModal(); };
  document.getElementById('pinUnlockBtn').onclick = () => {
    if (document.getElementById('pinUnlockInput').value === state.profile.ownerPin) {
      document.getElementById('lockScreen').classList.add('hidden');
    } else {
      document.getElementById('pinError').textContent = 'Incorrect PIN. Try again.';
    }
  };
  document.getElementById('pinUnlockInput').onkeydown = (e) => { if (e.key === 'Enter') document.getElementById('pinUnlockBtn').click(); };

  if ('serviceWorker' in navigator && location.protocol.startsWith('http')) {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }

  applyTheme();
  render();
  if (state.profile.ownerPin) showLockScreen();
})();
