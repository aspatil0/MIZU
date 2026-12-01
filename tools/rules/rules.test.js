// Tests firestore.rules on Firebase's local emulator. Run "npm ci" and then "npm test" in this folder.
// Project ids that start with "demo-" never connect to a real Firebase project.

import { readFileSync } from 'node:fs'
import { after, before, beforeEach, test } from 'node:test'
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing'
import {
  collection, deleteDoc, doc, getDoc, getDocs, limit, orderBy, query, runTransaction, setDoc, setLogLevel,
  updateDoc, where
} from 'firebase/firestore'

setLogLevel('silent') // most of these tests are meant to be refused

let env

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-mizu',
    firestore: { rules: readFileSync(new URL('../../firestore.rules', import.meta.url), 'utf8') }
  })
})
beforeEach(() => env.clearFirestore())
after(() => env.cleanup())

const as = uid => env.authenticatedContext(uid).firestore()
const loggedOut = () => env.unauthenticatedContext().firestore()

// The same fields as newUserDoc and toCloudState in CloudMapping.kt.
const profile = (age = 25) => ({
  name: 'Asha', email: 'asha@example.com', age, sex: 'FEMALE', heightCm: 165, weightKg: 60.5,
  targetWeightKg: 58, goal: 'LOSE', activity: 'MODERATE', climate: 'HOT', createdAt: 1
})
const user = (age = 25) => ({ schema: 1, profile: profile(age) })
const state = (hidden = false) => ({
  settings: { reminders: {}, fillTheme: 'LIQUID', appTheme: 'LIGHT', nickname: 'Calm Fox 11', hidden },
  premium: 'NONE', stats: { currentStreak: 1, bestStreak: 2, totalMl: 500 },
  collected: ['mizu'], buddyDates: { mizu: 0 }, badges: {}, currentBuddy: 'mizu', lastSyncAt: 5
})
const day = date => ({ date, characterId: 'mizu', water: [{ id: 1, ml: 250 }], meals: [], goalReached: false, points: 10 })
const entry = { name: 'Calm Fox 11', rank: 'Recruit', streak: 3, weeklyPoints: 120, weekId: '2026-W49' }

/** Adds data without checking the rules. */
const seed = (path, data) =>
  env.withSecurityRulesDisabled(context => setDoc(doc(context.firestore(), path), data))

/** An account with a profile, progress, a day and a leaderboard entry. */
async function seedAccount(uid, hidden = false) {
  await seed(`users/${uid}`, { ...user(), ...state(hidden) })
  await seed(`users/${uid}/days/2026-12-01`, day('2026-12-01'))
  await seed(`leaderboard/${uid}`, entry)
}

// ---------- What the app needs ----------

test('sign-up: checks that there is no profile, then saves it', async () => {
  const db = as('asha')
  await assertSucceeds(getDoc(doc(db, 'users/asha')))
  await assertSucceeds(runTransaction(db, async t => {
    const ref = doc(db, 'users/asha')
    if (!(await t.get(ref)).exists()) t.set(ref, user())
  }))
})

test('sync: reads, joins and saves 20 days at once, then the rest', async () => {
  const db = as('asha')
  await seed('users/asha', user())
  const refs = Array.from({ length: 20 }, (_, i) => doc(db, `users/asha/days/2026-11-${String(i + 1).padStart(2, '0')}`))
  await assertSucceeds(runTransaction(db, async t => {
    await t.get(doc(db, 'users/asha'))
    for (const ref of refs) await t.get(ref)
    for (const ref of refs) t.set(ref, day(ref.id))
  }))
  await assertSucceeds(setDoc(doc(db, 'users/asha'), { ...user(), ...state() }, { merge: true }))
})

test('a first upload can save the progress without sending the profile again', async () => {
  await seed('users/asha', user())
  await assertSucceeds(setDoc(doc(as('asha'), 'users/asha'), state(), { merge: true }))
})

test('restore: downloads the profile and every day', async () => {
  await seedAccount('asha')
  const db = as('asha')
  await assertSucceeds(getDoc(doc(db, 'users/asha')))
  await assertSucceeds(getDocs(query(collection(db, 'users/asha/days'), orderBy('__name__'), limit(200))))
})

test('deleting an account: 200 days at once, then everything else', async () => {
  await seedAccount('asha')
  const db = as('asha')
  const dates = Array.from({ length: 200 }, (_, i) => new Date(Date.UTC(2026, 0, 1 + i)).toISOString().slice(0, 10))
  await env.withSecurityRulesDisabled(async context => {
    for (const date of dates) await setDoc(doc(context.firestore(), `users/asha/days/${date}`), day(date))
  })
  await assertSucceeds(runTransaction(db, async t => {
    for (const date of dates) t.delete(doc(db, `users/asha/days/${date}`))
  }))
  await assertSucceeds(runTransaction(db, async t => {
    t.delete(doc(db, 'leaderboard/asha'))
    t.delete(doc(db, 'users/asha'))
  }))
})

test('deleting an unfinished account works when there is nothing to delete', async () => {
  const db = as('asha')
  await assertSucceeds(getDocs(query(collection(db, 'users/asha/days'), limit(200))))
  await assertSucceeds(runTransaction(db, async t => {
    t.delete(doc(db, 'leaderboard/asha'))
    t.delete(doc(db, 'users/asha'))
  }))
})

test('leaderboard: joins, changes nickname, hides, and loads the top 20', async () => {
  await seed('users/asha', { ...user(), ...state() })
  const db = as('asha')
  const publish = data => runTransaction(db, async t => {
    await t.get(doc(db, 'users/asha'))
    const ref = doc(db, 'leaderboard/asha')
    if (data) t.set(ref, data); else t.delete(ref)
  })
  await assertSucceeds(publish(entry))
  await assertSucceeds(publish({ ...entry, name: 'Swift Wave 99', weeklyPoints: 2000 }))
  await assertSucceeds(getDocs(query(
    collection(as('ravi'), 'leaderboard'),
    where('weekId', '==', '2026-W49'), orderBy('weeklyPoints', 'desc'), limit(20)
  )))
  await assertSucceeds(publish(null))
})

test('leaderboard: works before any settings have been saved', async () => {
  await seed('users/asha', user())
  await assertSucceeds(setDoc(doc(as('asha'), 'leaderboard/asha'), entry))
})

// ---------- Private data ----------

test('nobody else can read or change private data', async () => {
  await seedAccount('asha')
  await seed('users/ravi', user())
  for (const db of [as('ravi'), loggedOut()]) {
    for (const path of ['users/asha', 'users/asha/days/2026-12-01']) {
      await assertFails(getDoc(doc(db, path)))
      await assertFails(setDoc(doc(db, path), user()))
      await assertFails(updateDoc(doc(db, path), { premium: 'LEGEND' }))
      await assertFails(deleteDoc(doc(db, path)))
    }
    await assertFails(getDocs(collection(db, 'users')))
    await assertFails(getDocs(collection(db, 'users/asha/days')))
    await assertFails(setDoc(doc(db, 'users/asha/days/2026-12-02'), day('2026-12-02')))
  }
})

test('nobody can list all the users, not even with an account', async () => {
  await seedAccount('asha')
  await assertFails(getDocs(query(collection(as('asha'), 'users'), limit(1))))
})

test('logged-out people, such as guests, can do nothing', async () => {
  const db = loggedOut()
  await seedAccount('asha')
  await assertFails(setDoc(doc(db, 'users/guest'), user()))
  await assertFails(getDoc(doc(db, 'leaderboard/asha')))
  await assertFails(getDocs(query(collection(db, 'leaderboard'), limit(20))))
  await assertFails(setDoc(doc(db, 'leaderboard/guest'), entry))
})

test('accounts are 18+ only', async () => {
  const db = as('asha')
  await assertFails(setDoc(doc(db, 'users/asha'), user(17)))
  await assertFails(setDoc(doc(db, 'users/asha'), user('25')))
  await assertFails(setDoc(doc(db, 'users/asha'), user(null)))
  await assertFails(setDoc(doc(db, 'users/asha'), { schema: 1 }))
  await assertSucceeds(setDoc(doc(db, 'users/asha'), user(18)))
  await assertFails(updateDoc(doc(db, 'users/asha'), { 'profile.age': 17 }))
  await assertFails(setDoc(doc(db, 'users/asha'), state())) // would remove the profile
})

test('days need a profile, so a deleted account can not come back', async () => {
  const db = as('asha')
  const ref = doc(db, 'users/asha/days/2026-12-01')
  await assertFails(setDoc(ref, day('2026-12-01')))
  await assertFails(setDoc(doc(db, 'users/asha'), state(), { merge: true }))
  await assertFails(setDoc(doc(db, 'leaderboard/asha'), entry))
  await seed('users/asha', user())
  await assertSucceeds(setDoc(ref, day('2026-12-01')))
})

// ---------- Leaderboard ----------

test('people can change only their own entry', async () => {
  await seedAccount('asha')
  await seedAccount('ravi')
  await assertFails(setDoc(doc(as('ravi'), 'leaderboard/asha'), entry))
  await assertFails(updateDoc(doc(as('ravi'), 'leaderboard/asha'), { weeklyPoints: 0 }))
  await assertFails(deleteDoc(doc(as('ravi'), 'leaderboard/asha')))
  await assertSucceeds(getDoc(doc(as('ravi'), 'leaderboard/asha')))
})

test('only allowed entries can be saved', async () => {
  await seed('users/asha', { ...user(), ...state() })
  const ref = doc(as('asha'), 'leaderboard/asha')
  const { rank, ...noRank } = entry
  const bad = [
    { ...entry, weeklyPoints: 2001 }, { ...entry, weeklyPoints: -1 }, { ...entry, weeklyPoints: 10.5 },
    { ...entry, weeklyPoints: '120' }, { ...entry, streak: -1 }, { ...entry, streak: 36501 }, { ...entry, rank: 'Emperor' },
    { ...entry, name: 'Asha' }, { ...entry, name: 'Calm Fox 11 Asha' }, { ...entry, name: 'xCalm Fox 11' },
    { ...entry, name: 'Calm Fox 09' }, { ...entry, name: 'Calm Fox 11\nAsha' }, { ...entry, name: 5 },
    { ...entry, weekId: 'now' }, { ...entry, weekId: 202649 },
    { ...entry, email: 'asha@example.com' }, noRank, {}
  ]
  for (const data of bad) await assertFails(setDoc(ref, data))
  await assertSucceeds(setDoc(ref, entry))
  await assertFails(updateDoc(ref, { weeklyPoints: 2001 }))
  await assertFails(updateDoc(ref, { realName: 'Asha' }))
})

test('hidden people can not be put back, but their entry can be deleted', async () => {
  await seedAccount('asha', true)
  const ref = doc(as('asha'), 'leaderboard/asha')
  await assertFails(setDoc(ref, { ...entry, weeklyPoints: 130 }))
  await assertSucceeds(deleteDoc(ref))
  await assertFails(setDoc(ref, entry))
})

test('the whole leaderboard can not be downloaded at once', async () => {
  const board = collection(as('ravi'), 'leaderboard')
  await assertFails(getDocs(board))
  await assertFails(getDocs(query(board, limit(21))))
})

// ---------- Everything else ----------

test('nothing else is allowed', async () => {
  await seed('users/asha', user())
  await seed('other/thing', { a: 1 })
  const db = as('asha')
  for (const path of ['other/thing', 'other/asha', 'leaderboard/asha/more/thing']) {
    await assertFails(getDoc(doc(db, path)))
    await assertFails(setDoc(doc(db, path), { a: 1 }))
    await assertFails(deleteDoc(doc(db, path)))
  }
})
