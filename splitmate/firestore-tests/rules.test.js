import { test, before, after } from 'node:test';
import { readFileSync } from 'node:fs';
import { initializeTestEnvironment, assertFails } from '@firebase/rules-unit-testing';
import { doc, getDoc, setDoc } from 'firebase/firestore';
import { ref, uploadString } from 'firebase/storage';

let env;
before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-splitmate',
    firestore: { rules: readFileSync('firestore.rules', 'utf8') },
    storage: { rules: readFileSync('storage.rules', 'utf8') },
  });
});
after(() => env?.cleanup());

const paths = ['users/u1', 'groups/g1', 'groups/g1/members/m1', 'groups/g1/expenses/e1',
  'groups/g1/balances/m1_AED', 'groups/g1/settlements/s1', 'groups/g1/auditLogs/a1',
  'invitations/h1', 'idempotencyKeys/u1_k1'];

for (const who of ['anonymous', 'signed-in']) {
  test(`${who} clients cannot read or write Firestore`, async () => {
    const ctx = who === 'anonymous' ? env.unauthenticatedContext() : env.authenticatedContext('u1');
    for (const p of paths) {
      await assertFails(getDoc(doc(ctx.firestore(), p)));
      await assertFails(setDoc(doc(ctx.firestore(), p), { x: 1 }));
    }
  });
}

test('clients cannot upload to Storage', async () => {
  const storage = env.authenticatedContext('u1').storage();
  await assertFails(uploadString(ref(storage, 'receipts/g1/a.txt'), 'x'));
});
