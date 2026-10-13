import type { BestBookResponse } from '@/api/contracts';
import type { BestChoice } from './BestBooks';
export type RankingCandidate = BestBookResponse & {
  genreIds: number[];
  emotionScores: Record<number, number>;
};

// Sample data uses the same lexicographic rules. Production trusts server order.
export function rankBestBooks(
  candidates: RankingCandidate[],
  choice: BestChoice,
): BestBookResponse[] {
  return candidates
    .filter((book) =>
      choice.kind === 'GENRE'
        ? book.genreIds.includes(choice.id)
        : (book.emotionScores[choice.id] ?? 0) >= 0.3,
    )
    .sort(
      (a, b) =>
        (choice.kind === 'EMOTION' ? b.emotionScores[choice.id] - a.emotionScores[choice.id] : 0) ||
        b.reviewCount - a.reviewCount ||
        (b.averageRating ?? 0) - (a.averageRating ?? 0) ||
        b.wishCount - a.wishCount ||
        a.id - b.id,
    )
    .slice(0, 10);
}
