# Frontend verification

Run commands from the repository's `frontend` directory, not the repository root.

```sh
npm ci
npm test
npm run build
npm run lint
npm run dev -- --port 5174 --strictPort
```

Open http://localhost:5174/ with Chrome zoom at 100%. The existing app scale remains 90%, with 105% on login.
The default development proxy uses the existing AWS API. Set `VITE_DATA_MODE=demo` for sample data.

## Report checks

- User profile: separate AI summary, up to four compact charts in one desktop row, and statistical explanations.
- Book detail: available pages follow the API `pages` order; tabs and previous/next switch charts and explanation together.
- Emotion and reaction charts fill the report width. Reader age/gender charts stay side by side.
- Single-page reports disable navigation; collecting data and pending summaries retain their own states.
- KR/JP switching preserves the selected report page.

## Book-review checks

- Display four cards per page on desktop using the same fixed-size component as home reviews.
- Keep cover aspect ratios and equal card/cover frames; use two columns on smaller screens and one below 361px.
- Replace cards when navigating; do not append reviews or use masonry.
- Use server cursors with `size=4`, without inventing a total page count.
- Verify previous, next, partial final pages, retry and KR/JP page selection.

## Integration

PR #83 contains the existing frontend/report baseline and current develop fixes.
Merge #83 first, then create the report branch from updated develop. After the report PR is merged, create the review branch from updated develop. Each PR targets develop and is verified before merging.
Keep main/develop protected, use English commit/PR text and preserve the existing API contract.
Authentication and private report browser checks use test responses rather than production writes.
