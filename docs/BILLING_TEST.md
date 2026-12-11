# Testing the lifetime purchase

Mizu sells one Google Play product, `mizu_lifetime`: a one-time purchase that is never consumed and unlocks
everything (Legend) for good.

## A. Automatic checks (every build)

`BillingTest` runs on every push, with a fake Google Play. The build must be green.

| # | What it checks | Test |
|---|---|---|
| A1 | Nothing in the app consumes a purchase (`consumeAsync`, `ConsumeParams`) | `the lifetime product is never consumed anywhere in the app` |
| A2 | PURCHASED unlocks Legend; PENDING and other products unlock nothing | `a purchased lifetime unlocks everything, and a pending one never does` |
| A3 | Every PURCHASED purchase is acknowledged; a failed acknowledgement is retried on the next start; pending ones never are | `every purchased purchase is acknowledged, again on the next start if it failed` |
| A4 | Buying: cancel changes nothing, pending waits, purchased unlocks and is acknowledged | `buying acknowledges and unlocks, pending waits, cancelling changes nothing` |
| A5 | "Already owned" restores | `already owned on this Play account restores instead` |
| A6 | Restore purchases finds what the Play account owns | `restore purchases finds what this Play account owns` |
| A7 | A refund removes Premium, and owning it again brings it back | `a refunded purchase removes Premium, and owning it again brings it back` |
| A8 | Offline or no Play Store never removes anything | `Google Play not answering never removes anything` |
| A9 | A refund keeps Premium from a code or another purchase | `a refund keeps Premium that came from a code or another purchase` |
| A10 | The same answer twice changes nothing (no extra uploads) | `the same answer twice changes nothing, so it causes no upload` |
| A11 | A new phone unlocks from users/{uid} after login, even with another Play account; the raw token is never uploaded | `a new phone unlocks from the cloud after login, even with another Play account` |
| A12 | A refund seen on one phone reaches the others | `a refund seen on one phone reaches the other phones` |
| A13 | Old saves and old cloud copies keep their package | `old saves and old cloud copies keep their package` |
| A14 | Promo codes open Google Play's redeem page (tidied, never checked by Mizu); empty opens the plain page | `promo codes go to Google Play's redeem page, tidied but never checked` (FreePremiumTest) |
| A15 | A redeemed code unlocks like a purchase, says "Welcome, Legend." once, and not on another phone restoring from the cloud | `a redeemed promo code unlocks like a purchase and says Welcome, Legend once` |
| A16 | Free vs Premium: legends 1 to 20 free, the rest earned wait for Premium; Mori, stats, widgets, icons, freezes | the other tests in `FreePremiumTest` |

## B. On a real phone (by hand, before publishing)

**Before you start**

1. In Play Console, create the in-app product **`mizu_lifetime`** (one-time, managed). Set a price and make it
   **Active**.
2. Upload a build with this code to the **internal testing** track (Google Play only sells to apps it
   distributes), and install it from the testing link.
3. Add your test Google accounts under **Settings › License testing**. Their purchases are free, and refunds and
   test cards are available.
4. Use two Google accounts (Play account **A** and **B**), one Mizu account, and two phones if you can.

**Checklist.** Write ✅ or ❌ and the date.

| # | Steps | Expected | Result |
|---|---|---|---|
| B1 | Paywall as a logged-in user | One "Lifetime" card. The button shows Google Play's price, for example "Get Premium · ₹499.00", and there's a "Restore purchases" link | |
| B2 | Paywall as a guest, then **Get Premium** | Asks you to create an account first | |
| B3 | Buy with test card **"Test card, always approves"** | Google Play's sheet, then "Thank you! Premium is yours for good". Everything unlocks | |
| B4 | Play Console › Order management | The order shows as **acknowledged** (not "pending acknowledgement") | |
| B5 | Close Mizu fully and open it again | Still Premium | |
| B6 | Uninstall, reinstall, stay a guest, tap **Restore purchases** in Settings › Premium | "Your purchase is restored ✓", Premium back | |
| B7 | Buy with **"Slow test card, approves after a few minutes"** (fresh test account) | "Your payment is pending…", nothing unlocks yet. A few minutes later, with Mizu open or on the next start, Premium unlocks | |
| B8 | Buy with **"Slow test card, declines after a few minutes"** | Pending, then nothing unlocks | |
| B9 | Turn on flight mode, open Mizu, tap **Restore purchases** | "Couldn't reach Google Play…". Premium is **not** removed | |
| B10 | Phone 2, Play account **B**, log in to the same Mizu account | Premium unlocks after login, although B never bought it | |
| B11 | On phone 2, tap **Restore purchases** | "This Google Play account hasn't bought Mizu Premium…", and Premium **stays** | |
| B12 | Play Console › Order management: **refund and revoke** the purchase from B3. Open Mizu on phone 1 | Premium is removed on phone 1 | |
| B13 | Open Mizu on phone 2 (and wait for it to sync) | Premium is removed there too | |
| B14 | Buy again with account A | Premium comes back on both phones | |
| B15 | A user who unlocked a package with a code before this version: update the app | Keeps the package. A refund of a Play purchase never removes it | |
| B16 | Try to buy a second time with account A | Google Play says you already own it, and Mizu restores it | |

### Promo codes (In-app Promotions)

**Before you start:** in Play Console, open **Monetize › Promotions**, create a promotion for `mizu_lifetime`
with **one-time codes**, and download two codes (code 1 and code 2). Use two fresh test accounts that don't own
Mizu Lifetime yet.

| # | Steps | Expected | Result |
|---|---|---|---|
| P1 | Settings (or You) › Premium and purchases › **Redeem a promo code** | "Have a promo code?", the text field, **Redeem**, and "Each code works once…" | |
| P2 | Type code 1 with spaces and small letters, tap **Redeem** | The Play Store's redeem dialog opens with the code in capitals, spaces gone | |
| P3 | Confirm in the Play Store, then go back to Mizu | "Welcome, Legend." straight away, and Premium unlocked | |
| P4 | Play Console › Order management | The order is **acknowledged** | |
| P5 | With the other test account: **close Mizu fully**, open the Play Store › Profile › Payments › **Redeem code**, enter code 2 | Google Play confirms it | |
| P6 | Open Mizu (from the Play Store's **Open** button, or the launcher) | "Welcome, Legend." first, then Home with Premium | |
| P7 | Redeem code 2 again (any account) | Google Play says it was already used; Mizu changes nothing | |
| P8 | **Redeem** with the field empty | The Play Store's redeem page opens empty | |
| P9 | Phone 2, log in to the Mizu account from P3 (any Play account) | Premium after login | |
| P10 | Phone 2 with the P5 Play account, as a guest, tap **Restore purchases** | "Your purchase is restored ✓" | |
| P11 | Redeem while Mizu is open in the background (switch to the Play Store and back) | Premium unlocks when Mizu comes back to the screen | |

### Free and Premium

| # | Steps | Expected | Result |
|---|---|---|---|
| F1 | A free Pro user reaches the goal on the day legend 20 unlocks | After its unlock: "Hayate is waiting. Unlock all 60 legends for life." with Google Play's price and **Not now**. Only once that day | |
| F2 | Crew › Avatars as that free user | Legends 21 to 60 are locked with a small "Premium" label | |
| F3 | Stats › Month and All | "Month and All-time stats are Premium" with **See Premium**; Day and Week work | |
| F4 | Mori › Shop as a free user | Lands and trees show **Premium**; anything bought before stays | |
| F5 | Add the wide widget as a free user | "The wide widget is part of Mizu Premium…"; the small widget works | |
| F6 | Buy (or redeem), then check F1 to F5 | Everything unlocks; legends earned meanwhile appear, and only the newest is celebrated | |
| F7 | As Premium, miss one day between two goal days | The streak carries on (Playful's Home says "A streak freeze kept your streak safe yesterday"); a second missed day that week ends it | |

**If something fails:** note the step, the phone and Android version, the Play account, and what the screen
said. In Play Console, check the order's state (pending, acknowledged, refunded).

## Results

| Run | Date | Build | A (automatic) | B (by hand) |
|---|---|---|---|---|
| 1 | | | | |
