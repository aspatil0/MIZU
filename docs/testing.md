# Testing Mizu on a real phone

The automatic tests use a pretend cloud, and the security rules are tested on a local emulator. **Only these tests check the real Firebase project, real emails and a real phone.** Run them before sharing a new version.

## Before you start

- [ ] [`firestore.rules`](../firestore.rules) is published, and the leaderboard index says **Enabled** (see "Firebase setup" in the [README](../README.md#firebase-setup)).
- [ ] `docs/privacy.html` is on the website.
- [ ] You have the latest `mizu.apk`, and the internet works.
- [ ] You have **two email addresses** that you can open, and haven't used for Mizu. Use a password that you don't use anywhere else.

**Tests 1, 2 and 3 uninstall Mizu, which deletes guest progress for good.** If you have progress to keep, do test 5 first and choose **Create account** with a separate email address. Log that account out before starting test 1. Only continue once Account says **All progress saved ✓**, and never choose **Log out and lose it**. Use another phone for these tests if you can.

If Mizu says **"The cloud couldn't save this. Please try again later."** when you sign up, check that the rules are published.

## The main tests

### 1. Guest progress is lost after uninstalling

1. Install Mizu and choose **Continue as guest**. Check that the warning says your progress is saved only on this phone, then continue.
2. Fill in your profile, then log some drinks and a meal.
3. Close Mizu completely and open it again. **Your progress should still be there.**
4. Uninstall Mizu, reinstall it and open it.

**Pass:** Mizu starts from the beginning, with nothing saved. That's what the warning said. In **Firebase → Authentication**, no new user was added.

### 2. Register, uninstall and get everything back

1. Choose **Create account**, use your first email address and finish the steps. Use an age of 18 or over.
2. Log different drinks and a meal. Reach your water goal to collect the buddy and earn a badge.
3. Change the look in **Settings**, and the reminder settings.
4. In **Settings → Account**, wait for **All progress saved ✓**.
5. Take screenshots of Home, Meals, History, Goals (streak and badges), the Crew, Settings and Reminders.
6. In **Firebase → Firestore → users**, check that your account has a profile and a document for today in `days`.
7. Uninstall Mizu and reinstall it. Choose **Log in** and use the same email and password.

**Pass:** you see **Restoring your progress…**, then everything matches your screenshots: profile, drinks, meals, history, streak, badges, buddies, look and reminder settings. Nothing is missing or repeated. Android may ask for permission to send notifications again.

### 3. Guest, then register, uninstall and get everything back

1. Uninstall and reinstall Mizu, then choose **Continue as guest**.
2. Log drinks and a meal, and reach your goal. Take the same screenshots as in test 2.
3. In **Settings**, choose **Create a free account** and use your second email address.
4. Wait for **All your progress is now safe in the cloud ✓**. **Everything should still be on the phone.**
5. In Firestore, find this account. Today's document in `days` should have every drink and meal, and the account should have your badges and buddies.
6. Uninstall Mizu, reinstall it and log in with the second email address.

**Pass:** everything matches your screenshots.

### 4. Wrong password and forgotten password

1. Log out. On **Log in**, enter your email and a wrong password. **You should see a friendly message, and stay on the same screen:** "That email and password don't match. Check them, or reset your password."
2. Choose **Forgot password?** and ask for a reset email. **Mizu should say:** "Check your inbox! If that email has an account, we've sent a link to reset its password." Look in your spam folder too.
3. Open the link in the email and choose a new password.
4. Log in with the new password. **Everything should come back.**
5. Log out, then try the old password. **It shouldn't work.**

**Pass:** all of this works, and Mizu never crashes. The reset message should be the same for an email that has no account.

## More tests

### 5. Updating keeps your progress

Do this with progress in an older version of Mizu, such as build 26. **Don't uninstall it.** Install the new `mizu.apk` over it.

**Pass:** it installs without an error. Before Home opens, Mizu offers **Create account**, **I already have an account** and **Continue as guest**. If your profile says you're under 18, it offers only guest mode. Whichever you choose, all your progress is still there.

### 6. Offline

1. While logged in, turn on aeroplane mode and log two drinks. **They should appear straight away**, and **Settings → Account** should say **Offline – will sync**.
2. Close Mizu and open it again. **Both drinks should still be there.**
3. Close Mizu again, then turn aeroplane mode off and wait a few minutes. Android chooses when this runs, so battery saver can delay it. If it hasn't happened yet, open Mizu. **Both drinks should be in Firestore, each only once.**

### 7. Two phones (if you have them)

Log in to the same account on two phones. Log a different drink on each, and wait for both to say **All progress saved ✓**. Firestore should have both drinks, each only once. To see both on the first phone, log another drink on it.

### 8. Leaderboard

1. Open the Dojo. **You shouldn't be on the leaderboard yet.** Choose a nickname and join.
2. In Firestore, `leaderboard` should have only your nickname, rank, streak, weekly points and week. It shouldn't have your name or email address.
3. Choose **Hide me**. **Your entry should disappear from Firestore.** Choose **Show me again**, and it should come back.
4. Continue as a guest. **The Dojo should be locked.**

If it says "The leaderboard isn't ready yet", check that the index is **Enabled**.

### 9. Under 18

Choose **Create account** and enter an age of 17. **Mizu should politely offer guest mode, and Firebase → Authentication shouldn't have a new user.**

### 10. Delete an account

1. Join the leaderboard, then choose **Settings → Account → Delete my account**. Try a wrong password first. **Nothing should be deleted.**
2. Now use the right password. **The Welcome screen should appear.**
3. Check Firebase. The user should be gone from **Authentication**, and from `users` (including `days`) and `leaderboard` in Firestore. **Logging in with that account shouldn't work.**

### 11. Reminders and other screens

1. In **Reminders**, set a custom time with the keyboard. **Mizu shouldn't freeze.** This needs the Pro or Legend package.
2. Turn reminders on, and wait for one. Tap **+250 ml**. **The drink should be added once.**
3. Try both the light and dark looks, and make your phone's text larger. **Everything should stay readable.**
4. Open the Privacy Policy from Settings. **The page should load.**

### 12. Mizu's moods, the widget and app icons

1. The launcher icon is the drop in a ring, on navy. Open **Settings › App icon**: **Default** is chosen,
   and **Mizu** can be chosen at any time. Sparkle says "Reach a 7-day streak" and Golden says "Comes
   with Legend" until you unlock them.
2. Choose an unlocked icon, then go to the home screen. After a few seconds the launcher shows the
   new icon (some launchers take longer). Open the app from it: everything is still there.
3. Turn on **Mood icon**. After 20:00, on a day your streak is at risk, the icon turns grey within an
   hour. Reach your goal, leave the app, and it goes back.
4. Choose **Default** and turn on **Progress icon**. Log water past a quarter of your goal and leave the
   app: the ring on the launcher icon shows that quarter. Turn it off again.
5. On Home, tap **Add widget** on "Add Mizu to your home screen", or add the Mizu widgets from the
   launcher's widget list. Tap **+250 ml** on the 4 × 2 widget: the water goes up in the app too.
6. In Playful, turn off **Settings › Mizu's moods › Show sad moods**: Mizu never looks sadder than thirsty.
7. Restart the phone: the icon you chose and the widgets are still there.

### 13. Living icon

1. In **Settings › App icon**, turn on **Living icon** (it's off at first). Leave the app: the launcher icon matches the time
   of day (morning: waking up; midday: joyful or tired; evening: blooming or wilting).
2. Debug app only: **Settings › Testing** has a button for each Living icon state. Tap one, leave the
   app, and the launcher icon changes to it. Tap **auto** to go back to the real time.
3. Put Mizu in a home-screen folder, switch the state, and check whether it stays in the folder.
4. Choose **Mizu**, **Sparkle** or **Golden**: Living icon turns off. Turn Living icon on again: the icon follows
   the day again.

### 14. Focus and Playful

1. Install Mizu fresh. The guide says **Drink water, fill the ring**. Profile setup ends with **Choose
   your style**, with Focus chosen. Home shows the ring and **Today by hour**, and the tabs are Home,
   Insights, Goals and Profile.
2. In **Settings › Appearance**, choose **Playful**: buddies, the island and Mizu's moods appear, and
   every drink, streak and badge is still there. Choose **Focus** again: the same data, the Focus look.
3. In Focus, **Settings › Reminders › Tone** is **Coach**, and a reminder has no emoji or buddy. The
   widget shows the ring and **+250 ml**.
4. Install a new build over an older one (before styles): the look doesn't change, and Home shows
   **Try the new Focus style** once. **Keep this look** hides it for good.

## If something goes wrong

Write down the test and step number, what you expected, what happened, the build number and your phone's Android version. Take a screenshot if you can, but **hide passwords, email addresses and keys before sharing it.** Crashes while you're logged in usually appear in **Firebase → Crashlytics** after you open Mizu again.

Afterwards, delete your test accounts with **Delete my account**.
