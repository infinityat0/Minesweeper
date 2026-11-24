import { test } from "node:test";
import assert from "node:assert/strict";
import {
  LEVELS,
  chord,
  createGame,
  flagsPlaced,
  index,
  neighbours,
  placeMines,
  reveal,
  toggleFlag,
} from "../public/engine.js";

test("first click is always safe and opens an area", () => {
  for (let seed = 0; seed < 50; seed++) {
    let s = seed + 1;
    const rng = () => ((s = (s * 16807) % 2147483647) / 2147483647);
    const g = createGame(LEVELS.medium, rng);
    reveal(g, 5, 5);
    assert.notEqual(g.status, "lost");
    assert.equal(g.cells.filter((c) => c.mine).length, 40);
    for (const [r, c] of [[5, 5], ...neighbours(g, 5, 5)]) {
      assert.equal(g.cells[index(g, r, c)].mine, false);
    }
    assert.ok(g.revealedCount >= 9, "a zero cell opens at least its neighbours");
  }
});

test("adjacent counts are computed correctly", () => {
  const g = createGame({ rows: 5, cols: 5, mines: 2 });
  // Mines at (0,0) and (0,2); safe click at (4,4).
  placeMines(g, 4, 4, [index(g, 0, 0), index(g, 0, 2)]);
  assert.equal(g.cells[index(g, 0, 1)].adjacent, 2);
  assert.equal(g.cells[index(g, 1, 1)].adjacent, 2);
  assert.equal(g.cells[index(g, 1, 0)].adjacent, 1);
  assert.equal(g.cells[index(g, 1, 3)].adjacent, 1);
  assert.equal(g.cells[index(g, 3, 3)].adjacent, 0);
});

test("flood fill stops at numbers and the game is won when all safe cells open", () => {
  const g = createGame({ rows: 5, cols: 5, mines: 1 });
  placeMines(g, 4, 4, [index(g, 0, 0)]);
  reveal(g, 4, 4);
  assert.equal(g.status, "won");
  assert.equal(g.revealedCount, 24);
  assert.equal(g.cells[index(g, 0, 0)].flagged, true, "remaining mine is auto-flagged");
});

test("hitting a mine loses and blocks further moves", () => {
  const g = createGame({ rows: 5, cols: 5, mines: 1 });
  placeMines(g, 4, 4, [index(g, 0, 0)]);
  reveal(g, 0, 0);
  assert.equal(g.status, "lost");
  assert.equal(g.exploded, 0);
  const before = g.revealedCount;
  reveal(g, 4, 4);
  assert.equal(g.revealedCount, before);
});

test("flags toggle, protect cells, and cannot be placed on revealed cells", () => {
  const g = createGame({ rows: 5, cols: 5, mines: 2 });
  placeMines(g, 4, 4, [index(g, 0, 0), index(g, 0, 2)]);
  toggleFlag(g, 0, 0);
  assert.equal(flagsPlaced(g), 1);
  reveal(g, 0, 0);
  assert.equal(g.status, "playing", "flagged cell is not revealed");
  toggleFlag(g, 0, 0);
  assert.equal(flagsPlaced(g), 0);
  reveal(g, 4, 4);
  toggleFlag(g, 4, 4);
  assert.equal(g.cells[index(g, 4, 4)].flagged, false);
});

test("chording reveals neighbours when flags match the number", () => {
  const g = createGame({ rows: 3, cols: 3, mines: 1 });
  placeMines(g, 2, 2, [index(g, 0, 0)]);
  // Reveal (1,1) manually: it shows 1.
  reveal(g, 1, 1);
  assert.equal(g.cells[index(g, 1, 1)].adjacent, 1);
  chord(g, 1, 1);
  assert.equal(g.revealedCount, 1, "no chord without matching flags");
  toggleFlag(g, 0, 0);
  chord(g, 1, 1);
  assert.equal(g.status, "won");
});

test("rejects boards with too many mines", () => {
  assert.throws(() => createGame({ rows: 3, cols: 3, mines: 9 }));
});
