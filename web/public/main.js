import { LEVELS, chord, createGame, flagsPlaced, index, reveal, toggleFlag } from "./engine.js";

const $ = (id) => document.getElementById(id);
const boardEl = $("board");
const levelEl = $("level");
const wrapEl = $("boardWrap");
const minesEl = $("mines");
const timeEl = $("time");
const bestEl = $("best");
const messageEl = $("message");
const flagModeBtn = $("flagMode");

const LONG_PRESS_MS = 400;

let game;
let level = "easy";
let transposed = false;
let cells = [];
let focus = [0, 0];
let flagMode = false;
let startedAt = 0;
let timer = null;

const storage = {
  get(key) {
    try {
      return localStorage.getItem(key);
    } catch {
      return null;
    }
  },
  set(key, value) {
    try {
      localStorage.setItem(key, value);
    } catch {
      /* storage unavailable: best times just won't persist */
    }
  },
};

const bestKey = () => `minesweeper.best.${level}`;

function elapsed() {
  return startedAt ? Math.floor((Date.now() - startedAt) / 1000) : 0;
}

function stopTimer() {
  clearInterval(timer);
  timer = null;
}

function startTimer() {
  startedAt = Date.now();
  stopTimer();
  timer = setInterval(() => (timeEl.textContent = elapsed()), 250);
}

function setLevel(value) {
  level = value;
  for (const b of levelEl.children) b.setAttribute("aria-checked", String(b.dataset.level === value));
}

function newGame() {
  stopTimer();
  startedAt = 0;
  game = createGame(LEVELS[level]);
  focus = [0, 0];
  storage.set("minesweeper.level", level);
  buildBoard();
  setMessage(startMessage());
  render();
}

const touch = matchMedia("(pointer: coarse)");
const portrait = matchMedia("(orientation: portrait)");
const startMessage = () =>
  touch.matches ? "Tap any square to start. Long-press to flag." : "Click any square to start. Right-click to flag.";
let showingStart = true;

// Like the Android app: wide boards are drawn transposed in portrait so they
// fit a phone screen. Engine coordinates never change, only where a cell is drawn.
function layout() {
  transposed = portrait.matches && game.cols > game.rows;
  const dCols = transposed ? game.rows : game.cols;
  const gap = 2;
  const avail = wrapEl.clientWidth - 8 - 2 * gap;
  const max = touch.matches ? 44 : 36;
  const cell = Math.max(20, Math.min(max, Math.floor((avail - gap * (dCols - 1)) / dCols)));
  boardEl.style.setProperty("--cell", `${cell}px`);
  boardEl.style.setProperty("--cols", dCols);
  cells.forEach((btn, i) => {
    const r = Math.floor(i / game.cols);
    const c = i % game.cols;
    btn.style.gridRow = (transposed ? c : r) + 1;
    btn.style.gridColumn = (transposed ? r : c) + 1;
  });
}

function buildBoard() {
  boardEl.replaceChildren();
  cells = [];
  for (let r = 0; r < game.rows; r++) {
    for (let c = 0; c < game.cols; c++) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "cell";
      btn.dataset.r = r;
      btn.dataset.c = c;
      btn.tabIndex = -1;
      cells.push(btn);
      boardEl.append(btn);
    }
  }
  layout();
}

function setMessage(text, kind = "") {
  showingStart = text === startMessage();
  messageEl.textContent = text;
  messageEl.className = `message ${kind}`;
}

function render() {
  const over = game.status === "won" || game.status === "lost";
  game.cells.forEach((cell, i) => {
    const btn = cells[i];
    const r = Math.floor(i / game.cols);
    const c = i % game.cols;
    let text = "";
    let cls = "cell";
    let label;
    if (cell.revealed && !cell.mine) {
      cls += " open";
      if (cell.adjacent) {
        text = cell.adjacent;
        cls += ` num n${cell.adjacent}`;
      }
      label = cell.adjacent ? `${cell.adjacent} nearby` : "empty";
    } else if (over && cell.mine && !cell.flagged) {
      text = "💣";
      cls += i === game.exploded ? " exploded" : " mine";
      label = "mine";
    } else if (cell.flagged) {
      const wrong = game.status === "lost" && !cell.mine;
      text = wrong ? "✖" : "🚩";
      if (wrong) cls += " wrong";
      label = wrong ? "wrong flag" : "flagged";
    } else {
      label = "covered";
    }
    btn.className = cls;
    btn.textContent = text;
    btn.tabIndex = focus[0] === r && focus[1] === c ? 0 : -1;
    btn.setAttribute("aria-label", `Row ${r + 1}, column ${c + 1}: ${label}`);
  });

  minesEl.textContent = game.mines - flagsPlaced(game);
  timeEl.textContent = elapsed();
  const best = storage.get(bestKey());
  bestEl.textContent = best ? `${best}s` : "–";
}

function afterMove() {
  if (game.status === "playing" && !timer) startTimer();
  if (game.status === "won") {
    stopTimer();
    const t = elapsed();
    const best = Number(storage.get(bestKey())) || Infinity;
    if (t < best) {
      storage.set(bestKey(), String(t));
      setMessage(`Cleared in ${t}s. New best!`, "win");
    } else {
      setMessage(`Cleared in ${t}s.`, "win");
    }
  } else if (game.status === "lost") {
    stopTimer();
    setMessage("Boom. You hit a mine.", "lose");
  } else {
    setMessage("");
  }
  render();
}

function primaryAction(r, c) {
  focus = [r, c];
  const cell = game.cells[index(game, r, c)];
  if (cell.revealed) chord(game, r, c);
  else if (flagMode) toggleFlag(game, r, c);
  else reveal(game, r, c);
  afterMove();
}

function flagAction(r, c) {
  focus = [r, c];
  const cell = game.cells[index(game, r, c)];
  if (cell.revealed) chord(game, r, c);
  else toggleFlag(game, r, c);
  afterMove();
}

const cellFrom = (target) => {
  const btn = target.closest?.(".cell");
  return btn ? [Number(btn.dataset.r), Number(btn.dataset.c)] : null;
};

// Long-press to flag on touch screens.
let pressTimer = null;
let longPressed = false;

boardEl.addEventListener("pointerdown", (e) => {
  if (e.pointerType !== "touch") return;
  const pos = cellFrom(e.target);
  if (!pos) return;
  longPressed = false;
  pressTimer = setTimeout(() => {
    longPressed = true;
    flagAction(...pos);
    navigator.vibrate?.(20);
  }, LONG_PRESS_MS);
});
for (const type of ["pointerup", "pointercancel", "pointerleave"]) {
  boardEl.addEventListener(type, () => clearTimeout(pressTimer));
}

boardEl.addEventListener("click", (e) => {
  const pos = cellFrom(e.target);
  if (!pos) return;
  if (longPressed) {
    longPressed = false;
    return;
  }
  primaryAction(...pos);
});

boardEl.addEventListener("contextmenu", (e) => {
  e.preventDefault();
  const pos = cellFrom(e.target);
  if (pos && !longPressed) flagAction(...pos);
});

boardEl.addEventListener("keydown", (e) => {
  let step = { ArrowUp: [-1, 0], ArrowDown: [1, 0], ArrowLeft: [0, -1], ArrowRight: [0, 1] }[e.key];
  if (step) {
    // Arrows follow what is on screen, so swap axes when the board is transposed.
    if (transposed) step = [step[1], step[0]];
    e.preventDefault();
    const r = Math.min(game.rows - 1, Math.max(0, focus[0] + step[0]));
    const c = Math.min(game.cols - 1, Math.max(0, focus[1] + step[1]));
    focus = [r, c];
    render();
    cells[index(game, r, c)].focus();
  } else if (e.key === "f" || e.key === "F") {
    e.preventDefault();
    flagAction(...focus);
    cells[index(game, ...focus)].focus();
  }
});

flagModeBtn.addEventListener("click", () => {
  flagMode = !flagMode;
  flagModeBtn.setAttribute("aria-pressed", String(flagMode));
  flagModeBtn.textContent = flagMode ? "🚩 Flag mode on" : "🚩 Flag mode";
});

$("new").addEventListener("click", newGame);
levelEl.addEventListener("click", (e) => {
  const btn = e.target.closest("button[data-level]");
  if (!btn) return;
  setLevel(btn.dataset.level);
  newGame();
});

let resizeFrame = 0;
const relayout = () => {
  cancelAnimationFrame(resizeFrame);
  resizeFrame = requestAnimationFrame(() => {
    if (!game) return;
    layout();
    if (showingStart) setMessage(startMessage());
  });
};
addEventListener("resize", relayout);
portrait.addEventListener("change", relayout);

const savedLevel = storage.get("minesweeper.level");
setLevel(savedLevel && LEVELS[savedLevel] ? savedLevel : "easy");
newGame();
