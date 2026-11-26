// Pure Minesweeper rules. No DOM access, so it can be unit-tested in Node.

export const LEVELS = {
  easy: { rows: 9, cols: 9, mines: 10 },
  medium: { rows: 16, cols: 16, mines: 40 },
  hard: { rows: 16, cols: 30, mines: 99 },
};

/**
 * Creates a game. Mines are placed lazily on the first reveal so the first
 * click (and its neighbours) is always safe.
 * `rng` returns a float in [0, 1); injectable for tests.
 */
export function createGame({ rows, cols, mines }, rng = Math.random) {
  if (mines < 1 || mines >= rows * cols) throw new Error("Invalid mine count for this board.");
  return {
    rows,
    cols,
    mines,
    rng,
    status: "ready", // ready | playing | won | lost
    cells: Array.from({ length: rows * cols }, () => ({
      mine: false,
      adjacent: 0,
      revealed: false,
      flagged: false,
    })),
    revealedCount: 0,
    exploded: null, // index of the mine that was hit
  };
}

export const index = (game, r, c) => r * game.cols + c;

export function neighbours(game, r, c) {
  const out = [];
  for (let dr = -1; dr <= 1; dr++) {
    for (let dc = -1; dc <= 1; dc++) {
      if (dr === 0 && dc === 0) continue;
      const nr = r + dr;
      const nc = c + dc;
      if (nr >= 0 && nr < game.rows && nc >= 0 && nc < game.cols) out.push([nr, nc]);
    }
  }
  return out;
}

/** Places mines anywhere except the safe cell and its neighbours. */
export function placeMines(game, safeR, safeC, positions) {
  const forbidden = new Set([index(game, safeR, safeC)]);
  for (const [r, c] of neighbours(game, safeR, safeC)) forbidden.add(index(game, r, c));

  let chosen = positions;
  if (!chosen) {
    const candidates = [];
    for (let i = 0; i < game.cells.length; i++) if (!forbidden.has(i)) candidates.push(i);
    if (candidates.length < game.mines) throw new Error("Too many mines for this board.");
    // Partial Fisher-Yates shuffle.
    for (let i = 0; i < game.mines; i++) {
      const j = i + Math.floor(game.rng() * (candidates.length - i));
      [candidates[i], candidates[j]] = [candidates[j], candidates[i]];
    }
    chosen = candidates.slice(0, game.mines);
  }

  for (const i of chosen) game.cells[i].mine = true;
  game.mines = chosen.length;
  for (let r = 0; r < game.rows; r++) {
    for (let c = 0; c < game.cols; c++) {
      game.cells[index(game, r, c)].adjacent = neighbours(game, r, c).filter(
        ([nr, nc]) => game.cells[index(game, nr, nc)].mine,
      ).length;
    }
  }
  game.status = "playing";
}

function checkWin(game) {
  if (game.revealedCount === game.cells.length - game.mines) {
    game.status = "won";
    // Auto-flag remaining mines for a tidy finished board.
    for (const cell of game.cells) if (cell.mine) cell.flagged = true;
  }
}

/** Reveals a cell, flood-filling through zeroes. Returns the game. */
export function reveal(game, r, c) {
  if (game.status === "won" || game.status === "lost") return game;
  if (game.status === "ready") placeMines(game, r, c);

  const start = game.cells[index(game, r, c)];
  if (start.revealed || start.flagged) return game;

  if (start.mine) {
    start.revealed = true;
    game.exploded = index(game, r, c);
    game.status = "lost";
    return game;
  }

  const stack = [[r, c]];
  while (stack.length) {
    const [cr, cc] = stack.pop();
    const cell = game.cells[index(game, cr, cc)];
    if (cell.revealed || cell.flagged || cell.mine) continue;
    cell.revealed = true;
    game.revealedCount++;
    if (cell.adjacent === 0) stack.push(...neighbours(game, cr, cc));
  }
  checkWin(game);
  return game;
}

export function toggleFlag(game, r, c) {
  if (game.status !== "playing" && game.status !== "ready") return game;
  const cell = game.cells[index(game, r, c)];
  if (!cell.revealed) cell.flagged = !cell.flagged;
  return game;
}

/**
 * "Chording": on a revealed number whose flag count matches, reveal all
 * unflagged neighbours.
 */
export function chord(game, r, c) {
  if (game.status !== "playing") return game;
  const cell = game.cells[index(game, r, c)];
  if (!cell.revealed || cell.adjacent === 0) return game;
  const around = neighbours(game, r, c);
  const flags = around.filter(([nr, nc]) => game.cells[index(game, nr, nc)].flagged).length;
  if (flags !== cell.adjacent) return game;
  for (const [nr, nc] of around) {
    reveal(game, nr, nc);
    if (game.status !== "playing") break;
  }
  return game;
}

export function flagsPlaced(game) {
  return game.cells.filter((c) => c.flagged).length;
}
