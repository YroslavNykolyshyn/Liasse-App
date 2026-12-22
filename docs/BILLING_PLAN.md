# Liasse Pro: subscription plan

Goal: sell one subscription, **Liasse Pro**, through Google Play. The free app stays a complete
book tracker. Pro adds deeper insight into your reading and more ways to personalise the app.

## 1. What is free and what is Pro

Rule: never lock a user's own books or anything needed to track them. Sell what gets more
valuable the longer someone uses the app.

### Existing features

| Feature | Plan | Why |
| --- | --- | --- |
| Unlimited books, shelves, notes, covers, custom genres | Free | The core of the app. A book limit drives people away early |
| Reading sessions, calendar, day details | Free | They create the data that Pro statistics use |
| Monthly and yearly book goals, achievements | Free | They bring people back |
| Google sign-in and sync | Free | Losing books with a phone is a bad reason to pay. Reconsider if Supabase costs grow |
| ISBN scan, recommendations | Free | They use the Google Books API, see section 2 |
| Book Flight, theme mode, font size | Free | Small extras. Font size is also an accessibility setting |
| Accent colours | **Brown and Blue free; Green, Pink and Purple Pro** | Already built, easy to understand |

Accent colours alone don't justify a subscription, so Pro needs new features.

### New Pro features

| # | Feature | What the user gets | Work |
| --- | --- | --- | --- |
| 1 | **Reading insights** | Pages per hour, best time of day, streaks, genres, ratings, month and year comparison, estimated finish date for the current book | Medium. Needs no new data: sessions already store times and pages |
| 2 | **Page and time goals** | "Read 500 pages" or "10 hours" this month, besides book goals | Medium. `reading_goal.metric` exists, but `GoalProgressCalculator`, `AchievementEvaluator` and `setGoal` assume finished books |
| 3 | **Year in review** | A summary of the year with an image to share | Medium. Builds on 1. The shared image also advertises the app |
| 4 | Home screen widget | Current book, progress and Start session | Later |
| 5 | Quotes from a photo | Photograph a page and save the text to the book. Typing a quote by hand is free | Later, and the largest: new table, sync and text recognition. Readers use English and Ukrainian books, and Google's on-device recognition (ML Kit) is not known to support Cyrillic, so test a recogniser that reads Ukrainian before promising this |

**First release: 1, 2 and the accent colours.** Then 3, timed for December. Add 4 and 5 only if
people subscribe.

To show the value before the paywall, free users see the insights section with one real number
(this month's pages per hour) and the rest locked.

## 2. Check before charging: Google Books

ISBN scan and recommendations use the Google Books API. Search results for its
[terms](https://developers.google.com/books/terms) say an app may not charge its users without a
separate agreement or written permission from Google. The page itself could not be opened while
writing this plan, so **read the current terms first**.

Keeping these two features free may not be enough, because the restriction may cover the whole
app. If it does, either:

- get written permission from Google, or
- move both features to another source, such as Open Library, after checking its terms and
  coverage. The code to replace is `GoogleBooksApi`, `IsbnBookRepository` and
  `RecommendationRepository`.

This blocks the paid release, not the development.

## 3. Product and price

One Play subscription, `liasse_pro`, with two base plans:

| Base plan | Suggested US price | Offer |
| --- | --- | --- |
| `monthly` | $2.99 | None |
| `yearly` | $19.99, about 44% less than 12 months | 7-day free trial for new subscribers |

US App Store prices found in December 2026: Bookmory $3.49 / $30.99, Bookly $4.99 / $29.99,
StoryGraph Plus $4.99 / $49.99. Liasse is new, so it starts lower.

In the US, UK and EEA, Google takes a 10% service fee on subscriptions plus 5% for Play Billing.
That leaves about $17 of a $19.99 yearly plan, before tax.

Prices are never written in the app. The paywall shows what Play returns, in local currency.

## 4. Technical design

### On the device first, no server

Every Pro feature runs on the device, so the first version uses only Play Billing: the app reads
the user's purchases from Play and acknowledges them itself.

- No Supabase work, and no sign-in needed to buy.
- Play restores the purchase on any device with the same Play account.
- Cost: a modified APK can unlock Pro. Nothing on the server is exposed, so this is acceptable now.

Google recommends verifying purchases on a server. Add that (step 7) before Pro includes
anything that costs money per user, or before Pro has to work outside Google Play.

```
Play Billing ── :billing ── IProRepository ── Stats, Preferences, theme
                               │
                          DataStore (last known state)
```

### Modules

- **`:data:model`**: `IProRepository`, following the pattern of `ISyncController`. It has
  `isPro: Flow<Boolean>`, the available plans and `refresh()`. No billing types leak out.
- **`:billing`** (new, like `:sync`): the implementation, using `billing-ktx` 9.2.1. It owns
  `BillingClient`, purchases, acknowledgement and the saved state.
- **`:ui:paywall`** (new): `PaywallRouter`, `PaywallScreen`, `PaywallViewModel` and a `Paywall`
  nav key that carries where it was opened from. The Router passes the `Activity` to the purchase
  launcher, so the ViewModel never holds it.

### Rules

| Situation | Behaviour |
| --- | --- |
| Purchase completed | Unlock, then acknowledge. Play refunds a subscription not acknowledged within 3 days, so every refresh retries it |
| Payment pending | Stay free and show "Payment pending" |
| Cancelled, or in the grace period | Stay Pro. Play keeps returning the purchase until it ends |
| Account hold or paused | Free, with a link to fix it in Play |
| Offline or Play unavailable | Keep the last known state for up to 14 days |
| Play answers "no purchase" | Free. A failed query never removes Pro |
| Sign-out, or clearing local books | No change: Pro belongs to the Play account |

Refresh at app start and on every return to the foreground (`IAppLifecycle`).

**When Pro ends, nothing is deleted.** A Pro accent falls back to Brown but the choice is kept.
Page and time goals stay visible with their progress, and only editing is locked.

### Changes to existing code

- `MainViewModel`: combine settings with `isPro` to choose the accent.
- `SettingsViewModel` and `PreferencesScreen`: a Liasse Pro row (upgrade or manage), locks on the
  Pro accents.
- `StatsViewModel` and `StatsScreen`: the insights section and the goal type picker.
- Delete-account dialog: say that deleting the account does **not** cancel the subscription, and
  link to Play subscriptions.
- `data_extraction_rules.xml` and `backup_rules.xml`: exclude the saved Pro state from backup.

### Paywall content

Benefits, both plans with full price and period, trial length and what is charged afterwards,
"Cancel anytime in Google Play", Restore purchases, Terms and Privacy. Open it only when the user
taps a locked feature or the Pro row, never at app start.

## 5. Steps (one pull request each)

| # | Step | Done when |
| --- | --- | --- |
| 1 | `IProRepository` and `:billing` | Unit tests with a fake billing client cover every row of the rules table |
| 2 | Paywall and the Preferences row | A licence tester can buy, restore and cancel |
| 3 | Accent colour lock | The accent falls back and comes back with Pro |
| 4 | Reading insights | Calculations are unit tested, including sessions with no pages and sessions across midnight |
| 5 | Page and time goals | Book goals and earned achievements behave as before |
| 6 | Year in review | The image can be shared |
| 7 | Server verification, only when needed | A Supabase function checks the token with `purchases.subscriptionsv2.get`; Play notifications update a table users can only read |

Steps 1 and 4 don't depend on each other. Release Pro after step 5: before that there is too
little to sell.

## 6. Work in Play Console

1. Create the payments profile and complete the tax details.
2. Upload a build that includes the billing library to internal testing. Billing can't be tested
   end to end without it.
3. Create `liasse_pro`, both base plans and the trial offer.
4. Add licence testers. They pay nothing, and their renewals run faster.
5. Add subscriptions to the terms and privacy pages, and update the Data safety form.

## 7. After release

Watch the paywall-to-trial rate, the trial-to-paid rate and monthly cancellations in Play
Console. The app has no analytics today, so which locked feature opens the paywall stays unknown
unless we add some. That needs its own privacy decision.

## 8. Decisions

1. **Sync:** free (recommended) or Pro?
2. **Prices:** $2.99 monthly and $19.99 yearly?
3. **First Pro features:** insights, page and time goals, accent colours?
4. **Lifetime purchase:** not in the first version (recommended). It is easy to add later and hard
   to take back.
