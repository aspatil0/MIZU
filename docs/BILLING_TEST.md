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

**If something fails:** note the step, the phone and Android version, the Play account, and what the screen
said. In Play Console, check the order's state (pending, acknowledged, refunded).

## Results

| Run | Date | Build | A (automatic) | B (by hand) |
|---|---|---|---|---|
| 1 | | | | |
