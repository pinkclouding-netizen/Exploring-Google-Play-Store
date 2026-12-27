(() => {
  "use strict";

  const STORAGE_KEY = "multicalc_web_state_v1";
  const LANE_META = [
    { code: "A", colorVar: "var(--lane-0)", hex: "#0d7c66" },
    { code: "B", colorVar: "var(--lane-1)", hex: "#255ae6" },
    { code: "C", colorVar: "var(--lane-2)", hex: "#c26d00" },
    { code: "D", colorVar: "var(--lane-3)", hex: "#b8325a" },
  ];

  const KEY_LAYOUT = [
    { label: "C", type: "clear", key: { kind: "clear" }, aria: "Clear" },
    { label: "±", type: "utility", key: { kind: "negate" }, aria: "Toggle sign" },
    { label: "%", type: "utility", key: { kind: "percent" }, aria: "Percent" },
    { label: "÷", type: "operator", key: { kind: "op", value: "÷" }, aria: "Divide" },
    { label: "7", type: "digit", key: { kind: "digit", value: "7" } },
    { label: "8", type: "digit", key: { kind: "digit", value: "8" } },
    { label: "9", type: "digit", key: { kind: "digit", value: "9" } },
    { label: "×", type: "operator", key: { kind: "op", value: "×" }, aria: "Multiply" },
    { label: "4", type: "digit", key: { kind: "digit", value: "4" } },
    { label: "5", type: "digit", key: { kind: "digit", value: "5" } },
    { label: "6", type: "digit", key: { kind: "digit", value: "6" } },
    { label: "−", type: "operator", key: { kind: "op", value: "−" }, aria: "Subtract" },
    { label: "1", type: "digit", key: { kind: "digit", value: "1" } },
    { label: "2", type: "digit", key: { kind: "digit", value: "2" } },
    { label: "3", type: "digit", key: { kind: "digit", value: "3" } },
    { label: "+", type: "operator", key: { kind: "op", value: "+" }, aria: "Add" },
    { label: "0", type: "digit", key: { kind: "digit", value: "0" } },
    { label: ".", type: "digit", key: { kind: "decimal" }, aria: "Decimal point" },
    { label: "", type: "utility", key: { kind: "backspace" }, aria: "Backspace", isBackspace: true },
    { label: "=", type: "equals", key: { kind: "equals" }, aria: "Equals" },
  ];

  const BACKSPACE_SVG =
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<path d="M21 4H8l-7 8 7 8h13a2 2 0 0 0 2-2V6a2 2 0 0 0-2-2z"/>' +
    '<path d="M18 9l-6 6M12 9l6 6"/></svg>';

  const HISTORY_SVG =
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<path d="M3 12a9 9 0 1 0 3-6.7L3 8"/><path d="M3 3v5h5"/><path d="M12 7v5l3 2"/></svg>';

  const CLOSE_SVG =
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" aria-hidden="true">' +
    '<path d="M18 6L6 18M6 6l12 12"/></svg>';

  const TRASH_SVG =
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    '<path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M19 6l-1 14H6L5 6"/></svg>';

  /* ---------------- Expression Evaluator (matches CalcEngine.kt) ---------------- */
  const OPS = new Set(["+", "-", "*", "/"]);

  function normalizeZero(n) {
    return Object.is(n, -0) || Math.abs(n) === 0 ? 0 : n;
  }

  function cleanPrecision(n) {
    if (!Number.isFinite(n)) return n;
    return normalizeZero(Number(n.toPrecision(12)));
  }

  function formatNumber(val) {
    const clean = cleanPrecision(val);
    if (clean === 0) return "0";
    const abs = Math.abs(clean);
    if (abs >= 1e12 || abs < 1e-7) {
      return clean.toExponential(6).replace(/\.?0+e/, "e").toUpperCase();
    }
    const fixed = Number(clean.toFixed(8));
    const [intPart, decPart] = String(fixed).split(".");
    const grouped = Number(intPart).toLocaleString("en-US");
    return decPart ? `${grouped}.${decPart}` : grouped;
  }

  function toPlainToken(val) {
    const clean = cleanPrecision(val);
    if (clean === 0) return "0";
    return String(Number(clean.toFixed(10)));
  }

  function formatExpressionForDisplay(raw) {
    if (!raw) return "";
    let out = "";
    let i = 0;
    while (i < raw.length) {
      const ch = raw[i];
      if (/\d|\./.test(ch)) {
        const start = i;
        while (i < raw.length && /[\d.]/.test(raw[i])) i++;
        const token = raw.slice(start, i);
        const [intPart, decPart] = token.split(".");
        const grouped = intPart.replace(/\B(?=(\d{3})+(?!\d))/g, ",");
        out += decPart !== undefined ? `${grouped}.${decPart}` : grouped;
        continue;
      }
      if (ch === "+") out += " + ";
      else if (ch === "−" || ch === "-") {
        const isUnary = i === 0 || "+−-×*÷/(".includes(raw[i - 1]);
        out += isUnary ? "−" : " − ";
      } else if (ch === "×" || ch === "*") out += " × ";
      else if (ch === "÷" || ch === "/") out += " ÷ ";
      else out += ch;
      i++;
    }
    return out.replace(/\s+/g, " ").trim();
  }

  function tokenize(input) {
    const tokens = [];
    let i = 0;
    while (i < input.length) {
      const ch = input[i];
      if (/\s/.test(ch)) {
        i++;
      } else if (ch === "(") {
        const prev = tokens[tokens.length - 1];
        if (prev && (prev.t === "num" || prev.t === "rp")) tokens.push({ t: "op", v: "*" });
        tokens.push({ t: "lp" });
        i++;
      } else if (ch === ")") {
        tokens.push({ t: "rp" });
        i++;
      } else if (OPS.has(ch)) {
        const prev = tokens[tokens.length - 1];
        const isUnaryMinus = ch === "-" && (!prev || prev.t === "op" || prev.t === "lp");
        if (isUnaryMinus) {
          if (input[i + 1] === "(") {
            tokens.push({ t: "num", v: -1, pct: false });
            tokens.push({ t: "op", v: "*" });
            i++;
          } else {
            const read = readNumber(input, i + 1, true);
            tokens.push(read.token);
            i = read.next;
          }
        } else {
          tokens.push({ t: "op", v: ch });
          i++;
        }
      } else if (/\d|\./.test(ch)) {
        const prev = tokens[tokens.length - 1];
        if (prev && (prev.t === "rp" || (prev.t === "num" && prev.pct))) {
          tokens.push({ t: "op", v: "*" });
        }
        const read = readNumber(input, i, false);
        tokens.push(read.token);
        i = read.next;
      } else if (ch === "%") {
        const prev = tokens[tokens.length - 1];
        if (prev && prev.t === "num" && !prev.pct) {
          prev.pct = true;
        } else {
          throw new Error("INVALID");
        }
        i++;
      } else {
        throw new Error("INVALID");
      }
    }
    return tokens;
  }

  function readNumber(input, start, negative) {
    let i = start;
    let sawDot = false;
    while (i < input.length) {
      const c = input[i];
      if (/\d/.test(c)) i++;
      else if (c === "." && !sawDot) {
        sawDot = true;
        i++;
      } else break;
    }
    const raw = input.slice(start, i);
    if (!raw || raw === ".") throw new Error("INVALID");
    const num = Number(raw.startsWith(".") ? "0" + raw : raw) * (negative ? -1 : 1);
    let pct = false;
    if (input[i] === "%") {
      pct = true;
      i++;
    }
    return { token: { t: "num", v: num, pct }, next: i };
  }

  function evaluate(rawExpression) {
    const trimmed = (rawExpression || "").trim();
    if (!trimmed) return { kind: "empty" };

    let expr = trimmed
      .replaceAll("×", "*")
      .replaceAll("÷", "/")
      .replaceAll("−", "-")
      .replaceAll(",", "")
      .replaceAll(" ", "");

    while (expr.length && OPS.has(expr[expr.length - 1])) {
      expr = expr.slice(0, -1);
    }
    if (!expr) return { kind: "empty" };

    const open = (expr.match(/\(/g) || []).length;
    const close = (expr.match(/\)/g) || []).length;
    if (open > close) expr += ")".repeat(open - close);

    try {
      const tokens = tokenize(expr);
      if (!tokens.length) return { kind: "empty" };
      let pos = 0;

      const peek = () => tokens[pos];
      const next = () => tokens[pos++];
      const lookAheadNotMulDiv = () => {
        const after = tokens[pos + 1];
        return !(after && after.t === "op" && (after.v === "*" || after.v === "/"));
      };

      const parseAddSub = () => {
        let left = parseMulDiv();
        while (true) {
          const op = peek();
          if (!op || op.t !== "op" || (op.v !== "+" && op.v !== "-")) break;
          next();
          const tok = peek();
          let right;
          if (tok && tok.t === "num" && tok.pct && lookAheadNotMulDiv()) {
            next();
            right = (left * tok.v) / 100;
          } else {
            right = parseMulDiv();
          }
          left = op.v === "+" ? left + right : left - right;
        }
        return left;
      };

      const parseMulDiv = () => {
        let left = parsePrimary();
        while (true) {
          const op = peek();
          if (!op || op.t !== "op" || (op.v !== "*" && op.v !== "/")) break;
          next();
          const right = parsePrimary();
          if (op.v === "*") {
            left *= right;
          } else {
            if (right === 0) throw new Error("DIV_ZERO");
            left /= right;
          }
        }
        return left;
      };

      const parsePrimary = () => {
        const tok = peek();
        if (!tok) throw new Error("INVALID");
        if (tok.t === "num") {
          next();
          return tok.pct ? tok.v / 100 : tok.v;
        }
        if (tok.t === "lp") {
          next();
          const val = parseAddSub();
          if (!peek() || peek().t !== "rp") throw new Error("INVALID");
          next();
          return val;
        }
        throw new Error("INVALID");
      };

      const val = cleanPrecision(parseAddSub());
      if (pos !== tokens.length || !Number.isFinite(val)) throw new Error("INVALID");
      return { kind: "value", number: val, formatted: formatNumber(val) };
    } catch (err) {
      return { kind: "error", reason: err.message === "DIV_ZERO" ? "div_zero" : "invalid" };
    }
  }

  /* ---------------- Default State & Persistence ---------------- */
  function defaultPanes() {
    return [
      { index: 0, code: "A", label: "Calc A", expression: "", justEvaluated: false, history: [] },
      { index: 1, code: "B", label: "Calc B", expression: "", justEvaluated: false, history: [] },
      { index: 2, code: "C", label: "Calc C", expression: "", justEvaluated: false, history: [] },
      { index: 3, code: "D", label: "Calc D", expression: "", justEvaluated: false, history: [] },
    ];
  }

  function loadState() {
    const base = {
      panes: defaultPanes(),
      visibleCount: 2,
      activePaneIndex: 0,
      syncAll: false,
      mode: "box", // "box" | "list"
      keypadFraction: 0.54,
      theme: "light",
      hasSeenGuide: false,
      hasToggledLayout: false,
      historyFilter: null,
      nextHistoryId: 1,
    };
    try {
      const saved = JSON.parse(localStorage.getItem(STORAGE_KEY) || "null");
      if (!saved) return base;
      return { ...base, ...saved, panes: Array.isArray(saved.panes) && saved.panes.length === 4 ? saved.panes : base.panes };
    } catch {
      return base;
    }
  }

  let state = loadState();
  let lastDeleted = null;
  let toastTimer = null;
  let demoTimer = null;
  let confirmCallback = null;
  let renamingIndex = null;

  function saveState() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore storage quota errors
    }
  }

  /* ---------------- DOM References ---------------- */
  const el = {
    resetAllBtn: document.getElementById("resetAllBtn"),
    historyBtn: document.getElementById("historyBtn"),
    historyDot: document.getElementById("historyDot"),
    themeToggleBtn: document.getElementById("themeToggleBtn"),
    themeIconDark: document.getElementById("themeIconDark"),
    themeIconLight: document.getElementById("themeIconLight"),
    countSegs: Array.from(document.querySelectorAll(".count-seg")),
    layoutToggleWrap: document.getElementById("layoutToggleWrap"),
    layoutPulseHalo: document.getElementById("layoutPulseHalo"),
    modeToggleBtn: document.getElementById("modeToggleBtn"),
    iconBoxMode: document.getElementById("iconBoxMode"),
    iconListMode: document.getElementById("iconListMode"),
    boxLayout: document.getElementById("boxLayout"),
    boxPanes: document.getElementById("boxPanes"),
    summaryBar: document.getElementById("summaryBar"),
    summaryLabel: document.getElementById("summaryLabel"),
    summaryValue: document.getElementById("summaryValue"),
    summaryMeta: document.getElementById("summaryMeta"),
    keypadSheet: document.getElementById("keypadSheet"),
    splitHandle: document.getElementById("splitHandle"),
    ratioBadge: document.getElementById("ratioBadge"),
    targetIndicator: document.getElementById("targetIndicator"),
    syncAllBtn: document.getElementById("syncAllBtn"),
    syncAllLabel: document.getElementById("syncAllLabel"),
    sharedKeypad: document.getElementById("sharedKeypad"),
    listLayout: document.getElementById("listLayout"),
    listPanes: document.getElementById("listPanes"),
    scrollDownPrompt: document.getElementById("scrollDownPrompt"),
    guideOverlay: document.getElementById("guideOverlay"),
    guideDemoBox: document.getElementById("guideDemoBox"),
    guideTryListBtn: document.getElementById("guideTryListBtn"),
    guideDoneBtn: document.getElementById("guideDoneBtn"),
    historyOverlay: document.getElementById("historyOverlay"),
    historyFilters: document.getElementById("historyFilters"),
    historyList: document.getElementById("historyList"),
    clearHistoryBtn: document.getElementById("clearHistoryBtn"),
    closeHistoryBtn: document.getElementById("closeHistoryBtn"),
    summaryOverlay: document.getElementById("summaryOverlay"),
    summaryGrid: document.getElementById("summaryGrid"),
    closeSummaryBtn: document.getElementById("closeSummaryBtn"),
    renameOverlay: document.getElementById("renameOverlay"),
    renameInput: document.getElementById("renameInput"),
    renameCancelBtn: document.getElementById("renameCancelBtn"),
    renameSaveBtn: document.getElementById("renameSaveBtn"),
    confirmOverlay: document.getElementById("confirmOverlay"),
    confirmTitle: document.getElementById("confirmTitle"),
    confirmMessage: document.getElementById("confirmMessage"),
    confirmCancelBtn: document.getElementById("confirmCancelBtn"),
    confirmActionBtn: document.getElementById("confirmActionBtn"),
    toast: document.getElementById("toast"),
    toastMessage: document.getElementById("toastMessage"),
    toastUndoBtn: document.getElementById("toastUndoBtn"),
    workspace: document.getElementById("workspace"),
  };

  /* ---------------- Actions ---------------- */
  function showToast(message, showUndo = false) {
    el.toastMessage.textContent = message;
    el.toastUndoBtn.classList.toggle("hidden", !showUndo);
    el.toast.classList.remove("hidden");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      el.toast.classList.add("hidden");
      lastDeleted = null;
    }, showUndo ? 4200 : 2200);
  }

  function applyKeyToPane(pane, key) {
    const isBinaryOp = (c) => ["+", "−", "×", "÷"].includes(c);

    if (key.kind === "clear") {
      pane.expression = "";
      pane.justEvaluated = false;
      return;
    }

    if (key.kind === "backspace") {
      if (pane.justEvaluated) {
        pane.expression = "";
        pane.justEvaluated = false;
      } else {
        pane.expression = pane.expression.slice(0, -1);
      }
      return;
    }

    if (key.kind === "digit") {
      if (pane.justEvaluated) {
        pane.expression = key.value;
        pane.justEvaluated = false;
      } else {
        pane.expression += key.value;
      }
      return;
    }

    if (key.kind === "decimal") {
      if (pane.justEvaluated) {
        pane.expression = "0.";
        pane.justEvaluated = false;
        return;
      }
      const match = pane.expression.match(/(\d*\.?\d*)$/);
      const tail = match ? match[1] : "";
      if (tail.includes(".")) return;
      pane.expression += tail === "" ? "0." : ".";
      return;
    }

    if (key.kind === "op") {
      if (!pane.expression) {
        if (key.value === "−") pane.expression = "−";
        return;
      }
      pane.justEvaluated = false;
      const last = pane.expression[pane.expression.length - 1];
      if (isBinaryOp(last)) {
        pane.expression = pane.expression.slice(0, -1) + key.value;
      } else {
        pane.expression += key.value;
      }
      return;
    }

    if (key.kind === "percent") {
      if (!pane.expression) return;
      const last = pane.expression[pane.expression.length - 1];
      if (/\d/.test(last)) {
        pane.expression += "%";
        pane.justEvaluated = false;
      }
      return;
    }

    if (key.kind === "negate") {
      if (!pane.expression) {
        pane.expression = "−";
        return;
      }
      const wrapped = pane.expression.match(/\((−\d+(?:\.\d+)?%?)\)$/);
      if (wrapped) {
        pane.expression = pane.expression.slice(0, -wrapped[0].length) + wrapped[1].slice(1);
        return;
      }
      const negPlain = pane.expression.match(/(^|[+−×÷(])(−\d+(?:\.\d+)?%?)$/);
      if (negPlain) {
        pane.expression = pane.expression.slice(0, negPlain.index + negPlain[1].length) + negPlain[2].slice(1);
        return;
      }
      const posMatch = pane.expression.match(/(^|[+−×÷(])(\d+(?:\.\d+)?%?)$/);
      if (posMatch) {
        const prefix = posMatch[1];
        const num = posMatch[2];
        const before = pane.expression.slice(0, posMatch.index + prefix.length);
        pane.expression = prefix && prefix !== "(" ? `${before}(−${num})` : `${before}−${num}`;
      }
      pane.justEvaluated = false;
      return;
    }

    if (key.kind === "equals") {
      if (!pane.expression) return;
      const res = evaluate(pane.expression);
      if (res.kind !== "value") return;
      const formattedExpr = formatExpressionForDisplay(pane.expression);
      const plain = toPlainToken(res.number);
      pane.history.unshift({
        id: state.nextHistoryId++,
        paneIndex: pane.index,
        expression: pane.expression,
        formattedExpression: formattedExpr,
        resultPlain: plain,
        resultFormatted: res.formatted,
        timestampMillis: Date.now(),
      });
      if (pane.history.length > 50) pane.history.length = 50;
      pane.expression = plain;
      pane.justEvaluated = true;
    }
  }

  function handleSharedKey(key) {
    if (state.syncAll && state.visibleCount >= 2) {
      for (let i = 0; i < state.visibleCount; i++) {
        applyKeyToPane(state.panes[i], key);
      }
    } else {
      applyKeyToPane(state.panes[state.activePaneIndex], key);
    }
    saveState();
    render();
  }

  function handlePaneKey(index, key) {
    state.activePaneIndex = index;
    applyKeyToPane(state.panes[index], key);
    saveState();
    render();
  }

  function createKeypadButtons(container, onKey) {
    container.innerHTML = "";
    KEY_LAYOUT.forEach((def) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = `calc-key ${def.type}`;
      btn.setAttribute("aria-label", def.aria || def.label);
      if (def.isBackspace) btn.innerHTML = BACKSPACE_SVG;
      else btn.textContent = def.label;
      btn.addEventListener("click", (e) => {
        e.stopPropagation();
        onKey(def.key);
      });
      container.appendChild(btn);
    });
  }

  function buildPaneCard(pane, includeKeypad) {
    const res = evaluate(pane.expression);
    const isSelected = !state.syncAll && state.activePaneIndex === pane.index;
    const isSynced = state.syncAll && state.visibleCount >= 2;

    const card = document.createElement("article");
    card.className = `pane-card${isSelected ? " selected" : ""}${isSynced ? " synced" : ""}`;
    card.dataset.lane = String(pane.index);
    card.addEventListener("click", () => {
      if (state.activePaneIndex !== pane.index || state.syncAll) {
        state.activePaneIndex = pane.index;
        state.syncAll = false;
        saveState();
        render();
      }
    });

    const header = document.createElement("div");
    header.className = "pane-header";

    const labelBtn = document.createElement("button");
    labelBtn.type = "button";
    labelBtn.className = "pane-label-btn";
    labelBtn.setAttribute("aria-label", `Rename ${pane.label}`);
    labelBtn.innerHTML = `<span class="lane-badge">${pane.code}</span><span class="pane-label-text"></span>`;
    labelBtn.querySelector(".pane-label-text").textContent = pane.label;
    labelBtn.addEventListener("click", (e) => {
      e.stopPropagation();
      openRename(pane.index);
    });

    const actions = document.createElement("div");
    actions.className = "pane-actions";

    if ((!includeKeypad ? state.visibleCount <= 2 : true) && pane.history.length > 0) {
      const hBtn = document.createElement("button");
      hBtn.type = "button";
      hBtn.className = "pane-mini-btn";
      hBtn.setAttribute("aria-label", `${pane.label} history`);
      hBtn.innerHTML = HISTORY_SVG;
      hBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        state.historyFilter = pane.index;
        openHistory();
      });
      actions.appendChild(hBtn);
    }

    if (pane.expression) {
      const cBtn = document.createElement("button");
      cBtn.type = "button";
      cBtn.className = "pane-mini-btn";
      cBtn.setAttribute("aria-label", `Clear ${pane.label}`);
      cBtn.innerHTML = CLOSE_SVG;
      cBtn.addEventListener("click", (e) => {
        e.stopPropagation();
        applyKeyToPane(pane, { kind: "clear" });
        saveState();
        render();
      });
      actions.appendChild(cBtn);
    }

    header.append(labelBtn, actions);

    const readout = document.createElement("div");
    readout.className = "pane-readout";

    const exprDiv = document.createElement("div");
    exprDiv.className = `pane-expression${res.kind === "error" ? " error" : ""}`;
    if (res.kind === "error") {
      exprDiv.textContent = res.reason === "div_zero" ? "Cannot divide by zero" : "Invalid expression";
    } else if (pane.justEvaluated && pane.history.length) {
      exprDiv.textContent = `${pane.history[0].formattedExpression} =`;
    } else {
      exprDiv.textContent = formatExpressionForDisplay(pane.expression) || " ";
    }

    const resBtn = document.createElement("button");
    resBtn.type = "button";
    const resultText =
      res.kind === "empty" ? "0" : res.kind === "error" ? (res.reason === "div_zero" ? "÷ 0" : "Error") : res.formatted;
    resBtn.className = `pane-result${res.kind === "value" ? " has-value" : ""}${res.kind === "error" ? " error" : ""}`;
    resBtn.textContent = resultText;
    resBtn.disabled = res.kind !== "value";
    resBtn.title = res.kind === "value" ? "Tap to copy" : "";
    resBtn.addEventListener("click", (e) => {
      e.stopPropagation();
      if (res.kind !== "value") return;
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(res.formatted).catch(() => {});
      }
      showToast(`Copied ${res.formatted}`);
    });

    readout.append(exprDiv, resBtn);
    card.append(header, readout);

    if (includeKeypad) {
      const grid = document.createElement("div");
      grid.className = "keypad-grid";
      createKeypadButtons(grid, (k) => handlePaneKey(pane.index, k));
      card.appendChild(grid);
    }

    requestAnimationFrame(() => {
      exprDiv.scrollLeft = exprDiv.scrollWidth;
    });

    return card;
  }

  function computeSummary() {
    const visible = state.panes.slice(0, state.visibleCount);
    const values = visible
      .map((p) => ({ p, r: evaluate(p.expression) }))
      .filter((x) => x.r.kind === "value");
    if (!values.length) return null;
    const nums = values.map((x) => x.r.number);
    const sum = nums.reduce((a, b) => a + b, 0);
    const avg = sum / nums.length;
    const ra = evaluate(state.panes[0].expression);
    const rb = evaluate(state.panes[1].expression);
    const diffAB = ra.kind === "value" && rb.kind === "value" ? ra.number - rb.number : null;
    const range = nums.length >= 2 ? Math.max(...nums) - Math.min(...nums) : null;
    return {
      count: nums.length,
      sum: formatNumber(sum),
      avg: formatNumber(avg),
      diffAB: diffAB !== null ? formatNumber(diffAB) : null,
      range: range !== null ? formatNumber(range) : null,
    };
  }

  function getAllHistory() {
    return state.panes.flatMap((p) => p.history).sort((a, b) => b.id - a.id);
  }

  function formatTime(ts) {
    try {
      return new Date(ts).toLocaleTimeString([], { hour: "numeric", minute: "2-digit" });
    } catch {
      return "";
    }
  }

  function updateScrollPrompt() {
    if (state.mode !== "list" || state.visibleCount < 2) {
      el.scrollDownPrompt.classList.add("hidden");
      return;
    }
    const scroller = el.listLayout;
    const hasMore = scroller.scrollHeight - scroller.scrollTop - scroller.clientHeight > 24;
    el.scrollDownPrompt.classList.toggle("hidden", !hasMore);
  }

  /* ---------------- Render ---------------- */
  function render() {
    document.documentElement.dataset.theme = state.theme;
    el.themeIconDark.classList.toggle("hidden", state.theme === "dark");
    el.themeIconLight.classList.toggle("hidden", state.theme === "light");

    const anyContent = state.panes.some((p) => p.expression.length > 0);
    el.resetAllBtn.classList.toggle("hidden", !anyContent);

    const totalHistory = getAllHistory().length;
    el.historyDot.classList.toggle("hidden", totalHistory === 0);

    el.countSegs.forEach((btn) => {
      btn.classList.toggle("active", Number(btn.dataset.count) === state.visibleCount);
    });

    const effectiveMode = state.visibleCount === 1 ? "box" : state.mode;
    el.layoutToggleWrap.classList.toggle("hidden", state.visibleCount < 2);
    el.iconBoxMode.classList.toggle("hidden", effectiveMode !== "box");
    el.iconListMode.classList.toggle("hidden", effectiveMode !== "list");
    el.modeToggleBtn.classList.toggle("accent", effectiveMode === "list" || !state.hasToggledLayout);
    el.modeToggleBtn.setAttribute(
      "aria-label",
      effectiveMode === "box" ? "Switch to list view" : "Switch to box view",
    );
    el.layoutPulseHalo.classList.toggle("hidden", state.hasToggledLayout || state.visibleCount < 2);

    el.boxLayout.classList.toggle("hidden", effectiveMode !== "box");
    el.listLayout.classList.toggle("hidden", effectiveMode !== "list");

    const visiblePanes = state.panes.slice(0, state.visibleCount);

    if (effectiveMode === "box") {
      el.keypadSheet.style.height = `${Math.round(state.keypadFraction * 100)}%`;
      el.boxPanes.className = `panes-container count-${state.visibleCount}`;
      el.boxPanes.innerHTML = "";
      visiblePanes.forEach((pane) => el.boxPanes.appendChild(buildPaneCard(pane, false)));

      const activePane = state.panes[state.activePaneIndex] || state.panes[0];
      const activeMeta = LANE_META[activePane.index];

      if (state.syncAll && state.visibleCount >= 2) {
        const dots = visiblePanes
          .map((p) => `<span class="target-dot" style="background:${LANE_META[p.index].colorVar}"></span>`)
          .join("");
        el.targetIndicator.innerHTML = `${dots}<span style="color:var(--equals-fill)">All ${state.visibleCount}</span>`;
      } else {
        el.targetIndicator.innerHTML = `<span class="target-dot" style="background:${activeMeta.colorVar}"></span><span>Typing → ${activePane.label}</span>`;
      }

      el.syncAllBtn.classList.toggle("hidden", state.visibleCount < 2);
      el.syncAllBtn.classList.toggle("active", state.syncAll && state.visibleCount >= 2);
      el.syncAllBtn.setAttribute("aria-checked", String(state.syncAll && state.visibleCount >= 2));
      el.syncAllLabel.textContent = state.syncAll ? "Synced" : "Sync";

      const equalsKey = el.sharedKeypad.querySelector(".calc-key.equals");
      if (equalsKey) {
        equalsKey.style.background = state.syncAll ? "var(--equals-fill)" : activeMeta.colorVar;
      }

      const stats = state.visibleCount >= 2 ? computeSummary() : null;
      if (stats) {
        el.summaryBar.classList.remove("hidden");
        el.summaryValue.textContent = stats.sum;
        el.summaryMeta.textContent = `${stats.count} active ›`;
      } else {
        el.summaryBar.classList.add("hidden");
      }
      el.scrollDownPrompt.classList.add("hidden");
    } else {
      el.listPanes.innerHTML = "";
      visiblePanes.forEach((pane) => el.listPanes.appendChild(buildPaneCard(pane, true)));
      requestAnimationFrame(updateScrollPrompt);
    }
  }

  /* ---------------- Modals ---------------- */
  function openGuide() {
    el.guideOverlay.classList.remove("hidden");
    const seq = [1, 2, 3, 4];
    let i = 0;
    clearInterval(demoTimer);
    el.guideDemoBox.dataset.demo = "4";
    demoTimer = setInterval(() => {
      el.guideDemoBox.dataset.demo = String(seq[i % seq.length]);
      i++;
    }, 1150);
  }

  function closeGuide(switchToList = false) {
    clearInterval(demoTimer);
    el.guideOverlay.classList.add("hidden");
    state.hasSeenGuide = true;
    if (switchToList) {
      state.mode = "list";
      state.hasToggledLayout = true;
    }
    saveState();
    render();
  }

  function renderHistorySheet() {
    const all = getAllHistory();
    el.clearHistoryBtn.classList.toggle("hidden", all.length === 0);

    el.historyFilters.innerHTML = "";
    const filters = [{ value: null, label: `All (${all.length})` }];
    state.panes.forEach((p) => {
      filters.push({ value: p.index, label: `${p.code} (${p.history.length})` });
    });

    filters.forEach((f) => {
      const chip = document.createElement("button");
      chip.type = "button";
      chip.className = `filter-chip${state.historyFilter === f.value ? " active" : ""}`;
      chip.textContent = f.label;
      chip.addEventListener("click", () => {
        state.historyFilter = f.value;
        renderHistorySheet();
      });
      el.historyFilters.appendChild(chip);
    });

    const items =
      state.historyFilter === null
        ? all
        : all.filter((item) => item.paneIndex === state.historyFilter);

    el.historyList.innerHTML = "";
    if (!items.length) {
      el.historyList.innerHTML = '<div class="history-empty">No calculations saved yet. Press = to record one.</div>';
      return;
    }

    items.forEach((entry) => {
      const pane = state.panes[entry.paneIndex] || state.panes[0];
      const meta = LANE_META[pane.index];
      const row = document.createElement("div");
      row.className = "history-item";

      const body = document.createElement("button");
      body.type = "button";
      body.className = "history-item-body";
      body.innerHTML =
        `<div class="history-meta"><span class="history-badge" style="background:${meta.colorVar}">${pane.code}</span>` +
        `<span></span><span>· ${formatTime(entry.timestampMillis)}</span></div>` +
        `<div class="history-expr"></div><div class="history-res"></div>`;
      body.querySelector(".history-meta span:nth-child(2)").textContent = pane.label;
      body.querySelector(".history-expr").textContent = `${entry.formattedExpression} =`;
      body.querySelector(".history-res").textContent = entry.resultFormatted;
      body.addEventListener("click", () => {
        const target = state.panes[Math.min(state.activePaneIndex, state.visibleCount - 1)];
        target.expression = entry.resultPlain;
        target.justEvaluated = true;
        el.historyOverlay.classList.add("hidden");
        saveState();
        render();
        showToast(`Loaded ${entry.resultFormatted}`);
      });

      const delBtn = document.createElement("button");
      delBtn.type = "button";
      delBtn.className = "pane-mini-btn";
      delBtn.setAttribute("aria-label", "Delete history item");
      delBtn.innerHTML = TRASH_SVG;
      delBtn.addEventListener("click", () => {
        const idx = pane.history.findIndex((h) => h.id === entry.id);
        if (idx >= 0) {
          lastDeleted = { paneIndex: pane.index, entry, index: idx };
          pane.history.splice(idx, 1);
          saveState();
          render();
          renderHistorySheet();
          showToast("Deleted entry", true);
        }
      });

      row.append(body, delBtn);
      el.historyList.appendChild(row);
    });
  }

  function openHistory() {
    renderHistorySheet();
    el.historyOverlay.classList.remove("hidden");
  }

  function openSummary() {
    const stats = computeSummary();
    if (!stats) return;
    el.summaryGrid.innerHTML = "";
    const tiles = [
      { label: "SUM", value: stats.sum },
      { label: "AVERAGE", value: stats.avg },
    ];
    if (stats.diffAB !== null) tiles.push({ label: "A − B", value: stats.diffAB });
    if (stats.range !== null) tiles.push({ label: "RANGE", value: stats.range });
    tiles.forEach((t) => {
      const card = document.createElement("div");
      card.className = "summary-tile";
      card.innerHTML = `<div class="summary-tile-label">${t.label}</div><div class="summary-tile-value">${t.value}</div>`;
      el.summaryGrid.appendChild(card);
    });
    el.summaryOverlay.classList.remove("hidden");
  }

  function openRename(index) {
    renamingIndex = index;
    el.renameInput.value = state.panes[index].label;
    el.renameOverlay.classList.remove("hidden");
    setTimeout(() => {
      el.renameInput.focus();
      el.renameInput.select();
    }, 30);
  }

  function openConfirm(title, message, actionLabel, callback) {
    el.confirmTitle.textContent = title;
    el.confirmMessage.textContent = message;
    el.confirmActionBtn.textContent = actionLabel;
    confirmCallback = callback;
    el.confirmOverlay.classList.remove("hidden");
  }

  /* ---------------- Draggable Split Handle ---------------- */
  let dragging = false;

  el.splitHandle.addEventListener("pointerdown", (e) => {
    dragging = true;
    el.splitHandle.classList.add("dragging");
    el.ratioBadge.classList.remove("hidden");
    el.splitHandle.setPointerCapture(e.pointerId);
  });

  el.splitHandle.addEventListener("pointermove", (e) => {
    if (!dragging) return;
    const rect = el.workspace.getBoundingClientRect();
    const fromBottom = rect.bottom - e.clientY;
    const frac = Math.min(0.72, Math.max(0.36, fromBottom / rect.height));
    state.keypadFraction = frac;
    el.keypadSheet.style.height = `${Math.round(frac * 100)}%`;
    el.ratioBadge.textContent = `${Math.round(frac * 100)}%`;
  });

  function stopDrag() {
    if (!dragging) return;
    dragging = false;
    el.splitHandle.classList.remove("dragging");
    el.ratioBadge.classList.add("hidden");
    saveState();
  }

  el.splitHandle.addEventListener("pointerup", stopDrag);
  el.splitHandle.addEventListener("pointercancel", stopDrag);
  el.splitHandle.addEventListener("dblclick", () => {
    state.keypadFraction = 0.54;
    saveState();
    render();
    showToast("Split reset to 54%");
  });

  /* ---------------- Event Wiring ---------------- */
  createKeypadButtons(el.sharedKeypad, handleSharedKey);

  el.countSegs.forEach((btn) => {
    btn.addEventListener("click", () => {
      const nextCount = Math.min(4, Math.max(1, Number(btn.dataset.count)));
      state.visibleCount = nextCount;
      if (state.activePaneIndex >= nextCount) state.activePaneIndex = nextCount - 1;
      if (nextCount < 2) state.syncAll = false;
      saveState();
      render();
    });
  });

  el.modeToggleBtn.addEventListener("click", () => {
    state.mode = state.mode === "box" ? "list" : "box";
    state.hasToggledLayout = true;
    saveState();
    render();
  });

  el.syncAllBtn.addEventListener("click", () => {
    state.syncAll = !state.syncAll;
    saveState();
    render();
  });

  el.themeToggleBtn.addEventListener("click", () => {
    state.theme = state.theme === "light" ? "dark" : "light";
    saveState();
    render();
  });

  el.resetAllBtn.addEventListener("click", () => {
    openConfirm(
      "Reset all calculators?",
      "This clears the current expressions on all calculators. Saved history will stay.",
      "Reset",
      () => {
        state.panes.forEach((p) => {
          p.expression = "";
          p.justEvaluated = false;
        });
        saveState();
        render();
        showToast("Cleared all calculators");
      },
    );
  });

  el.historyBtn.addEventListener("click", () => {
    state.historyFilter = null;
    openHistory();
  });
  el.closeHistoryBtn.addEventListener("click", () => el.historyOverlay.classList.add("hidden"));
  el.clearHistoryBtn.addEventListener("click", () => {
    openConfirm(
      "Clear all history?",
      "This permanently removes every saved calculation across all calculators.",
      "Clear all",
      () => {
        state.panes.forEach((p) => (p.history = []));
        saveState();
        render();
        renderHistorySheet();
        showToast("History cleared");
      },
    );
  });

  el.summaryBar.addEventListener("click", openSummary);
  el.closeSummaryBtn.addEventListener("click", () => el.summaryOverlay.classList.add("hidden"));

  el.renameCancelBtn.addEventListener("click", () => el.renameOverlay.classList.add("hidden"));
  el.renameSaveBtn.addEventListener("click", () => {
    if (renamingIndex !== null) {
      const val = el.renameInput.value.trim();
      state.panes[renamingIndex].label = val || `Calc ${state.panes[renamingIndex].code}`;
      saveState();
      render();
    }
    el.renameOverlay.classList.add("hidden");
  });
  el.renameInput.addEventListener("keydown", (e) => {
    if (e.key === "Enter") el.renameSaveBtn.click();
    if (e.key === "Escape") el.renameCancelBtn.click();
  });

  el.confirmCancelBtn.addEventListener("click", () => el.confirmOverlay.classList.add("hidden"));
  el.confirmActionBtn.addEventListener("click", () => {
    el.confirmOverlay.classList.add("hidden");
    if (confirmCallback) {
      const fn = confirmCallback;
      confirmCallback = null;
      fn();
    }
  });

  el.guideDoneBtn.addEventListener("click", () => closeGuide(false));
  el.guideTryListBtn.addEventListener("click", () => closeGuide(true));

  [el.guideOverlay, el.historyOverlay, el.summaryOverlay, el.renameOverlay, el.confirmOverlay].forEach((ov) => {
    ov.addEventListener("click", (e) => {
      if (e.target === ov) {
        if (ov === el.guideOverlay) closeGuide(false);
        else ov.classList.add("hidden");
      }
    });
  });

  el.toastUndoBtn.addEventListener("click", () => {
    if (!lastDeleted) return;
    const pane = state.panes[lastDeleted.paneIndex];
    pane.history.splice(lastDeleted.index, 0, lastDeleted.entry);
    lastDeleted = null;
    clearTimeout(toastTimer);
    el.toast.classList.add("hidden");
    saveState();
    render();
    if (!el.historyOverlay.classList.contains("hidden")) renderHistorySheet();
  });

  el.listLayout.addEventListener("scroll", updateScrollPrompt);
  el.scrollDownPrompt.addEventListener("click", () => {
    el.listLayout.scrollBy({ top: 320, behavior: "smooth" });
  });

  // Physical Keyboard Support
  window.addEventListener("keydown", (e) => {
    if (
      !el.renameOverlay.classList.contains("hidden") ||
      !el.confirmOverlay.classList.contains("hidden") ||
      !el.historyOverlay.classList.contains("hidden") ||
      !el.guideOverlay.classList.contains("hidden") ||
      !el.summaryOverlay.classList.contains("hidden")
    ) {
      if (e.key === "Escape") {
        el.historyOverlay.classList.add("hidden");
        el.summaryOverlay.classList.add("hidden");
        el.renameOverlay.classList.add("hidden");
        el.confirmOverlay.classList.add("hidden");
        if (!el.guideOverlay.classList.contains("hidden")) closeGuide(false);
      }
      return;
    }

    if (/^[0-9]$/.test(e.key)) handleSharedKey({ kind: "digit", value: e.key });
    else if (e.key === ".") handleSharedKey({ kind: "decimal" });
    else if (e.key === "+") handleSharedKey({ kind: "op", value: "+" });
    else if (e.key === "-") handleSharedKey({ kind: "op", value: "−" });
    else if (e.key === "*") handleSharedKey({ kind: "op", value: "×" });
    else if (e.key === "/") {
      e.preventDefault();
      handleSharedKey({ kind: "op", value: "÷" });
    } else if (e.key === "%") handleSharedKey({ kind: "percent" });
    else if (e.key === "Enter" || e.key === "=") {
      e.preventDefault();
      handleSharedKey({ kind: "equals" });
    } else if (e.key === "Backspace") handleSharedKey({ kind: "backspace" });
    else if (e.key === "Escape") handleSharedKey({ kind: "clear" });
  });

  /* ---------------- Boot ---------------- */
  render();
  if (!state.hasSeenGuide) {
    openGuide();
  }
})();
