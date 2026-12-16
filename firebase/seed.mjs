import { readFile } from 'node:fs/promises';
import { initializeApp, applicationDefault } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';

const projectId = process.argv[2];
if (!projectId) throw new Error('Usage: node seed.mjs <project-id>');
const emulator = Boolean(process.env.FIRESTORE_EMULATOR_HOST);
if (!emulator && process.env.CONFIRM_LIVE_SEED !== projectId) {
  throw new Error('Set CONFIRM_LIVE_SEED to the exact project ID to seed live data.');
}
initializeApp(emulator ? { projectId } : { projectId, credential: applicationDefault() });
const db = getFirestore();
const data = JSON.parse(await readFile(new URL('./sample-data.json', import.meta.url), 'utf8'));
for (const [collection, docs] of Object.entries(data)) {
  for (const [id, value] of Object.entries(docs)) {
    const ref = db.collection(collection).doc(id);
    await db.runTransaction(async transaction => {
      if (!(await transaction.get(ref)).exists) transaction.create(ref, value);
    });
  }
}
console.log('Sample categories/equipment seeded; existing documents preserved.');
