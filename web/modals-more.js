(function (global) {
  'use strict';

  function todayKey() {
    return new Date().toISOString().slice(0, 10);
  }

  function createMoreModals(ctx) {
    const {
      getState, saveState, esc, uid, fmtMoney, fmtDate, daysLeft, memberStatus, memberDue,
      isThisMonth, nextMemberCode, nextReceiptNo, fillTemplate, openWhatsApp,
      openModal, closeModal, render, showToast, svgIcon, openPaymentModal
    } = ctx;

    const D = global.GC_DATA;

    function getWaSentToday() {
      const s = getState();
      const map = s.profile.waSentLog || {};
      return map[todayKey()] || {};
    }

    function markWaSentToday(memberId) {
      const s = getState();
      if (!s.profile.waSentLog) s.profile.waSentLog = {};
      const key = todayKey();
      if (!s.profile.waSentLog[key]) s.profile.waSentLog[key] = {};
      s.profile.waSentLog[key][memberId] = Date.now();
      saveState();
    }

    function getReminderTargets() {
      const s = getState();
      const winDays = Number(s.profile.autoQueueDays) || 7;
      return s.members.filter((m) => memberDue(m) > 0 || daysLeft(m.expiryDate) <= winDays);
    }

    function pickTemplateFor(m) {
      const s = getState();
      return memberDue(m) > 0 ? s.templates[1] : s.templates[0];
    }

    function openRemindersModal() {
      const s = getState();
      const targets = getReminderTargets();
      const sentMap = getWaSentToday();
      const pending = targets.filter((m) => !sentMap[m.id]);
      const proxyReady = !!(s.profile.waCloud?.enabled && s.profile.waCloud?.serverProxyUrl);
      const directReady = !!(s.profile.waCloud?.enabled && s.profile.waCloud?.phoneNumberId && s.profile.waCloud?.accessToken);
      const cloudReady = proxyReady || directReady;
      const breakerState = D.getWaCircuitStatus ? D.getWaCircuitStatus() : 'CLOSED';
      const nextMember = pending[0];

      openModal(`
        <div class="flex-between">
          <h3 class="sheet-title" style="margin:0">Auto WhatsApp reminders</h3>
          <button class="link-btn" id="waCfgBtn" type="button">API Settings</button>
        </div>
        <p class="c-muted" style="font-size:12px;margin:4px 0 12px">
          ${proxyReady
            ? `Backend Server Auto-Send ON (keys kept on server) · Circuit: <strong>${esc(breakerState)}</strong>`
            : directReady
              ? `Meta Cloud API ON · Circuit: <strong>${esc(breakerState)}</strong>`
              : 'Free iPhone & Android Queue: tap "Send next" to send ready messages fast.'}
        </p>

        <div class="queue-banner">
          <div class="flex-between">
            <div>
              <div style="font-size:12px;font-weight:700" class="c-accent">TODAY'S REMINDER QUEUE</div>
              <div style="font-size:18px;font-weight:800;margin-top:2px">${pending.length} pending <span class="c-muted" style="font-size:13px;font-weight:600">· ${targets.length - pending.length} sent</span></div>
            </div>
            ${targets.length > 0 && pending.length < targets.length ? `<button class="link-btn" id="waResetBtn" type="button">Reset</button>` : ''}
          </div>
          ${nextMember ? `
            <div class="btn-row mt-12">
              <button class="btn-wa" style="flex:1" id="waSendNextBtn" type="button">
                ${svgIcon('wa')}<span>Send next: ${esc(nextMember.fullName)}</span>
              </button>
              ${cloudReady ? `<button class="btn-primary" style="flex:1" id="waAutoAllBtn" type="button">Auto-send all (${pending.length})</button>` : ''}
            </div>
          ` : `
            <div class="c-active mt-8" style="font-size:12.5px;font-weight:700">All reminders sent for today!</div>
          `}
        </div>

        ${targets.length === 0 ? `<p class="c-muted" style="text-align:center">No expiring or due members right now.</p>` : `
          <div class="list-stack">
            ${targets.map((m) => {
              const due = memberDue(m);
              const reason = due > 0 ? `Due ${fmtMoney(due, true)}` : `Expiry ${fmtDate(m.expiryDate)}`;
              const sent = !!sentMap[m.id];
              return `
                <div class="card flex-between">
                  <div style="min-width:0">
                    <div style="font-weight:700;font-size:14px">${esc(m.fullName)} ${sent ? '<span class="pill pill-active">Sent</span>' : ''}</div>
                    <div class="c-muted" style="font-size:12px">${esc(reason)} · ${esc(m.phone)}</div>
                  </div>
                  <button class="btn-wa" data-wa-rem="${esc(m.id)}" type="button">${svgIcon('wa')}<span>${sent ? 'Resend' : 'Send'}</span></button>
                </div>
              `;
            }).join('')}
          </div>
        `}
        <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
      `);

      document.getElementById('cancelModal').onclick = closeModal;
      document.getElementById('waCfgBtn').onclick = openAutoWaSettingsModal;
      const rst = document.getElementById('waResetBtn');
      if (rst) rst.onclick = () => {
        if (s.profile.waSentLog) delete s.profile.waSentLog[todayKey()];
        saveState();
        openRemindersModal();
      };
      const sendNext = document.getElementById('waSendNextBtn');
      if (sendNext && nextMember) {
        sendNext.onclick = async () => {
          const body = fillTemplate(pickTemplateFor(nextMember).body, nextMember);
          if (cloudReady) {
            sendNext.disabled = true;
            sendNext.textContent = 'Sending...';
            const res = await D.sendViaWhatsAppCloudApi(s.profile.waCloud, nextMember.phone, body);
            if (res.ok) {
              markWaSentToday(nextMember.id);
              showToast(`Auto-sent to ${nextMember.fullName}`);
            } else {
              showToast(`Cloud API error: ${res.error}`);
            }
            openRemindersModal();
          } else {
            openWhatsApp(nextMember.phone, body);
            markWaSentToday(nextMember.id);
            openRemindersModal();
          }
        };
      }
      const autoAll = document.getElementById('waAutoAllBtn');
      if (autoAll && cloudReady) {
        autoAll.onclick = async () => {
          autoAll.disabled = true;
          let okCount = 0;
          let failCount = 0;
          for (const m of pending) {
            autoAll.textContent = `Sending ${okCount + failCount + 1}/${pending.length}...`;
            const body = fillTemplate(pickTemplateFor(m).body, m);
            const res = await D.sendViaWhatsAppCloudApi(s.profile.waCloud, m.phone, body);
            if (res.ok) {
              okCount++;
              markWaSentToday(m.id);
            } else {
              failCount++;
            }
          }
          showToast(`Sent: ${okCount}, Failed: ${failCount}`);
          openRemindersModal();
        };
      }
      document.querySelectorAll('[data-wa-rem]').forEach((b) => {
        b.onclick = async () => {
          const m = s.members.find((x) => x.id === b.getAttribute('data-wa-rem'));
          if (!m) return;
          const body = fillTemplate(pickTemplateFor(m).body, m);
          if (cloudReady) {
            b.disabled = true;
            const res = await D.sendViaWhatsAppCloudApi(s.profile.waCloud, m.phone, body);
            if (res.ok) {
              markWaSentToday(m.id);
              showToast(`Auto-sent to ${m.fullName}`);
            } else {
              showToast(`API error: ${res.error}`);
            }
          } else {
            openWhatsApp(m.phone, body);
            markWaSentToday(m.id);
          }
          openRemindersModal();
        };
      });
    }

    function openAutoWaSettingsModal(guideLang = 'Hinglish', forceMode = '') {
      const s = getState();
      const cfg = s.profile.waCloud || { enabled: false, serverProxyUrl: '', phoneNumberId: '', accessToken: '', templateName: '' };
      const winDays = Number(s.profile.autoQueueDays) || 7;
      const expiringSoon = s.members.filter((m) => {
        const dl = daysLeft(m.expiryDate);
        return dl >= 0 && dl <= winDays;
      });
      const sampleMember = expiringSoon[0] || s.members[0] || {
        fullName: 'Rahul Sharma',
        planName: 'Monthly',
        expiryDate: Date.now() + winDays * D.DAY_MS,
        totalFee: 1000,
        amountPaid: 1000
      };
      const previewMsg = fillTemplate(s.templates[0]?.body || 'Hi {name}, your {plan} plan at {gym} expires on {expiry}.', sampleMember);
      const inferredMode = forceMode
        || (cfg.mode === 'server' || cfg.mode === 'direct' || cfg.mode === 'queue' ? cfg.mode : '')
        || (cfg.serverProxyUrl ? 'server' : (cfg.phoneNumberId && cfg.accessToken) ? 'direct' : 'queue');
      const isServer = inferredMode === 'server';
      const isDirect = inferredMode === 'direct';
      const isQueue = inferredMode === 'queue';

      const statusLabel = (cfg.enabled && isServer && cfg.serverProxyUrl)
        ? 'Auto Server ON'
        : (cfg.enabled && isDirect && cfg.phoneNumberId && cfg.accessToken)
          ? 'Direct API ON'
          : '1-Tap Free Mode';
      const statusCls = (cfg.enabled && ((isServer && cfg.serverProxyUrl) || (isDirect && cfg.phoneNumberId && cfg.accessToken)))
        ? 'pill-active'
        : 'pill-expiring';

      const stepItems = isServer
        ? (guideLang === 'English'
            ? [
                ['1', 'Paste your Render/Railway server link above (example: <code>https://your-app.onrender.com</code>).'],
                ['2', 'Tap <strong>Check Server</strong>. Free Render servers sleep after 15 min — wait ~30 sec if waking up.'],
                ['3', 'Tap <strong>Send Test</strong>, then <strong>Sync Members</strong> so daily auto reminders go out <strong>' + winDays + ' days before expiry</strong>.']
              ]
            : [
                ['1', 'Upar apna server link paste karo (jaise <code>https://gym-management-z6dz.onrender.com</code>).'],
                ['2', '<strong>Check Server</strong> dabao. Agar Render server so raha ho to 30 sec mein jaag jayega.'],
                ['3', '<strong>Send Test</strong> se check karo, fir <strong>Sync Members</strong> dabao — expiry se <strong>' + winDays + ' din pehle</strong> auto message jayega!']
              ])
        : isDirect
          ? (guideLang === 'English'
              ? [
                  ['1', 'Open <code>developers.facebook.com</code> → your WhatsApp app → <strong>API Setup</strong>.'],
                  ['2', 'Copy <strong>Phone Number ID</strong> and <strong>Access Token</strong> (<code>EAAG...</code>) and paste above.'],
                  ['3', 'Tap <strong>Save</strong> and then <strong>Send Test</strong>.']
                ]
              : [
                  ['1', '<code>developers.facebook.com</code> → WhatsApp app → <strong>API Setup</strong> kholo.'],
                  ['2', '<strong>Phone Number ID</strong> aur <strong>Access Token</strong> (<code>EAAG...</code>) copy karke upar daalo.'],
                  ['3', '<strong>Save</strong> dabao aur neeche <strong>Send Test</strong> se check karo!']
                ])
          : (guideLang === 'English'
              ? [
                  ['1', 'No server, no API key needed — works 100% free on iPhone &amp; Android!'],
                  ['2', 'Open <strong>Reminders Queue</strong> to send pre-written messages in 1 tap per member.']
                ]
              : [
                  ['1', 'Koi server ya API key nahi chahiye — iPhone aur Android dono par 100% free!'],
                  ['2', '<strong>Open Queue</strong> dabao aur 1-tap karke sabko ready message bhejo.']
                ]);

      openModal(`
        <div class="flex-between">
          <h3 class="sheet-title" style="margin:0">WhatsApp Setup</h3>
          <span class="pill ${statusCls}">${esc(statusLabel)}</span>
        </div>
        <p class="c-muted" style="font-size:12px;margin:4px 0 12px">
          Simple setup · Next <strong>${winDays} days</strong> mein expiring: <strong>${expiringSoon.length}</strong> member(s)
        </p>

        <!-- 3 Simple Mode Buttons -->
        <div class="wa-mode-tabs" role="tablist">
          <button class="wa-mode-btn ${isServer ? 'active' : ''}" data-mode="server" type="button">
            <strong>Auto Server</strong><span>Easy · 24/7</span>
          </button>
          <button class="wa-mode-btn ${isDirect ? 'active' : ''}" data-mode="direct" type="button">
            <strong>Meta API</strong><span>Direct Key</span>
          </button>
          <button class="wa-mode-btn ${isQueue ? 'active' : ''}" data-mode="queue" type="button">
            <strong>1-Tap Free</strong><span>No Setup</span>
          </button>
        </div>

        <form id="waCfgForm" class="mt-12">
          <!-- Always visible: simple ON/OFF & Days -->
          <div class="card" style="padding:12px 14px;margin-bottom:10px">
            <div class="flex-between">
              <div>
                <div style="font-weight:700;font-size:13.5px">Auto Reminder</div>
                <div class="c-muted" style="font-size:11.5px">Send message before expiry</div>
              </div>
              <div class="flex-center" style="gap:10px">
                <div class="flex-center" style="gap:5px">
                  <input class="input" name="days" type="number" min="1" max="30" value="${winDays}" style="width:58px;min-height:38px;padding:6px 8px;text-align:center;font-weight:700" aria-label="Days before expiry" />
                  <span class="c-muted" style="font-size:11.5px">days</span>
                </div>
                <button class="ios-toggle ${cfg.enabled ? 'on' : ''}" id="waModalToggle" type="button" role="switch" aria-checked="${cfg.enabled ? 'true' : 'false'}" aria-label="Toggle Auto Reminder"></button>
              </div>
            </div>
            <input type="hidden" name="enabled" id="waEnabledHidden" value="${cfg.enabled ? '1' : '0'}" />
          </div>

          <!-- Hidden draft fields preserve values across tab switches -->
          <input type="hidden" id="waKeepProxy" value="${esc(cfg.serverProxyUrl || '')}" />
          <input type="hidden" id="waKeepPhoneId" value="${esc(cfg.phoneNumberId || '')}" />
          <input type="hidden" id="waKeepToken" value="${esc(cfg.accessToken || '')}" />
          <input type="hidden" id="waKeepTpl" value="${esc(cfg.templateName || '')}" />

          ${isServer ? `
            <div class="card" style="padding:14px;margin-bottom:10px">
              <div class="field" style="margin-bottom:10px">
                <label>Server Link (sirf yeh 1 link daalo)</label>
                <input class="input" name="proxyUrl" id="waProxyUrlInput" value="${esc(cfg.serverProxyUrl || '')}" placeholder="https://your-server.onrender.com" />
              </div>
              <div class="btn-row">
                <button class="btn-secondary" style="flex:1" id="waCheckServerBtn" type="button">Check Server</button>
                <button class="btn-primary" style="flex:1.4" type="submit">Save</button>
              </div>
              <div id="waHealthOut" class="c-muted" style="font-size:11.8px;margin-top:8px;min-height:14px"></div>
            </div>
          ` : isDirect ? `
            <div class="card" style="padding:14px;margin-bottom:10px">
              <div class="field">
                <label>Phone Number ID</label>
                <input class="input" name="phoneId" id="waPhoneIdInput" value="${esc(cfg.phoneNumberId || '')}" placeholder="1526669617197291" />
              </div>
              <div class="field">
                <label>Access Token (Meta Permanent Token)</label>
                <input class="input" name="token" id="waTokenInput" type="password" value="${esc(cfg.accessToken || '')}" placeholder="EAAG..." />
              </div>
              <div class="field" style="margin-bottom:10px">
                <label>Template Name (optional)</label>
                <input class="input" name="tpl" id="waTplInput" value="${esc(cfg.templateName || '')}" placeholder="gym_fee_reminder" />
              </div>
              <button class="btn-primary w-full" type="submit">Save Meta API</button>
            </div>
          ` : `
            <div class="msg-preview-box" style="margin-bottom:10px">
              <div style="font-size:11px;font-weight:700;color:var(--accent);margin-bottom:4px">FREE 1-TAP MESSAGE PREVIEW</div>
              <div>${esc(previewMsg)}</div>
            </div>
            <div class="btn-row">
              <button class="btn-primary" style="flex:1.4" type="button" id="openQueueDirectBtn">Open Reminders Queue</button>
              <button class="btn-secondary" style="flex:1" type="submit">Save Days</button>
            </div>
          `}
        </form>

        ${!isQueue ? `
          <div class="card mt-8" style="padding:13px">
            <div style="font-weight:700;font-size:13.5px;margin-bottom:7px">1. Quick Test Message</div>
            <div class="btn-row">
              <input class="input" id="waTestPhone" type="tel" style="flex:1;min-width:140px" placeholder="10-digit WhatsApp no." value="${esc(s.profile.phone || '')}" />
              <button class="btn-wa" id="waSendTestBtn" type="button">${svgIcon('wa')}<span>Send Test</span></button>
            </div>
            <div id="waTestResult" class="c-muted" style="font-size:11.8px;margin-top:7px;min-height:14px"></div>
          </div>
        ` : ''}

        ${isServer ? `
          <div class="card mt-8" style="padding:13px">
            <div style="font-weight:700;font-size:13.5px;margin-bottom:4px">2. Sync Members (${s.members.length})</div>
            <div class="c-muted" style="font-size:11.4px;margin-bottom:8px">Isse server ko sab expiry dates mil jayengi (daily 9 AM auto send).</div>
            <div class="btn-row">
              <input class="input" id="waSyncPwd" type="password" style="flex:1;min-width:130px" placeholder="Server Password" />
              <button class="btn-secondary" id="waSyncBtn" type="button">Sync Now</button>
            </div>
            <div id="waSyncResult" class="c-muted" style="font-size:11.8px;margin-top:7px;min-height:14px"></div>
          </div>
        ` : ''}

        <div class="divider"></div>
        <div class="flex-between" style="margin-bottom:8px">
          <strong style="font-size:13px">Easy Guide</strong>
          <div class="flex-center" style="gap:4px">
            <button class="chip ${guideLang === 'Hinglish' ? 'active' : ''}" id="waGuideHi" type="button" style="min-height:28px;padding:0 10px;font-size:11px">Hinglish</button>
            <button class="chip ${guideLang === 'English' ? 'active' : ''}" id="waGuideEn" type="button" style="min-height:28px;padding:0 10px;font-size:11px">English</button>
          </div>
        </div>
        ${stepItems.map(([n, body]) => `
          <div class="wizard-step">
            <div class="wizard-num">${n}</div>
            <div class="wizard-body">${body}</div>
          </div>
        `).join('')}
      `);

      const getCurrentValues = () => ({
        serverProxyUrl: String((document.getElementById('waProxyUrlInput') || document.getElementById('waKeepProxy')).value || '').trim().replace(/\/$/, ''),
        phoneNumberId: String((document.getElementById('waPhoneIdInput') || document.getElementById('waKeepPhoneId')).value || '').trim(),
        accessToken: String((document.getElementById('waTokenInput') || document.getElementById('waKeepToken')).value || '').trim(),
        templateName: String((document.getElementById('waTplInput') || document.getElementById('waKeepTpl')).value || '').trim()
      });

      const persistDraft = (modeVal = inferredMode, enabledOverride = null) => {
        const vals = getCurrentValues();
        const daysEl = document.querySelector('#waCfgForm input[name="days"]');
        if (daysEl) s.profile.autoQueueDays = Math.min(30, Math.max(1, Number(daysEl.value) || 7));
        const enEl = document.getElementById('waEnabledHidden');
        const enabledVal = enabledOverride !== null ? enabledOverride : (enEl ? enEl.value === '1' : !!cfg.enabled);
        s.profile.waCloud = { ...cfg, ...vals, mode: modeVal, enabled: enabledVal };
        saveState('wa_settings');
      };

      // Switch between the 3 simple mode tabs without losing any saved input
      document.querySelectorAll('.wa-mode-btn').forEach((btn) => {
        btn.onclick = () => {
          const nextMode = btn.getAttribute('data-mode');
          persistDraft(nextMode);
          openAutoWaSettingsModal(guideLang, nextMode);
        };
      });

      // Simple ON/OFF toggle
      const modalToggle = document.getElementById('waModalToggle');
      if (modalToggle) {
        modalToggle.onclick = () => {
          const hidden = document.getElementById('waEnabledHidden');
          const nextOn = hidden.value !== '1';
          hidden.value = nextOn ? '1' : '0';
          modalToggle.classList.toggle('on', nextOn);
          modalToggle.setAttribute('aria-checked', nextOn ? 'true' : 'false');
          persistDraft(inferredMode, nextOn);
          showToast(nextOn ? 'Auto reminder ON' : 'Auto reminder OFF');
        };
      }

      document.getElementById('waGuideHi').onclick = () => { persistDraft(inferredMode); openAutoWaSettingsModal('Hinglish', inferredMode); };
      document.getElementById('waGuideEn').onclick = () => { persistDraft(inferredMode); openAutoWaSettingsModal('English', inferredMode); };

      const qBtn = document.getElementById('openQueueDirectBtn');
      if (qBtn) qBtn.onclick = openRemindersModal;

      document.getElementById('waCfgForm').onsubmit = (e) => {
        e.preventDefault();
        persistDraft(inferredMode);
        showToast('Saved! Settings ready.');
        openAutoWaSettingsModal(guideLang, inferredMode);
      };

      // One-tap Check / Wake Server button for Render / Railway
      const checkBtn = document.getElementById('waCheckServerBtn');
      if (checkBtn) {
        checkBtn.onclick = async () => {
          const out = document.getElementById('waHealthOut');
          const base = String(document.getElementById('waProxyUrlInput').value || '').trim().replace(/\/$/, '');
          if (!base || !/^https?:\/\//i.test(base)) {
            out.className = 'c-expired';
            out.textContent = 'Pehle valid link daalo (https://...onrender.com)';
            return;
          }
          persistDraft('server');
          checkBtn.disabled = true;
          out.className = 'c-muted';
          out.textContent = 'Checking server... (agar sleep mein ho to 30 sec lag sakta hai)';
          const ctrl = new AbortController();
          const timer = setTimeout(() => ctrl.abort(), 35000);
          try {
            const res = await fetch(`${base}/health`, { signal: ctrl.signal });
            clearTimeout(timer);
            const json = await res.json().catch(() => ({}));
            if (res.ok && json.ok) {
              if (json.whatsappConfigured) {
                out.className = 'c-active';
                out.textContent = 'Server ON & WhatsApp Ready! Ab Send Test dabao.';
              } else {
                out.className = 'c-expiring';
                out.textContent = 'Server ON hai, par Render env mein META_PHONE_NUMBER_ID / META_ACCESS_TOKEN missing hai.';
              }
            } else {
              out.className = 'c-expired';
              out.textContent = `Server reply HTTP ${res.status}. Link check karo.`;
            }
          } catch (_) {
            clearTimeout(timer);
            out.className = 'c-expired';
            out.textContent = 'Server abhi band/sleep mein hai ya link galat hai. 30 sec baad dubara Check dabao.';
          }
          checkBtn.disabled = false;
        };
      }

      const sendBtn = document.getElementById('waSendTestBtn');
      if (sendBtn) {
        sendBtn.onclick = async () => {
          const out = document.getElementById('waTestResult');
          const phone = String(document.getElementById('waTestPhone').value || '').trim();
          if (!phone) { out.className = 'c-expired'; out.textContent = '10-digit WhatsApp number daalo.'; return; }
          const vals = getCurrentValues();
          const draft = isServer
            ? { enabled: true, serverProxyUrl: vals.serverProxyUrl, templateName: vals.templateName }
            : { enabled: true, serverProxyUrl: '', phoneNumberId: vals.phoneNumberId, accessToken: vals.accessToken, templateName: vals.templateName };
          persistDraft(inferredMode, true);
          sendBtn.disabled = true;
          out.className = 'c-muted';
          out.textContent = 'Test message bhej rahe hain...';
          const res = await D.sendViaWhatsAppCloudApi(draft, phone, previewMsg);
          sendBtn.disabled = false;
          if (res.ok) {
            out.className = 'c-active';
            out.textContent = `Sent! Message WhatsApp par gaya (ID: ${res.id || 'OK'})`;
            showToast('Test WhatsApp sent!');
          } else {
            out.className = 'c-expired';
            out.textContent = `${res.error}`;
          }
        };
      }

      const syncBtn = document.getElementById('waSyncBtn');
      if (syncBtn) {
        syncBtn.onclick = async () => {
          const out = document.getElementById('waSyncResult');
          const base = String(document.getElementById('waProxyUrlInput').value || '').trim().replace(/\/$/, '');
          const password = String(document.getElementById('waSyncPwd').value || '');
          if (!base) { out.className = 'c-expired'; out.textContent = 'Pehle Server Link daalo.'; return; }
          if (!password) { out.className = 'c-expired'; out.textContent = 'Render ka OWNER_PASSWORD daalo.'; return; }
          syncBtn.disabled = true;
          out.className = 'c-muted';
          out.textContent = 'Members sync ho rahe hain...';
          try {
            const authRes = await fetch(`${base}/api/auth/login`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json' },
              body: JSON.stringify({ role: 'owner', password })
            });
            const authJson = await authRes.json().catch(() => ({}));
            if (!authRes.ok || !authJson.token) {
              out.className = 'c-expired';
              out.textContent = `Password galat hai: ${authJson.error || 'HTTP ' + authRes.status}`;
              syncBtn.disabled = false;
              return;
            }
            const syncRes = await fetch(`${base}/api/sync/members`, {
              method: 'POST',
              headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${authJson.token}` },
              body: JSON.stringify({ gymName: s.profile.gymName || 'GymChief', members: s.members })
            });
            const syncJson = await syncRes.json().catch(() => ({}));
            if (!syncRes.ok) {
              out.className = 'c-expired';
              out.textContent = `Sync fail: ${syncJson.error || 'HTTP ' + syncRes.status}`;
            } else {
              out.className = 'c-active';
              out.textContent = `Synced ${syncJson.count ?? s.members.length} members! Daily auto reminder set.`;
              showToast('Synced members to server!');
            }
          } catch (_) {
            out.className = 'c-expired';
            out.textContent = 'Server reach nahi hua — pehle Check Server dabao (30 sec wait).';
          }
          syncBtn.disabled = false;
        };
      }
    }

    function openGroupsModal() {
      const s = getState();
      openModal(`
        <h3 class="sheet-title">Member groups &amp; batches</h3>
        <div class="list-stack">
          ${s.groups.map((g) => `
            <div class="card flex-between">
              <div><strong>${esc(g.name)}</strong><div class="c-muted" style="font-size:12px">${esc(g.desc || '')}</div></div>
              <button class="icon-btn" data-del-grp="${esc(g.id)}" type="button" style="color:var(--muted)">×</button>
            </div>
          `).join('')}
        </div>
        <form id="grpForm" class="mt-12">
          <div class="field"><label>Batch name</label><input class="input" name="name" placeholder="e.g. Ladies Batch" required /></div>
          <div class="field"><label>Timing</label><input class="input" name="desc" placeholder="e.g. 10:00 AM - 12:00 PM" /></div>
          <button class="btn-primary w-full" type="submit">+ Add group</button>
        </form>
      `);
      document.querySelectorAll('[data-del-grp]').forEach((b) => {
        b.onclick = () => {
          s.groups = s.groups.filter((x) => x.id !== b.getAttribute('data-del-grp'));
          saveState();
          openGroupsModal();
        };
      });
      document.getElementById('grpForm').onsubmit = (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        s.groups.push({ id: uid('g'), name: String(fd.get('name')).trim(), desc: String(fd.get('desc') || '').trim() });
        saveState();
        openGroupsModal();
        showToast('Batch added');
      };
    }

    function openDuesModal() {
      const s = getState();
      const dues = s.members.filter((m) => memberDue(m) > 0);
      const total = dues.reduce((sum, m) => sum + memberDue(m), 0);
      openModal(`
        <h3 class="sheet-title">Pending dues (${esc(fmtMoney(total, true))})</h3>
        ${dues.length === 0 ? `<p class="c-muted" style="text-align:center">No pending dues! All fees collected.</p>` : `
          <div class="list-stack">
            ${dues.map((m) => `
              <div class="card flex-between">
                <div>
                  <strong>${esc(m.fullName)}</strong>
                  <div class="c-expired" style="font-size:12.5px;font-weight:700">Due ${esc(fmtMoney(memberDue(m), true))}</div>
                </div>
                <div class="flex-center">
                  <button class="btn-secondary" style="min-height:40px;padding:0 10px" data-due-pay="${esc(m.id)}" type="button">Pay</button>
                  <button class="btn-wa" data-due-wa="${esc(m.id)}" type="button">${svgIcon('wa')}</button>
                </div>
              </div>
            `).join('')}
          </div>
        `}
        <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
      `);
      document.getElementById('cancelModal').onclick = closeModal;
      document.querySelectorAll('[data-due-pay]').forEach((b) => {
        b.onclick = () => openPaymentModal(b.getAttribute('data-due-pay'));
      });
      document.querySelectorAll('[data-due-wa]').forEach((b) => {
        b.onclick = () => {
          const m = s.members.find((x) => x.id === b.getAttribute('data-due-wa'));
          if (m) openWhatsApp(m.phone, fillTemplate(s.templates[1].body, m));
        };
      });
    }

    function openPaymentQrModal() {
      const s = getState();
      const upiLink = s.profile.upiId
        ? `upi://pay?pa=${encodeURIComponent(s.profile.upiId)}&pn=${encodeURIComponent(s.profile.gymName || 'GymChief')}&cu=INR`
        : '';
      openModal(`
        <h3 class="sheet-title">Payment QR code &amp; UPI</h3>
        ${s.profile.qrDataUrl
          ? `<img src="${s.profile.qrDataUrl}" alt="Gym UPI QR" class="qr-preview" loading="lazy" decoding="async" />`
          : `<div class="empty-state"><p style="margin:0">Upload your GPay / PhonePe / Paytm QR photo so members can scan right off your phone (works offline!).</p></div>`}
        <form id="qrForm" class="mt-12">
          <div class="field"><label>Your UPI ID</label><input class="input" name="upiId" value="${esc(s.profile.upiId || '')}" placeholder="yourname@okaxis" /></div>
          <label class="btn-secondary w-full" style="cursor:pointer">
            Upload QR photo from gallery
            <input type="file" accept="image/*" id="qrFileInput" style="display:none" />
          </label>
          <div class="btn-row mt-12">
            ${upiLink ? `<a class="btn-primary" style="flex:1;text-decoration:none" href="${upiLink}">Open UPI app</a>` : ''}
            <button class="btn-primary" style="flex:1" type="submit">Save UPI ID</button>
          </div>
          ${s.profile.qrDataUrl ? `<button class="btn-danger w-full mt-8" id="removeQrBtn" type="button">Remove QR photo</button>` : ''}
        </form>
      `);
      document.getElementById('qrFileInput').onchange = (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        const reader = new FileReader();
        reader.onload = () => {
          const img = new Image();
          img.onload = () => {
            const max = 420;
            const scale = Math.min(1, max / Math.max(img.width, img.height));
            const c = document.createElement('canvas');
            c.width = Math.round(img.width * scale);
            c.height = Math.round(img.height * scale);
            c.getContext('2d').drawImage(img, 0, 0, c.width, c.height);
            s.profile.qrDataUrl = c.toDataURL('image/jpeg', 0.85);
            saveState();
            showToast('QR photo saved!');
            openPaymentQrModal();
          };
          img.src = String(reader.result);
        };
        reader.readAsDataURL(file);
      };
      const rm = document.getElementById('removeQrBtn');
      if (rm) rm.onclick = () => { s.profile.qrDataUrl = ''; saveState(); openPaymentQrModal(); };
      document.getElementById('qrForm').onsubmit = (e) => {
        e.preventDefault();
        s.profile.upiId = String(new FormData(e.target).get('upiId') || '').trim();
        saveState();
        showToast('UPI ID saved');
        openPaymentQrModal();
        render();
      };
    }

    function openPtModal() {
      const s = getState();
      const pts = s.members.filter((m) => m.pt);
      openModal(`
        <h3 class="sheet-title">Personal training (${pts.length})</h3>
        ${pts.length === 0 ? `<p class="c-muted">Mark "Personal training: Yes" when adding a member to track PT clients here.</p>` : `
          <div class="list-stack">
            ${pts.map((m) => `
              <div class="card flex-between">
                <div><strong>${esc(m.fullName)}</strong><div class="c-muted" style="font-size:12px">${esc(m.planName)} · ${esc(m.slot)}</div></div>
                <button class="btn-wa" data-pt-wa="${esc(m.id)}" type="button">${svgIcon('wa')}</button>
              </div>
            `).join('')}
          </div>
        `}
        <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
      `);
      document.getElementById('cancelModal').onclick = closeModal;
      document.querySelectorAll('[data-pt-wa]').forEach((b) => {
        b.onclick = () => {
          const m = s.members.find((x) => x.id === b.getAttribute('data-pt-wa'));
          if (m) openWhatsApp(m.phone, fillTemplate(s.templates[3].body, m));
        };
      });
    }

    function openEnquiriesModal() {
      const s = getState();
      openModal(`
        <h3 class="sheet-title">Walk-in enquiries (${s.enquiries.length})</h3>
        <div class="list-stack">
          ${s.enquiries.map((q) => `
            <div class="card flex-between">
              <div style="min-width:0">
                <strong>${esc(q.name)}</strong> <span class="pill pill-olive">${esc(q.status)}</span>
                <div class="c-muted" style="font-size:12px">${esc(q.phone)} · ${esc(q.goal || 'Fitness')}</div>
              </div>
              <div class="flex-center">
                <button class="btn-secondary" style="min-height:38px;padding:0 9px;font-size:11.5px" data-conv-enq="${esc(q.id)}" type="button">Join</button>
                <button class="btn-wa" data-wa-enq="${esc(q.id)}" type="button">${svgIcon('wa')}</button>
              </div>
            </div>
          `).join('')}
        </div>
        <form id="enqForm" class="mt-12">
          <div class="row-2">
            <div class="field"><label>Name *</label><input class="input" name="name" required placeholder="Lead name" /></div>
            <div class="field"><label>Phone *</label><input class="input" name="phone" type="tel" required placeholder="10-digit" /></div>
          </div>
          <div class="field"><label>Goal / notes</label><input class="input" name="goal" placeholder="e.g. Weight loss, evening batch" /></div>
          <button class="btn-primary w-full" type="submit">+ Add enquiry</button>
        </form>
      `);
      document.querySelectorAll('[data-wa-enq]').forEach((b) => {
        b.onclick = () => {
          const q = s.enquiries.find((x) => x.id === b.getAttribute('data-wa-enq'));
          if (q) openWhatsApp(q.phone, `Hi ${q.name}, thanks for visiting ${s.profile.gymName}! Let us know when you would like to start your workout.`);
        };
      });
      document.querySelectorAll('[data-conv-enq]').forEach((b) => {
        b.onclick = () => {
          const q = s.enquiries.find((x) => x.id === b.getAttribute('data-conv-enq'));
          if (!q) return;
          const p = s.plans[0];
          const now = Date.now();
          s.members.unshift({
            id: uid('m'), code: nextMemberCode(), fullName: q.name, phone: q.phone,
            planName: p.name, startDate: now, expiryDate: now + p.durationDays * D.DAY_MS,
            totalFee: p.price, amountPaid: p.price, slot: 'Morning', pt: false, isSample: false
          });
          s.payments.unshift({
            id: uid('pay'), memberId: '', memberName: q.name, amount: p.price,
            date: now, method: 'UPI', receipt: nextReceiptNo(), notes: 'Converted enquiry', isSample: false
          });
          s.enquiries = s.enquiries.filter((x) => x.id !== q.id);
          saveState();
          render();
          showToast(`${q.name} converted to member!`);
          openEnquiriesModal();
        };
      });
      document.getElementById('enqForm').onsubmit = (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        s.enquiries.unshift({
          id: uid('enq'), name: String(fd.get('name')).trim(),
          phone: String(fd.get('phone')).trim(), goal: String(fd.get('goal') || '').trim(),
          status: 'New'
        });
        saveState();
        openEnquiriesModal();
        showToast('Enquiry added');
      };
    }

    function openProductsModal() {
      const s = getState();
      openModal(`
        <h3 class="sheet-title">Products &amp; supplements</h3>
        <div class="list-stack">
          ${s.products.map((pr) => `
            <div class="card flex-between">
              <div>
                <strong>${esc(pr.name)}</strong>
                <div class="c-muted" style="font-size:12px">₹${pr.price} · Stock: ${pr.stock}</div>
              </div>
              <div class="flex-center">
                <button class="btn-primary" style="min-height:38px;padding:0 12px;font-size:12px" data-sell-pr="${esc(pr.id)}" type="button">Sell 1</button>
                <button class="icon-btn" data-del-pr="${esc(pr.id)}" type="button" style="color:var(--muted)">×</button>
              </div>
            </div>
          `).join('')}
        </div>
        <form id="prodForm" class="mt-12">
          <div class="field"><label>Product name</label><input class="input" name="name" required placeholder="e.g. BCAA 300g" /></div>
          <div class="row-2">
            <div class="field"><label>Price (₹)</label><input class="input" name="price" type="number" min="1" required /></div>
            <div class="field"><label>Stock qty</label><input class="input" name="stock" type="number" min="0" value="5" required /></div>
          </div>
          <button class="btn-primary w-full" type="submit">+ Add product</button>
        </form>
      `);
      document.querySelectorAll('[data-sell-pr]').forEach((b) => {
        b.onclick = () => {
          const pr = s.products.find((x) => x.id === b.getAttribute('data-sell-pr'));
          if (!pr || pr.stock <= 0) { showToast('Out of stock'); return; }
          pr.stock -= 1;
          s.payments.unshift({
            id: uid('pay'), memberId: '', memberName: `Store: ${pr.name}`, amount: pr.price,
            date: Date.now(), method: 'UPI', receipt: nextReceiptNo(), notes: 'Product sale', isSample: false
          });
          saveState();
          render();
          showToast(`Sold ${pr.name} (+₹${pr.price})`);
          openProductsModal();
        };
      });
      document.querySelectorAll('[data-del-pr]').forEach((b) => {
        b.onclick = () => { s.products = s.products.filter((x) => x.id !== b.getAttribute('data-del-pr')); saveState(); openProductsModal(); };
      });
      document.getElementById('prodForm').onsubmit = (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        s.products.push({
          id: uid('pr'), name: String(fd.get('name')).trim(),
          price: Math.max(0, Number(fd.get('price')) || 0), stock: Math.max(0, Number(fd.get('stock')) || 0)
        });
        saveState();
        openProductsModal();
        showToast('Product added');
      };
    }

    function openWorkoutsModal() {
      const s = getState();
      openModal(`
        <h3 class="sheet-title">Workout plans</h3>
        <div class="list-stack">
          ${s.workouts.map((w) => `
            <div class="card">
              <div class="flex-between">
                <div><strong>${esc(w.name)}</strong> <span class="pill pill-olive">${esc(w.level)}</span></div>
                <button class="btn-wa" data-wa-wk="${esc(w.id)}" type="button">${svgIcon('wa')}<span>Share</span></button>
              </div>
              <p class="c-muted" style="font-size:12.2px;margin:8px 0 0;line-height:1.45">${esc(w.details)}</p>
            </div>
          `).join('')}
        </div>
        <form id="wkForm" class="mt-12">
          <div class="row-2">
            <div class="field"><label>Plan name</label><input class="input" name="name" required placeholder="e.g. Fat Loss 5-Day" /></div>
            <div class="field"><label>Level</label><select class="select" name="level"><option>Beginner</option><option>Intermediate</option><option>Advanced</option></select></div>
          </div>
          <div class="field"><label>Weekly routine</label><textarea class="textarea" name="details" required placeholder="Mon: Chest..."></textarea></div>
          <button class="btn-primary w-full" type="submit">+ Add workout plan</button>
        </form>
      `);
      document.querySelectorAll('[data-wa-wk]').forEach((b) => {
        b.onclick = () => {
          const w = s.workouts.find((x) => x.id === b.getAttribute('data-wa-wk'));
          if (w) window.open(`https://wa.me/?text=${encodeURIComponent(`${s.profile.gymName} — ${w.name} (${w.level})\n\n${w.details}`)}`, '_blank', 'noopener');
        };
      });
      document.getElementById('wkForm').onsubmit = (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        s.workouts.unshift({ id: uid('w'), name: String(fd.get('name')).trim(), level: String(fd.get('level')), details: String(fd.get('details')).trim() });
        saveState();
        openWorkoutsModal();
        showToast('Workout plan added');
      };
    }

    function openDietsModal() {
      const s = getState();
      openModal(`
        <h3 class="sheet-title">Diet plans</h3>
        <div class="list-stack">
          ${s.diets.map((d) => `
            <div class="card">
              <div class="flex-between">
                <div><strong>${esc(d.name)}</strong><div class="c-accent" style="font-size:11.5px;font-weight:700">${esc(d.goal)}</div></div>
                <button class="btn-wa" data-wa-dt="${esc(d.id)}" type="button">${svgIcon('wa')}<span>Share</span></button>
              </div>
              <p class="c-muted" style="font-size:12.2px;margin:8px 0 0;line-height:1.45">${esc(d.details)}</p>
            </div>
          `).join('')}
        </div>
        <form id="dtForm" class="mt-12">
          <div class="row-2">
            <div class="field"><label>Diet name</label><input class="input" name="name" required placeholder="e.g. Keto Veg" /></div>
            <div class="field"><label>Goal / kcal</label><input class="input" name="goal" placeholder="Fat loss · 1600 kcal" /></div>
          </div>
          <div class="field"><label>Meals</label><textarea class="textarea" name="details" required placeholder="Breakfast: ..."></textarea></div>
          <button class="btn-primary w-full" type="submit">+ Add diet plan</button>
        </form>
      `);
      document.querySelectorAll('[data-wa-dt]').forEach((b) => {
        b.onclick = () => {
          const d = s.diets.find((x) => x.id === b.getAttribute('data-wa-dt'));
          if (d) window.open(`https://wa.me/?text=${encodeURIComponent(`${s.profile.gymName} — ${d.name} (${d.goal})\n\n${d.details}`)}`, '_blank', 'noopener');
        };
      });
      document.getElementById('dtForm').onsubmit = (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        s.diets.unshift({ id: uid('d'), name: String(fd.get('name')).trim(), goal: String(fd.get('goal') || 'Balanced').trim(), details: String(fd.get('details')).trim() });
        saveState();
        openDietsModal();
        showToast('Diet plan added');
      };
    }

    function openFoodListModal(query = '') {
      const q = query.trim().toLowerCase();
      const items = D.FOOD_LIST.filter((f) => !q || `${f.name} ${f.cat}`.toLowerCase().includes(q));
      openModal(`
        <h3 class="sheet-title">Indian food list</h3>
        <input class="search-input" id="foodSearch" placeholder="Search paneer, egg, oats..." value="${esc(query)}" />
        <div class="list-stack mt-12">
          ${items.map((f) => `
            <div class="card flex-between">
              <div><strong>${esc(f.name)}</strong><div class="c-muted" style="font-size:12px">${esc(f.cat)}</div></div>
              <div style="text-align:right"><strong class="c-accent">${esc(f.protein)} protein</strong><div class="c-muted" style="font-size:11.5px">${f.cal} kcal</div></div>
            </div>
          `).join('')}
        </div>
        <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
      `);
      document.getElementById('cancelModal').onclick = closeModal;
      const el = document.getElementById('foodSearch');
      const runFood = global.GC_PERF ? global.GC_PERF.debounce((val) => {
        openFoodListModal(val);
        const n = document.getElementById('foodSearch');
        if (n) { n.focus(); n.setSelectionRange(val.length, val.length); }
      }, 150) : (val) => openFoodListModal(val);
      el.oninput = (e) => runFood(e.target.value);
    }

    function openExerciseModal(query = '') {
      const q = query.trim().toLowerCase();
      const items = D.EXERCISE_LIBRARY.filter((x) => !q || `${x.name} ${x.muscle}`.toLowerCase().includes(q));
      openModal(`
        <h3 class="sheet-title">Exercise library</h3>
        <input class="search-input" id="exSearch" placeholder="Search chest, back, legs..." value="${esc(query)}" />
        <div class="list-stack mt-12">
          ${items.map((x) => `
            <div class="card flex-between">
              <div><strong>${esc(x.name)}</strong><div class="c-muted" style="font-size:12px">${esc(x.muscle)}</div></div>
              <span class="pill pill-olive">${esc(x.sets)}</span>
            </div>
          `).join('')}
        </div>
        <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
      `);
      document.getElementById('cancelModal').onclick = closeModal;
      const el = document.getElementById('exSearch');
      const runEx = global.GC_PERF ? global.GC_PERF.debounce((val) => {
        openExerciseModal(val);
        const n = document.getElementById('exSearch');
        if (n) { n.focus(); n.setSelectionRange(val.length, val.length); }
      }, 150) : (val) => openExerciseModal(val);
      el.oninput = (e) => runEx(e.target.value);
    }

    function openReportsModal() {
      const s = getState();
      const revMonth = s.payments.filter((p) => isThisMonth(p.date)).reduce((a, p) => a + (Number(p.amount) || 0), 0);
      const expMonth = s.expenses.filter((e) => isThisMonth(e.date)).reduce((a, e) => a + (Number(e.amount) || 0), 0);
      const dues = s.members.reduce((a, m) => a + memberDue(m), 0);
      const active = s.members.filter((m) => memberStatus(m) === 'active').length;
      const expiring = s.members.filter((m) => memberStatus(m) === 'expiring').length;
      const expired = s.members.filter((m) => memberStatus(m) === 'expired').length;
      const profit = revMonth - expMonth;

      openModal(`
        <h3 class="sheet-title">Reports &amp; profit</h3>
        <div class="stats-grid">
          <div class="card"><div class="stat-label">Net revenue (month)</div><div class="stat-val c-active">${esc(fmtMoney(revMonth, true))}</div></div>
          <div class="card"><div class="stat-label">Expenses (month)</div><div class="stat-val c-expired">${esc(fmtMoney(expMonth, true))}</div></div>
          <div class="card"><div class="stat-label">Monthly profit</div><div class="stat-val ${profit >= 0 ? 'c-accent' : 'c-expired'}">${esc(fmtMoney(profit, true))}</div></div>
          <div class="card"><div class="stat-label">Outstanding dues</div><div class="stat-val c-expiring">${esc(fmtMoney(dues, true))}</div></div>
        </div>
        <div class="card mt-12">
          <div class="flex-between" style="font-size:13.5px"><span>Active members</span><strong class="c-active">${active}</strong></div>
          <div class="divider"></div>
          <div class="flex-between" style="font-size:13.5px"><span>Expiring in 7 days</span><strong class="c-expiring">${expiring}</strong></div>
          <div class="divider"></div>
          <div class="flex-between" style="font-size:13.5px"><span>Expired</span><strong class="c-expired">${expired}</strong></div>
        </div>
        <div class="btn-row mt-12">
          <button class="btn-primary" style="flex:1" id="csvExportBtn" type="button">Export members CSV</button>
          <button class="btn-secondary" style="flex:1" id="cancelModal" type="button">Close</button>
        </div>
      `);
      document.getElementById('cancelModal').onclick = closeModal;
      document.getElementById('csvExportBtn').onclick = () => {
        const rows = [['Code', 'Name', 'Phone', 'Plan', 'Expiry', 'TotalFee', 'Paid', 'Due', 'Slot']];
        s.members.forEach((m) => rows.push([m.code, m.fullName, m.phone, m.planName, fmtDate(m.expiryDate), m.totalFee, m.amountPaid, memberDue(m), m.slot]));
        const csv = rows.map((r) => r.map((v) => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')).join('\n');
        const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
        const a = document.createElement('a');
        a.href = URL.createObjectURL(blob);
        a.download = `gymchief-members-${todayKey()}.csv`;
        a.click();
        showToast('CSV exported');
      };
    }

    function openImportCsvModal() {
      const s = getState();
      openModal(`
        <h3 class="sheet-title">Import members (CSV)</h3>
        <p class="c-muted" style="font-size:12.5px">Upload a CSV with columns: <strong>Name, Phone, Plan, Fee</strong> (header row optional).</p>
        <label class="btn-primary w-full mt-8" style="cursor:pointer">
          Choose CSV file
          <input type="file" accept=".csv,text/csv" id="csvImportInput" style="display:none" />
        </label>
        <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
      `);
      document.getElementById('cancelModal').onclick = closeModal;
      document.getElementById('csvImportInput').onchange = (e) => {
        const file = e.target.files?.[0];
        if (!file) return;
        const r = new FileReader();
        r.onload = () => {
          const lines = String(r.result).split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
          let added = 0;
          lines.forEach((ln, idx) => {
            const parts = ln.split(',').map((p) => p.replace(/^"|"$/g, '').trim());
            if (idx === 0 && /name/i.test(parts[0] || '')) return;
            const name = parts[0];
            const phone = parts[1] || '';
            if (!name || !phone) return;
            const fee = Math.max(0, Number(parts[3]) || 1000);
            const now = Date.now();
            s.members.push({
              id: uid('m'), code: nextMemberCode(), fullName: name, phone,
              planName: parts[2] || 'Monthly', startDate: now, expiryDate: now + 30 * D.DAY_MS,
              totalFee: fee, amountPaid: fee, slot: 'Morning', pt: false, isSample: false
            });
            added++;
          });
          saveState();
          render();
          closeModal();
          showToast(`Imported ${added} members`);
        };
        r.readAsText(file);
      };
    }

    function openDoorMachineModal() {
      const s = getState();
      openModal(`
        <h3 class="sheet-title">Door machine &amp; attendance</h3>
        <p class="c-muted" style="font-size:12px;margin-top:-6px">Manual check-in / block / allow attendance log (syncs locally on this device).</p>
        ${s.members.length === 0 ? `<p class="c-muted">Add members first to log check-ins.</p>` : `
          <div class="list-stack">
            ${s.members.slice(0, 12).map((m) => {
              const expired = memberStatus(m) === 'expired';
              return `
                <div class="card flex-between">
                  <div><strong>${esc(m.fullName)}</strong><div class="${expired ? 'c-expired' : 'c-active'}" style="font-size:11.5px">${expired ? 'Blocked (Expired)' : 'Allowed'}</div></div>
                  <button class="btn-secondary" style="min-height:38px;padding:0 12px;font-size:12px" data-door-in="${esc(m.id)}" type="button">${expired ? 'Override in' : 'Check in'}</button>
                </div>
              `;
            }).join('')}
          </div>
        `}
        ${s.doorLogs.length ? `
          <div class="card-title-sm mt-12">Recent logs</div>
          <div class="list-stack mt-8">
            ${s.doorLogs.slice(0, 8).map((l) => `<div class="card flex-between" style="padding:10px 12px;font-size:12.5px"><span><strong>${esc(l.name)}</strong> · ${esc(l.status)}</span><span class="c-muted">${esc(l.time)}</span></div>`).join('')}
          </div>
        ` : ''}
        <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
      `);
      document.getElementById('cancelModal').onclick = closeModal;
      document.querySelectorAll('[data-door-in]').forEach((b) => {
        b.onclick = () => {
          const m = s.members.find((x) => x.id === b.getAttribute('data-door-in'));
          if (!m) return;
          const status = memberStatus(m) === 'expired' ? 'Override Allowed' : 'Checked In';
          s.doorLogs.unshift({ name: m.fullName, status, time: new Date().toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' }) });
          s.doorLogs = s.doorLogs.slice(0, 40);
          saveState();
          showToast(`${m.fullName}: ${status}`);
          openDoorMachineModal();
        };
      });
    }

    function openReceiptsModal() {
      const s = getState();
      openModal(`
        <h3 class="sheet-title">Receipts &amp; documents</h3>
        <form id="recForm">
          <div class="row-2">
            <div class="field"><label>Receipt prefix</label><input class="input" name="prefix" value="${esc(s.profile.receiptPrefix || 'GC')}" /></div>
            <div class="field"><label>GST %</label><input class="input" name="gst" type="number" min="0" max="28" value="${Number(s.profile.gstPercent) || 0}" /></div>
          </div>
          <div class="field"><label>Signature name</label><input class="input" name="sig" value="${esc(s.profile.signatureName || s.profile.ownerName || '')}" /></div>
          <button class="btn-primary w-full mt-8" type="submit">Save receipt settings</button>
        </form>
      `);
      document.getElementById('recForm').onsubmit = (e) => {
        e.preventDefault();
        const fd = new FormData(e.target);
        s.profile.receiptPrefix = String(fd.get('prefix') || 'GC').toUpperCase().slice(0, 6);
        s.profile.gstPercent = Math.max(0, Math.min(28, Number(fd.get('gst')) || 0));
        s.profile.signatureName = String(fd.get('sig') || '').trim();
        saveState();
        closeModal();
        showToast('Receipt settings saved');
      };
    }

    function openUserGuideModal(lang = 'English') {
      const langs = Object.keys(D.HELP_GUIDE_LANGS);
      const tips = D.HELP_GUIDE_LANGS[lang] || D.HELP_GUIDE_LANGS.English;
      openModal(`
        <h3 class="sheet-title">User guide (4 languages)</h3>
        <div class="chips" style="margin-bottom:12px">
          ${langs.map((l) => `<button class="chip ${l === lang ? 'active' : ''}" data-glang="${l}" type="button">${l}</button>`).join('')}
        </div>
        <div class="list-stack">
          ${tips.map(([t, b]) => `<div class="card"><strong>${esc(t)}</strong><p class="c-muted" style="font-size:12.5px;margin:5px 0 0;line-height:1.45">${esc(b)}</p></div>`).join('')}
        </div>
        <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
      `);
      document.getElementById('cancelModal').onclick = closeModal;
      document.querySelectorAll('[data-glang]').forEach((b) => {
        b.onclick = () => openUserGuideModal(b.getAttribute('data-glang'));
      });
    }

    function openAboutModal() {
      openModal(`
        <h3 class="sheet-title">About GymChief &amp; Privacy</h3>
        <div class="card">
          <strong>GymChief Web App (PWA)</strong>
          <p class="c-muted" style="font-size:12.5px;margin:6px 0 0;line-height:1.5">
            Developed by <strong>Shivaraj Biradar</strong>.<br/>
            All gym data is stored privately on this device (localStorage). Export JSON backup regularly for safekeeping.<br/>
            WhatsApp Support: <strong>${esc(D.SUPPORT_PHONE_DISPLAY)}</strong><br/>
            Email: <strong>${esc(D.SUPPORT_EMAIL)}</strong>
          </p>
        </div>
        <button class="btn-secondary w-full mt-12" type="button" id="cancelModal">Close</button>
      `);
      document.getElementById('cancelModal').onclick = closeModal;
    }

    return {
      openRemindersModal,
      openAutoWaSettingsModal,
      openGroupsModal,
      openDuesModal,
      openPaymentQrModal,
      openPtModal,
      openEnquiriesModal,
      openProductsModal,
      openWorkoutsModal,
      openDietsModal,
      openFoodListModal,
      openExerciseModal,
      openReportsModal,
      openImportCsvModal,
      openDoorMachineModal,
      openReceiptsModal,
      openUserGuideModal,
      openAboutModal
    };
  }

  global.createMoreModals = createMoreModals;
})(window);
