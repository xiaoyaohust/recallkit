# RecallKit Scheduler Spec

This document defines the lightweight spaced-repetition behavior that both native apps implement.

## Goals

- Keep the rule simple enough to read and maintain.
- Make `again`, `hard`, and `good` behave predictably.
- Keep iOS and Android behavior aligned through shared cases.
- Avoid over-tuning before the learning loop has real usage data.

## Status Semantics

- `new`: the user has never graded the card.
- `learning`: the card is unstable and should return quickly.
- `review`: the card has graduated into scheduled review.
- `mastered`: the card is very stable, but it still remains reviewable.

## Rating Semantics

- `again`: the user could not recall the answer.
- `hard`: the user recognized it, but effort was high.
- `good`: the user recalled it with acceptable confidence.

## Mode Semantics

- `learn`: queue new cards in deck order and introduce them into the scheduler.
- `review`: queue cards with `nextReviewAt <= now` and reschedule them.

## Default Values

- Initial `easinessFactor`: `2.30`
- Minimum `easinessFactor`: `1.30`
- Default interval for a new card after `hard` or `good`: `1`

## Update Rules

### Again

- Set status to `learning`.
- Increase `lapseCount` by 1.
- Reset `repetitionCount` to 0.
- Reduce `easinessFactor` by 0.20, but never below 1.30.
- In `learn` mode, set `intervalDays` to 0 and schedule the next review for now.
- In `review` mode, set `intervalDays` to 1 and schedule the next review for tomorrow.

The review-mode tomorrow behavior keeps the persisted schedule simple. The current review queue can still reinsert a failed card once later in the same round so the user gets a quick second attempt without making the persisted due date "now" forever.

### Hard

- Increase `repetitionCount` by 1.
- Set status to `learning` until repetition count reaches 3, then `review`.
- Set `intervalDays` to:
  - `1` in `learn` mode.
  - `max(1, ceil(previous interval * 1.2))` in `review` mode.
- Reduce `easinessFactor` by 0.05, but never below 1.30.

### Good

- Increase `repetitionCount` by 1.
- Set status to `review` until repetition count reaches 5, then `mastered`.
- Increase `easinessFactor` by:
  - `0.03` in `learn` mode.
  - `0.10` in `review` mode.
- Set `intervalDays` to:
  - `1` in `learn` mode.
  - `3` in `review` mode when the previous repetition count is 0 or 1.
  - `max(previous interval + 1, round(previous interval * easinessFactor))` afterwards.

## Session Queue Notes

- Learn mode prioritizes `new` cards in deck order.
- Review mode prioritizes due cards by `nextReviewAt`, then card order.
- Review mode can requeue a card graded `again` once later in the same round.
- Detailed queue tuning stays platform-side, but grading output must match `scheduler-cases.json`.
