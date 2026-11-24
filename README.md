# Minesweeper

Classic Minesweeper in the browser. Three difficulty levels, a safe first
click, flags (right-click, long-press, or Flag mode on touch screens),
chording, keyboard play, and best times saved per level.

## Play locally

No build step. Serve `public/` over HTTP (ES modules don't load from `file://`):

```sh
npm start          # or: python3 -m http.server -d public
```

## Test

```sh
npm test           # Node 18+, built-in test runner
```

## Layout

- `public/engine.js` – pure game rules (mine placement, flood reveal, flags, chording, win/loss)
- `public/main.js` – UI: rendering, input (mouse, touch, keyboard), timer, best times
- `public/index.html`, `public/base.css`, `public/style.css` – page and styling (light and dark)
- `test/` – engine tests

## Deploy

Static site; `vercel.json` serves `public/` with no build. Import the
repository in Vercel, or run `vercel --prod`.
