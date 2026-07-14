# LLM Prompt & Example Input/Output

This is the exact prompt template used by `GeminiClient.buildPrompt(...)`
(`backend/src/main/java/com/homiematch/service/GeminiClient.java`), which
follows the assignment's LLM usage guidance closely.

## Prompt template

```
Given this room listing: { "city": "<city>", "area": "<area>", "monthlyRent": <rent>,
"availableFrom": "<yyyy-mm-dd>", "roomType": "<ROOM_TYPE>" } and this tenant profile:
{ "preferredLocation": "<location>", "budgetMin": <min>, "budgetMax": <max>,
"preferredMoveInDate": "<yyyy-mm-dd>" } compute a compatibility score from 0 to 100
based on budget and location match, also taking the tenant's preferred move-in date
and the listing's available-from date into account. Return ONLY valid JSON in exactly
this shape, with no markdown formatting: {"score": number, "explanation": string}.
The explanation must be one or two sentences, plain text, no markdown.
```

The request is also sent with Gemini's `generationConfig.responseMimeType` set to
`application/json`, so the model is constrained to return JSON directly.

## Example 1 - good match (Gemini available)

**Input**

```json
{
  "listing": { "city": "Pune", "area": "Koregaon Park", "monthlyRent": 18000, "availableFrom": "2026-08-01", "roomType": "PRIVATE_ROOM" },
  "tenant":  { "preferredLocation": "Koregaon Park", "budgetMin": 15000, "budgetMax": 20000, "preferredMoveInDate": "2026-08-05" }
}
```

**Gemini's raw response text**

```json
{"score": 92, "explanation": "The rent sits comfortably inside the tenant's budget and the listing is in their exact preferred neighborhood, with move-in dates only four days apart."}
```

**Stored result:** `score=92`, `matchCategory=EXCELLENT`, `engineUsed=GEMINI`.

## Example 2 - partial match (Gemini available)

**Input**

```json
{
  "listing": { "city": "Pune", "area": "Hinjewadi", "monthlyRent": 24000, "availableFrom": "2026-09-15", "roomType": "SHARED_ROOM" },
  "tenant":  { "preferredLocation": "Koregaon Park", "budgetMin": 12000, "budgetMax": 18000, "preferredMoveInDate": "2026-08-01" }
}
```

**Gemini's raw response text**

```json
{"score": 28, "explanation": "The rent is well above the tenant's stated budget and the area doesn't match their preference, though both are within the same city."}
```

**Stored result:** `score=28`, `matchCategory=POOR`, `engineUsed=GEMINI`.

## Example 3 - Gemini unavailable (automatic fallback)

If the Gemini call times out, returns malformed JSON, or the API key isn't
configured, `CompatibilityService` catches this and calls
`RuleBasedScoringEngine` instead, using the same inputs:

- **Budget match** (up to 40 pts): full 40 if rent is inside `[budgetMin, budgetMax]`,
  tapering to 0 as the overage passes 25% of `budgetMax`.
- **Location match** (up to 40 pts): 40 for an area-level match, 24 for a
  city-level-only match, 0 otherwise.
- **Move-in date match** (up to 20 pts): 20 within 7 days, 12 within 30, 6
  within 60, 0 beyond that.

For the Example 2 inputs above, the rule engine would compute roughly:
`budget 0 (rent 24,000 vs max 18,000, ~33% over) + location 0 (neither area nor
city string matches) + moveIn 6 (45 days apart)` -> **score ~= 6,
matchCategory = POOR, engineUsed = RULE_BASED**, with an explanation string
describing the point breakdown. The event is also logged via
`ActivityLogService` as `GEMINI_FAILURE` followed by
`RULE_BASED_FALLBACK_TRIGGERED`, visible in the admin activity feed.
