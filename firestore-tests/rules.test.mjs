import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertSucceeds, assertFails } from '@firebase/rules-unit-testing';
import {
  doc, setDoc, getDoc, updateDoc, deleteDoc, addDoc, collection, query, where, getDocs,
  arrayUnion, arrayRemove, runTransaction,
} from 'firebase/firestore';

const rulesPath = process.argv[2];
const env = await initializeTestEnvironment({
  projectId: 'spinach-rules-test',
  firestore: { rules: readFileSync(rulesPath, 'utf8'), host: '127.0.0.1', port: 8080 },
});

const DAY = 86400000;
const now = Date.now();
const lottery = (extra) => ({
  campsiteId: 'c1', ownerId: 'owner1', registrationStart: 0, registrationEnd: now + 10 * DAY,
  bookingStart: 0, bookingEnd: 0, winnerCount: 1, waitlist: [], winners: [], losers: [],
  drawn: false, campsiteIds: ['c1'], waitlistCapacity: null, ...extra,
});

await env.withSecurityRulesDisabled(async (ctx) => {
  const db = ctx.firestore();
  await setDoc(doc(db, 'admins/admin1'), {});
  await setDoc(doc(db, 'campsites/c1'), { name: 'Lake', ownerId: 'owner1', images: ['u1'] });
  await setDoc(doc(db, 'campsites/c2'), { name: 'Pine', ownerId: 'owner1', images: [] });
  await setDoc(doc(db, 'lotteries/L1'), lottery({}));
  await setDoc(doc(db, 'lotteries/L2'), lottery({ waitlist: ['e1', 'e2'], registrationEnd: now - 2 * DAY }));
  await setDoc(doc(db, 'lotteries/L3'), lottery({ drawn: true, winners: ['e1'], losers: ['e2'] }));
  await setDoc(doc(db, 'lotteries/L4'), lottery({ waitlist: ['e1'], waitlistCapacity: 1 }));
  await setDoc(doc(db, 'lotteries/L5'), lottery({}));
  // Shared lottery story: owner2 has campsites c3 and c4
  await setDoc(doc(db, 'campsites/c3'), { name: 'Ridge', ownerId: 'owner2', images: [] });
  await setDoc(doc(db, 'campsites/c4'), { name: 'Creek', ownerId: 'owner2', images: [] });
  await setDoc(doc(db, 'lotteries/S1'), lottery({ openToOtherOwners: true, ownerIds: [] }));
  await setDoc(doc(db, 'lotteries/S2'), lottery({ openToOtherOwners: false, ownerIds: [] }));
  await setDoc(doc(db, 'lotteries/S3'), lottery({ openToOtherOwners: true, ownerIds: [], drawn: true }));
  await setDoc(doc(db, 'lotteries/S4'), lottery({ openToOtherOwners: true, ownerIds: [] }));
  await setDoc(doc(db, 'lotteries/L6'), lottery({ waitlist: ['e1', 'e2'], registrationEnd: now - 2 * DAY }));
  const res = { campsiteId: 'c1', campsiteName: 'Lake', lotteryId: 'L3', ownerId: 'owner1', dates: [], rulesAcknowledged: true, createdAt: 1 };
  await setDoc(doc(db, 'reservations/r1'), { ...res, entrantId: 'e1', status: 'ACTIVE' });
  await setDoc(doc(db, 'reservations/r2'), { ...res, entrantId: 'e1', status: 'ACTIVE' });
  await setDoc(doc(db, 'notifications/n1'), { senderId: 'owner1', recipientId: 'e1', message: 'hi', read: false });
  await setDoc(doc(db, 'messages/m1'), { senderId: 'owner1', recipientId: 'e1', reservationId: 'r1', text: 'hi' });
  await setDoc(doc(db, 'users/e2'), { name: 'E2', notificationsEnabled: true });
});

const as = (uid) => env.authenticatedContext(uid).firestore();
const owner = as('owner1'), e1 = as('e1'), e2 = as('e2'), admin = as('admin1');
const owner2 = as('owner2');
// like LotteryRepository.addCampsite
const addCampsite = (db, lotteryId, campsiteId, uid) =>
  updateDoc(doc(db, `lotteries/${lotteryId}`), { campsiteIds: arrayUnion(campsiteId), ownerIds: arrayUnion(uid) });
const anon = env.unauthenticatedContext().firestore();

// Ratings are written over REST, because the app saves the campsite's ratings as decimals
// and the review's as a whole number. The JavaScript SDK would save both as whole numbers,
// and the rules don't treat 4 and 4.0 as equal.
const documents = 'projects/spinach-rules-test/databases/(default)/documents';
const value = (v, decimal = false) => {
  if (Array.isArray(v)) return { arrayValue: { values: v.map((x) => value(x, decimal)) } };
  if (typeof v === 'string') return { stringValue: v };
  return decimal || !Number.isInteger(v) ? { doubleValue: v } : { integerValue: String(v) };
};
const base64 = (o) => Buffer.from(JSON.stringify(o)).toString('base64url');
const token = (uid) => `${base64({ alg: 'none', typ: 'JWT' })}.${base64({
  sub: uid, user_id: uid, iat: 0, aud: 'spinach-rules-test',
  iss: 'https://securetoken.google.com/spinach-rules-test', firebase: { sign_in_provider: 'anonymous' },
})}.`;
// Writes every [path, data, isUpdate] together. uid null is signed out, SETUP ignores the rules.
const SETUP = Symbol('setup');
const write = async (uid, ...changes) => {
  const writes = changes.map(([path, data, isUpdate]) => ({
    update: {
      name: `${documents}/${path}`,
      fields: Object.fromEntries(Object.entries(data).map(([k, v]) => [k, value(v, k === 'ratings')])),
    },
    ...(isUpdate && { updateMask: { fieldPaths: Object.keys(data) }, currentDocument: { exists: true } }),
  }));
  const auth = uid === null ? {} : { Authorization: `Bearer ${uid === SETUP ? 'owner' : token(uid)}` };
  const response = await fetch(`http://127.0.0.1:8080/v1/${documents}:commit`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', ...auth },
    body: JSON.stringify({ writes }),
  });
  if (!response.ok) {
    const { error } = await response.json();
    throw new Error(`${error.status}: ${error.message}`);
  }
};

// e2 already rated R1. e2's rating of R2 is missing from the campsite's list.
await write(SETUP,
  ['campsites/R1', { name: 'Rated', ownerId: 'owner1', ratings: [5, 1, 5], reviews: ['Nice', 'Noisy'] }],
  ['campsites/R1/reviews/e2', { campsiteId: 'R1', authorId: 'e2', rating: 5, comment: 'Nice' }],
  ['campsites/R1/reviews/e3', { campsiteId: 'R1', authorId: 'e3', rating: 1, comment: 'Noisy' }],
  ['campsites/R2', { name: 'Old', ownerId: 'owner1', ratings: [3], reviews: [] }],
  ['campsites/R2/reviews/e2', { campsiteId: 'R2', authorId: 'e2', rating: 4, comment: '' }],
  ['campsites/R3', { name: 'No lists yet', ownerId: 'owner1' }]);

// like removing the first match from a Kotlin list, then adding to the end
const replaceOne = (list, old, added) => {
  const copy = [...list];
  const index = copy.indexOf(old);
  if (index >= 0) copy.splice(index, 1);
  return [...copy, added];
};
const load = async (id, author) => [
  (await getDoc(doc(admin, `campsites/${id}`))).data(),
  (await getDoc(doc(admin, `campsites/${id}/reviews/${author}`))).data(),
];
// like ReviewRepository.saveRating
const rate = async (uid, author, id, rating) => {
  const [site, old] = await load(id, author);
  await write(uid,
    [`campsites/${id}`, { ratings: replaceOne(site.ratings ?? [], old?.rating, rating) }, true],
    [`campsites/${id}/reviews/${author}`, { campsiteId: id, authorId: author, rating, comment: old?.comment ?? '' }]);
};
// like ReviewRepository.saveReview
const comment = async (uid, author, id, text) => {
  const [site, old] = await load(id, author);
  await write(uid,
    [`campsites/${id}`, { reviews: replaceOne(site.reviews ?? [], old.comment || undefined, text) }, true],
    [`campsites/${id}/reviews/${author}`, { comment: text }, true]);
};
// like AdminRepository.removeRating and removeReview
const moderate = async (uid, author, id, field, list, empty) => {
  const [site, old] = await load(id, author);
  await write(uid,
    [`campsites/${id}`, { [list]: replaceOne(site[list], old[field], null).slice(0, -1) }, true],
    [`campsites/${id}/reviews/${author}`, { [field]: empty }, true]);
};
// writes whatever it is given to both documents, for the checks that should be blocked
const forge = (uid, author, id, campsiteChanges, review) => write(uid,
  [`campsites/${id}`, campsiteChanges, true],
  [`campsites/${id}/reviews/${author}`, { campsiteId: id, authorId: author, comment: '', ...review }]);
const campsiteIs = async (id, expected) => {
  const data = (await getDoc(doc(admin, `campsites/${id}`))).data();
  for (const [key, value] of Object.entries(expected)) {
    if (JSON.stringify(data[key]) !== JSON.stringify(value)) {
      throw new Error(`${key} is ${JSON.stringify(data[key])}, expected ${JSON.stringify(value)}`);
    }
  }
};

const checks = [
  ['nobody signed in cannot read campsites', () => assertFails(getDoc(doc(anon, 'campsites/c1')))],
  ['owner registers own campsite', () => assertSucceeds(addDoc(collection(owner, 'campsites'), { name: 'New', ownerId: 'owner1' }))],
  ['cannot register a campsite for someone else', () => assertFails(addDoc(collection(owner, 'campsites'), { name: 'X', ownerId: 'e1' }))],
  ['owner edits own campsite', () => assertSucceeds(updateDoc(doc(owner, 'campsites/c1'), { name: 'Lake 2' }))],
  ['entrant cannot edit campsite', () => assertFails(updateDoc(doc(e1, 'campsites/c1'), { name: 'Mine' }))],
  ['owner cannot give campsite away', () => assertFails(updateDoc(doc(owner, 'campsites/c1'), { ownerId: 'e1' }))],
  ['admin removes an image', () => assertSucceeds(updateDoc(doc(admin, 'campsites/c1'), { images: arrayRemove('u1') }))],
  ['entrant cannot delete campsite', () => assertFails(deleteDoc(doc(e1, 'campsites/c2')))],
  ['entrant searches campsites', () => assertSucceeds(getDocs(collection(e2, 'campsites')))],

  ['owner writes rules', () => assertSucceeds(setDoc(doc(owner, 'campsiteRules/c1'), { ownerId: 'owner1', text: 'No fires', updatedAt: 1 }))],
  ['entrant cannot write rules', () => assertFails(setDoc(doc(e1, 'campsiteRules/c1'), { ownerId: 'e1', text: 'x', updatedAt: 1 }))],
  ['entrant reads rules', () => assertSucceeds(getDoc(doc(e1, 'campsiteRules/c1')))],

  ['owner creates lottery', () => assertSucceeds(addDoc(collection(owner, 'lotteries'), lottery({})))],
  ['cannot create lottery for someone else', () => assertFails(addDoc(collection(e1, 'lotteries'), lottery({})))],
  ['entrant joins (transaction like joinLottery)', () => assertSucceeds(runTransaction(e1, async (tx) => {
    const ref = doc(e1, 'lotteries/L1'); await tx.get(ref); tx.update(ref, { waitlist: arrayUnion('e1') });
  }))],
  ['entrant cannot add someone else', () => assertFails(updateDoc(doc(e1, 'lotteries/L1'), { waitlist: arrayUnion('e9') }))],
  ['entrant cannot touch winners', () => assertFails(updateDoc(doc(e1, 'lotteries/L1'), { winners: ['e1'] }))],
  ['entrant leaves', () => assertSucceeds(updateDoc(doc(e1, 'lotteries/L1'), { waitlist: arrayRemove('e1') }))],
  ['cannot join a full waitlist', () => assertFails(updateDoc(doc(e2, 'lotteries/L4'), { waitlist: arrayUnion('e2') }))],
  ['entrant phone runs a due draw (full set like drawDueLotteries)', () => assertSucceeds(
    setDoc(doc(e2, 'lotteries/L2'), lottery({ registrationEnd: now - 2 * DAY, winners: ['e2'], losers: ['e1'], waitlist: [], drawn: true })))],
  ['entrant phone runs a due draw (update like drawDueLotteries)', () => assertSucceeds(
    updateDoc(doc(e2, 'lotteries/L6'), { waitlist: [], winners: ['e2'], losers: ['e1'], drawn: true }))],
  ['cannot draw before registration is over', () => assertFails(
    setDoc(doc(e2, 'lotteries/L5'), lottery({ winners: ['e2'], drawn: true })))],
  ['owner edits own lottery', () => assertSucceeds(updateDoc(doc(owner, 'lotteries/L5'), { winnerCount: 3 }))],
  ['other owner adds own campsite to shared lottery', () => assertSucceeds(addCampsite(owner2, 'S1', 'c3', 'owner2'))],
  ['other owner adds a second campsite', () => assertSucceeds(addCampsite(owner2, 'S1', 'c4', 'owner2'))],
  ['cannot add someone else campsite to shared lottery', () => assertFails(addCampsite(e1, 'S1', 'c2', 'e1'))],
  ['cannot add two campsites in one write', () => assertFails(updateDoc(doc(owner2, 'lotteries/S4'),
    { campsiteIds: arrayUnion('c3', 'c4'), ownerIds: arrayUnion('owner2') }))],
  ['cannot add to a lottery that is not shared', () => assertFails(addCampsite(owner2, 'S2', 'c3', 'owner2'))],
  ['cannot add to a drawn shared lottery', () => assertFails(addCampsite(owner2, 'S3', 'c3', 'owner2'))],
  ['other owner cannot change other fields', () => assertFails(updateDoc(doc(owner2, 'lotteries/S1'), { winnerCount: 99 }))],
  ['owner lists shared lotteries', () => assertSucceeds(getDocs(query(collection(owner2, 'lotteries'),
    where('openToOtherOwners', '==', true), where('drawn', '==', false))))],
  ['entrant lists lotteries they joined', () => assertSucceeds(getDocs(query(collection(e1, 'lotteries'), where('winners', 'array-contains', 'e1'))))],

  ['winner reserves', () => assertSucceeds(addDoc(collection(e1, 'reservations'), {
    campsiteId: 'c1', lotteryId: 'L3', entrantId: 'e1', ownerId: 'owner1', status: 'ACTIVE', dates: [1], rulesAcknowledged: true, createdAt: 2 }))],
  ['loser cannot reserve', () => assertFails(addDoc(collection(e2, 'reservations'), {
    campsiteId: 'c1', lotteryId: 'L3', entrantId: 'e2', ownerId: 'owner1', status: 'ACTIVE', dates: [1], rulesAcknowledged: true, createdAt: 2 }))],
  ['search reads all active reservations', () => assertSucceeds(getDocs(query(collection(e2, 'reservations'), where('status', '==', 'ACTIVE'))))],
  ['someone else cannot cancel', () => assertFails(updateDoc(doc(e2, 'reservations/r1'), { status: 'CANCELLED' }))],
  ['entrant cancels', () => assertSucceeds(updateDoc(doc(e1, 'reservations/r1'), { status: 'CANCELLED' }))],
  ['entrant cannot reject', () => assertFails(updateDoc(doc(e1, 'reservations/r2'), { status: 'REJECTED' }))],
  ['owner rejects', () => assertSucceeds(updateDoc(doc(owner, 'reservations/r2'), { status: 'REJECTED' }))],

  ['owner sends notification', () => assertSucceeds(addDoc(collection(owner, 'notifications'), { senderId: 'owner1', recipientId: 'e1', message: 'x', read: false }))],
  ['cannot send as someone else', () => assertFails(addDoc(collection(e1, 'notifications'), { senderId: 'owner1', recipientId: 'e2', message: 'x', read: false }))],
  ['owner lists sent notifications', () => assertSucceeds(getDocs(query(collection(owner, 'notifications'), where('senderId', '==', 'owner1'))))],
  ['entrant cannot read the whole log', () => assertFails(getDocs(collection(e1, 'notifications')))],
  ['admin reads the whole log', () => assertSucceeds(getDocs(collection(admin, 'notifications')))],
  ['recipient marks read', () => assertSucceeds(updateDoc(doc(e1, 'notifications/n1'), { read: true }))],

  ['owner messages entrant on own reservation', () => assertSucceeds(addDoc(collection(owner, 'messages'), { senderId: 'owner1', recipientId: 'e1', reservationId: 'r1', text: 'see you' }))],
  ['cannot message on another owner reservation', () => assertFails(addDoc(collection(e2, 'messages'), { senderId: 'e2', recipientId: 'e1', reservationId: 'r1', text: 'x' }))],
  ['admin reads message log', () => assertSucceeds(getDocs(collection(admin, 'messages')))],
  ['entrant cannot read message log', () => assertFails(getDocs(collection(e2, 'messages')))],

  ['user checks own admin doc', () => assertSucceeds(getDoc(doc(e1, 'admins/e1')))],
  ['user cannot read other admin docs', () => assertFails(getDoc(doc(e1, 'admins/admin1')))],
  ['nobody can make themselves admin', () => assertFails(setDoc(doc(e1, 'admins/e1'), {}))],

  ['user writes own profile', () => assertSucceeds(setDoc(doc(e1, 'users/e1'), { name: 'E1', notificationsEnabled: true }))],
  ['user cannot write another profile', () => assertFails(setDoc(doc(e1, 'users/e2'), { name: 'hacked' }))],
  ['owner reads notificationsEnabled', () => assertSucceeds(getDoc(doc(owner, 'users/e2')))],
  ['admin lists profiles', () => assertSucceeds(getDocs(collection(admin, 'users')))],
  ['admin removes a profile', () => assertSucceeds(deleteDoc(doc(admin, 'users/e2')))],
  ['admin removes a campsite', () => assertSucceeds(deleteDoc(doc(admin, 'campsites/c2')))],
  ['admin removes an owner lottery', () => assertSucceeds(deleteDoc(doc(admin, 'lotteries/L5')))],

  // US 01.13.01 and 01.13.02: what should be blocked. R1 stays as it was set up.
  ['nobody signed in cannot rate', () => assertFails(forge(null, 'e1', 'R1', { ratings: [5, 1, 5, 4] }, { rating: 4 }))],
  ['cannot change ratings without a review', () => assertFails(write('e1', ['campsites/R1', { ratings: [5, 1, 5, 4] }, true]))],
  ['cannot save a rating only on the review', () => assertFails(setDoc(doc(e1, 'campsites/R1/reviews/e1'), { campsiteId: 'R1', authorId: 'e1', rating: 4, comment: '' }))],
  ['cannot save a comment only on the review', () => assertFails(setDoc(doc(e1, 'campsites/R3/reviews/e1'), { campsiteId: 'R3', authorId: 'e1', rating: 0, comment: 'x' }))],
  ['cannot claim someone else\'s rating to remove it later', () => assertFails(updateDoc(doc(e2, 'campsites/R1/reviews/e2'), { rating: 1 }))],
  ['cannot claim someone else\'s comment to remove it later', () => assertFails(updateDoc(doc(e2, 'campsites/R1/reviews/e2'), { comment: 'Noisy' }))],
  ['cannot add two ratings at once', () => assertFails(forge('e1', 'e1', 'R1', { ratings: [5, 1, 5, 4, 4] }, { rating: 4 }))],
  ['cannot add a different rating from the review', () => assertFails(forge('e1', 'e1', 'R1', { ratings: [5, 1, 5, 5] }, { rating: 1 }))],
  ['cannot remove someone else\'s rating while rating', () => assertFails(forge('e1', 'e1', 'R1', { ratings: [5, 5, 4] }, { rating: 4 }))],
  ['cannot change someone else\'s rating while re-rating', () => assertFails(forge('e2', 'e2', 'R1', { ratings: [5, 5, 2] }, { rating: 2, comment: 'Nice' }))],
  ['cannot remove every matching rating while re-rating', () => assertFails(forge('e2', 'e2', 'R1', { ratings: [1, 2] }, { rating: 2, comment: 'Nice' }))],
  ['cannot rate 6', () => assertFails(rate('e1', 'e1', 'R1', 6))],
  ['cannot rate 0', () => assertFails(rate('e1', 'e1', 'R1', 0))],
  ['cannot rate 4.5', () => assertFails(rate('e1', 'e1', 'R1', 4.5))],
  ['cannot rate as someone else', () => assertFails(rate('e1', 'e3', 'R1', 5))],
  ['cannot pretend to be another author', () => assertFails(forge('e1', 'e1', 'R1', { ratings: [5, 1, 5, 4] }, { rating: 4, authorId: 'e3' }))],
  ['cannot put another campsite on a review', () => assertFails(forge('e1', 'e1', 'R1', { ratings: [5, 1, 5, 4] }, { rating: 4, campsiteId: 'R2' }))],
  ['cannot rename the campsite while rating', () => assertFails(forge('e1', 'e1', 'R1', { ratings: [5, 1, 5, 4], name: 'Mine' }, { rating: 4 }))],
  ['cannot take over the campsite while rating', () => assertFails(forge('e1', 'e1', 'R1', { ratings: [5, 1, 5, 4], ownerId: 'e1' }, { rating: 4 }))],
  ['cannot remove someone else\'s comment while commenting', () => assertFails(runTransaction(e2, async (tx) => {
    tx.update(doc(e2, 'campsites/R1'), { reviews: ['Nice', 'Mine'] });
    tx.update(doc(e2, 'campsites/R1/reviews/e2'), { comment: 'Mine' });
  }))],
  ['cannot post a comment that is not text', () => assertFails(comment('e2', 'e2', 'R1', 5))],
  ['entrant cannot delete a review', () => assertFails(deleteDoc(doc(e2, 'campsites/R1/reviews/e2')))],
  ['the blocked changes changed nothing', () => campsiteIs('R1', { ratings: [5, 1, 5], reviews: ['Nice', 'Noisy'], name: 'Rated', ownerId: 'owner1' })],

  // US 01.13.01 and 01.13.02: what the app does. These run in order.
  ['entrant rates someone else\'s campsite', () => assertSucceeds(rate('e1', 'e1', 'R1', 4))],
  ['entrant adds a comment', () => assertSucceeds(comment('e1', 'e1', 'R1', 'Great'))],
  ['the rating and comment were added', () => campsiteIs('R1', { ratings: [5, 1, 5, 4], reviews: ['Nice', 'Noisy', 'Great'] })],
  ['entrant changes their rating', () => assertSucceeds(rate('e1', 'e1', 'R1', 2))],
  ['entrant changes their comment', () => assertSucceeds(comment('e1', 'e1', 'R1', 'Okay'))],
  ['the old ones were replaced', () => campsiteIs('R1', { ratings: [5, 1, 5, 2], reviews: ['Nice', 'Noisy', 'Okay'] })],
  ['entrant submits the same review again', async () => {
    await assertSucceeds(rate('e1', 'e1', 'R1', 2));
    await assertSucceeds(comment('e1', 'e1', 'R1', 'Okay'));
  }],
  ['only one of two matching ratings is replaced', async () => {
    await assertSucceeds(rate('e2', 'e2', 'R1', 3));
    await campsiteIs('R1', { ratings: [1, 5, 2, 3] });
  }],
  ['the same rating can move to the end of the list', async () => {
    await assertSucceeds(rate('e1', 'e1', 'R1', 2));
    await campsiteIs('R1', { ratings: [1, 5, 3, 2] });
  }],
  ['entrant rates a campsite with no ratings yet', async () => {
    await assertSucceeds(rate('e1', 'e1', 'R3', 5));
    await assertSucceeds(comment('e1', 'e1', 'R3', 'First'));
    await campsiteIs('R3', { ratings: [5], reviews: ['First'] });
  }],
  ['entrant whose rating is missing from the campsite can still comment and re-rate', async () => {
    await assertSucceeds(comment('e2', 'e2', 'R2', 'Still here'));
    await assertSucceeds(rate('e2', 'e2', 'R2', 5));
    await campsiteIs('R2', { ratings: [3, 5], reviews: ['Still here'] });
  }],
  ['owner can rate their own campsite', () => assertSucceeds(rate('owner1', 'owner1', 'R1', 5))],

  // US 03.09.01 and 03.10.01
  ['entrant cannot moderate', () => assertFails(moderate('e2', 'e1', 'R1', 'rating', 'ratings', 0))],
  ['admin removes a rating and a comment', async () => {
    await assertSucceeds(moderate('admin1', 'e1', 'R1', 'rating', 'ratings', 0));
    await assertSucceeds(moderate('admin1', 'e1', 'R1', 'comment', 'reviews', ''));
    await campsiteIs('R1', { ratings: [1, 5, 3, 5], reviews: ['Nice', 'Noisy'] });
  }],
  ['cannot add a 0 rating after an admin removed theirs', () => assertFails(write('e1', ['campsites/R1', { ratings: [1, 5, 3, 5, 0] }, true]))],
  ['cannot add a blank comment after an admin removed theirs', () => assertFails(updateDoc(doc(e1, 'campsites/R1'), { reviews: ['Nice', 'Noisy', ''] }))],
  ['entrant can review again after an admin removed theirs', async () => {
    await assertSucceeds(rate('e1', 'e1', 'R1', 4));
    await assertSucceeds(comment('e1', 'e1', 'R1', 'Polite now'));
    await campsiteIs('R1', { ratings: [1, 5, 3, 5, 4], reviews: ['Nice', 'Noisy', 'Polite now'] });
  }],
];

let failed = 0;
for (const [name, run] of checks) {
  try { await run(); console.log('PASS', name); }
  catch (e) { failed++; console.log('FAIL', name, '-', e.message.split('\n')[0]); }
}
console.log(`\n${checks.length - failed}/${checks.length} passed`);
await env.cleanup();
process.exit(failed ? 1 : 0);
