const { initializeTestEnvironment, assertFails, assertSucceeds } = require('@firebase/rules-unit-testing');
const { describe, it, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');

const PROJECT_ID = 'gen-lang-client-0821643761';
const DATABASE_ID = 'ai-studio-android-joghd-de5c8c72-a3a7-470f-a6ae-4e033dd21875';

describe('Joghd Firestore Security Rules', () => {
  let testEnv;

  before(async () => {
    const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085').split(':');
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host,
        port: parseInt(portStr, 10),
        rules: fs.readFileSync('firestore.rules', 'utf8'),
      },
    });
  });

  after(async () => {
    if (testEnv) await testEnv.cleanup();
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  function dbFor(uid) {
    return uid
      ? testEnv.authenticatedContext(uid).firestore(DATABASE_ID)
      : testEnv.unauthenticatedContext().firestore(DATABASE_ID);
  }

  function nowTimestamp() {
    return new Date(Date.now() - 1000);
  }

  function futureTimestamp() {
    return new Date(Date.now() + 60 * 60 * 1000);
  }

  function validProfile(uid) {
    const now = nowTimestamp();
    return {
      userId: uid,
      name: 'علی رضایی',
      email: 'ali@example.com',
      avatarId: 2,
      card: '',
      monthlyBudget: 15000000,
      pushEnabled: true,
      activeMonth: '1405-09',
      dismissedReminderIds: [],
      createdAt: now,
      updatedAt: now,
    };
  }

  function validGroup(ownerId, inviteCode = 'JGH4K9') {
    const now = nowTimestamp();
    return {
      name: 'خانه ما',
      emoji: '🏡',
      tone: 'purple',
      description: 'دخل‌وخرج مشترک خانه',
      ownerId,
      inviteCode,
      memberUids: [ownerId],
      memberNames: { [ownerId]: 'علی' },
      memberAvatars: { [ownerId]: 1 },
      latestMonthKey: '1405-09',
      latestIncomeTotal: 0,
      latestExpenseTotal: 0,
      createdAt: now,
      updatedAt: now,
    };
  }

  function validInvite(groupId, ownerId) {
    return {
      groupId,
      groupName: 'خانه ما',
      emoji: '🏡',
      ownerId,
      createdAt: nowTimestamp(),
    };
  }

  it('denies unauthenticated access to all collections', async () => {
    const unauth = dbFor(null);
    await assertFails(unauth.collection('users').doc('alice').get());
    await assertFails(unauth.collection('groups').doc('grp_1').get());
    await assertFails(unauth.collection('groupInvites').doc('JGH4K9').get());
    await assertFails(unauth.collection('groups').doc('grp_1').collection('months').doc('1405-09').get());
  });

  it('isolates personal user workspace strictly to owner and validates schema', async () => {
    const alice = dbFor('alice');
    const bob = dbFor('bob');
    const now = nowTimestamp();

    // Owner creates profile, category, expense, activity
    await assertSucceeds(alice.collection('users').doc('alice').set(validProfile('alice')));

    await assertSucceeds(
      alice.collection('users').doc('alice').collection('categories').doc('cat_1').set({
        ownerId: 'alice',
        name: 'خرید و خوراک',
        emoji: '🛒',
        tone: 'emerald',
        monthlyBudget: 4000000,
        createdAt: now,
        updatedAt: now,
      })
    );

    await assertSucceeds(
      alice.collection('users').doc('alice').collection('expenses').doc('exp_1').set({
        ownerId: 'alice',
        categoryId: 'cat_1',
        monthKey: '1405-09',
        title: 'خرید میوه',
        amount: 350000,
        paymentMethod: 'card',
        expenseType: 'regular',
        dayOfMonth: 12,
        groupId: 'grp_home',
        sharedExpenseId: 'gexp_123456',
        createdAt: now,
        updatedAt: now,
      })
    );

    await assertSucceeds(
      alice.collection('users').doc('alice').collection('expenses').doc('exp_1').update({
        amount: 420000,
        groupId: 'grp_travel',
        sharedExpenseId: 'gexp_123456',
        updatedAt: nowTimestamp(),
      })
    );

    await assertSucceeds(
      alice.collection('users').doc('alice').collection('activities').doc('act_1').set({
        ownerId: 'alice',
        icon: 'expense',
        summary: 'هزینه خرید میوه ثبت شد',
        detail: 'خرید و خوراک',
        financialLabel: '− ۳۵۰٬۰۰۰ تومان',
        status: 'debt',
        categoryId: 'cat_1',
        expenseId: 'exp_1',
        monthKey: '1405-09',
        createdAt: now,
      })
    );

    // Owner can read own data
    await assertSucceeds(alice.collection('users').doc('alice').get());
    await assertSucceeds(alice.collection('users').doc('alice').collection('expenses').get());

    // Bob cannot read or write Alice's workspace
    await assertFails(bob.collection('users').doc('alice').get());
    await assertFails(bob.collection('users').get());
    await assertFails(bob.collection('users').doc('alice').collection('expenses').get());
    await assertFails(
      bob.collection('users').doc('alice').collection('expenses').doc('exp_2').set({
        ownerId: 'alice',
        categoryId: 'cat_1',
        monthKey: '1405-09',
        title: 'تست',
        amount: 10000,
        paymentMethod: 'card',
        expenseType: 'regular',
        dayOfMonth: 1,
        createdAt: now,
        updatedAt: now,
      })
    );

    // Rejects future timestamps, non-positive amounts, immutable createdAt change, extra fields
    await assertFails(
      alice.collection('users').doc('alice').collection('expenses').doc('exp_future').set({
        ownerId: 'alice',
        categoryId: 'cat_1',
        monthKey: '1405-09',
        title: 'آینده',
        amount: 50000,
        paymentMethod: 'card',
        expenseType: 'regular',
        dayOfMonth: 1,
        createdAt: futureTimestamp(),
        updatedAt: futureTimestamp(),
      })
    );

    await assertFails(
      alice.collection('users').doc('alice').collection('expenses').doc('exp_zero').set({
        ownerId: 'alice',
        categoryId: 'cat_1',
        monthKey: '1405-09',
        title: 'صفر',
        amount: 0,
        paymentMethod: 'card',
        expenseType: 'regular',
        dayOfMonth: 1,
        createdAt: now,
        updatedAt: now,
      })
    );

    await assertFails(
      alice.collection('users').doc('alice').update({
        createdAt: new Date(Date.now() - 100000),
        updatedAt: nowTimestamp(),
      })
    );

    await assertFails(
      alice.collection('users').doc('alice').update({
        unexpectedField: 'hack',
        updatedAt: nowTimestamp(),
      })
    );

    // Scheduled reminders: owner can create monthly and specific-date reminders
    await assertSucceeds(
      alice.collection('users').doc('alice').collection('reminders').doc('rem_1').set({
        ownerId: 'alice',
        title: 'اجاره خانه',
        amount: 12000000,
        categoryId: 'cat_1',
        scheduleType: 'monthly',
        dayOfMonth: 5,
        hour: 9,
        minute: 30,
        enabled: true,
        note: 'واریز به صاحب‌خانه',
        createdAt: now,
        updatedAt: now,
      })
    );

    await assertSucceeds(
      alice.collection('users').doc('alice').collection('reminders').doc('rem_2').set({
        ownerId: 'alice',
        title: 'بیمه شخص ثالث',
        amount: 4500000,
        scheduleType: 'specific_date',
        dayOfMonth: 20,
        specificDate: '1405-10-20',
        hour: 10,
        minute: 0,
        enabled: true,
        createdAt: now,
        updatedAt: now,
      })
    );

    await assertSucceeds(
      alice.collection('users').doc('alice').collection('reminders').doc('rem_1').update({
        lastPaidMonth: '1405-09',
        updatedAt: nowTimestamp(),
      })
    );

    // Rejects invalid reminder payloads (missing specificDate, bad hour, bob access)
    await assertFails(
      alice.collection('users').doc('alice').collection('reminders').doc('rem_bad_date').set({
        ownerId: 'alice',
        title: 'تاریخ ناقص',
        amount: 100000,
        scheduleType: 'specific_date',
        dayOfMonth: 10,
        hour: 9,
        minute: 0,
        enabled: true,
        createdAt: now,
        updatedAt: now,
      })
    );

    await assertFails(
      alice.collection('users').doc('alice').collection('reminders').doc('rem_bad_hour').set({
        ownerId: 'alice',
        title: 'ساعت اشتباه',
        amount: 100000,
        scheduleType: 'monthly',
        dayOfMonth: 10,
        hour: 25,
        minute: 0,
        enabled: true,
        createdAt: now,
        updatedAt: now,
      })
    );

    await assertFails(bob.collection('users').doc('alice').collection('reminders').get());
    await assertFails(bob.collection('users').doc('alice').collection('reminders').doc('rem_1').delete());
    await assertSucceeds(alice.collection('users').doc('alice').collection('reminders').doc('rem_2').delete());
  });

  it('supports shared group creation, invite link lookup/join, shared income & expenses, and blocks unauthorized access', async () => {
    const alice = dbFor('alice');
    const bob = dbFor('bob');
    const charlie = dbFor('charlie');

    // Alice creates group + invite doc
    await assertSucceeds(alice.collection('groups').doc('grp_home').set(validGroup('alice', 'JGH4K9')));
    await assertSucceeds(alice.collection('groupInvites').doc('JGH4K9').set(validInvite('grp_home', 'alice')));

    // Alice can query her own groups with array-contains filter
    await assertSucceeds(alice.collection('groups').where('memberUids', 'array-contains', 'alice').get());

    // Unfiltered list on groups or groupInvites is strictly denied
    await assertFails(alice.collection('groups').get());
    await assertFails(bob.collection('groupInvites').get());

    // Bob cannot read group before joining
    await assertFails(bob.collection('groups').doc('grp_home').get());
    await assertFails(
      bob.collection('groups').doc('grp_home').collection('months').doc('1405-09').get()
    );

    // Bob CAN lookup specific invite code
    await assertSucceeds(bob.collection('groupInvites').doc('JGH4K9').get());

    // Bob CANNOT hijack group (e.g. changing ownerId or dropping Alice) during join
    await assertFails(
      bob.collection('groups').doc('grp_home').update({
        ownerId: 'bob',
        memberUids: ['alice', 'bob'],
        'memberNames.bob': 'سارا',
        'memberAvatars.bob': 3,
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(
      bob.collection('groups').doc('grp_home').update({
        memberUids: ['bob'],
        'memberNames.bob': 'سارا',
        'memberAvatars.bob': 3,
        updatedAt: nowTimestamp(),
      })
    );

    // Bob joins cleanly via verified invite update
    await assertSucceeds(
      bob.collection('groups').doc('grp_home').update({
        memberUids: ['alice', 'bob'],
        'memberNames.bob': 'سارا',
        'memberAvatars.bob': 3,
        updatedAt: nowTimestamp(),
      })
    );

    // Bob can now read the group and query his groups
    await assertSucceeds(bob.collection('groups').doc('grp_home').get());
    await assertSucceeds(bob.collection('groups').where('memberUids', 'array-contains', 'bob').get());

    // Bob creates monthly ledger with shared income and updates group summary totals
    await assertSucceeds(
      bob.collection('groups').doc('grp_home').collection('months').doc('1405-09').set({
        groupId: 'grp_home',
        monthKey: '1405-09',
        incomes: {
          inc_1: {
            title: 'حقوق سارا',
            amount: 25000000,
            addedByUid: 'bob',
            addedByName: 'سارا',
            dayOfMonth: 1,
            createdAtMillis: Date.now(),
          },
        },
        expenses: {},
        updatedAt: nowTimestamp(),
      })
    );

    await assertSucceeds(
      bob.collection('groups').doc('grp_home').update({
        latestMonthKey: '1405-09',
        latestIncomeTotal: 25000000,
        latestExpenseTotal: 0,
        updatedAt: nowTimestamp(),
      })
    );

    // Alice immediately reads Bob's shared income and adds a shared expense
    await assertSucceeds(
      alice.collection('groups').doc('grp_home').collection('months').doc('1405-09').get()
    );
    await assertSucceeds(
      alice.collection('groups').doc('grp_home').collection('months').doc('1405-09').update({
        expenses: {
          gexp_1: {
            title: 'اجاره خانه',
            amount: 12000000,
            categoryEmoji: '🏠',
            categoryLabel: 'خانه و اجاره',
            paidByUid: 'alice',
            paidByName: 'علی',
            paymentMethod: 'card',
            dayOfMonth: 2,
            createdAtMillis: Date.now(),
          },
        },
        updatedAt: nowTimestamp(),
      })
    );

    // Charlie (non-member) is blocked from group & monthly ledger
    await assertFails(charlie.collection('groups').doc('grp_home').get());
    await assertFails(
      charlie.collection('groups').doc('grp_home').collection('months').doc('1405-09').get()
    );
    await assertFails(
      charlie.collection('groups').doc('grp_home').collection('months').doc('1405-09').update({
        expenses: {},
        updatedAt: nowTimestamp(),
      })
    );

    // Non-owner Bob cannot rename or delete group
    await assertFails(
      bob.collection('groups').doc('grp_home').update({
        name: 'نام هک‌شده',
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(bob.collection('groups').doc('grp_home').delete());

    // Bob can voluntarily leave the group
    await assertSucceeds(
      bob.collection('groups').doc('grp_home').update({
        memberUids: ['alice'],
        memberNames: { alice: 'علی' },
        memberAvatars: { alice: 1 },
        updatedAt: nowTimestamp(),
      })
    );

    // After leaving, Bob can no longer access group ledger
    await assertFails(
      bob.collection('groups').doc('grp_home').collection('months').doc('1405-09').get()
    );

    // Owner Alice can rename and delete group + invite + ledger
    await assertSucceeds(
      alice.collection('groups').doc('grp_home').update({
        name: 'خانه جدید ما',
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(
      alice.collection('groups').doc('grp_home').collection('months').doc('1405-09').delete()
    );
    await assertSucceeds(alice.collection('groupInvites').doc('JGH4K9').delete());
    await assertSucceeds(alice.collection('groups').doc('grp_home').delete());
  });

  it('enforces group monthlyBudget cap and owner-only ownership transfer to existing members', async () => {
    const alice = dbFor('alice');
    const bob = dbFor('bob');
    const charlie = dbFor('charlie');

    // Alice creates group with initial monthlyBudget cap
    await assertSucceeds(
      alice.collection('groups').doc('grp_cap').set({
        ...validGroup('alice', 'CAP999'),
        monthlyBudget: 20000000,
      })
    );
    await assertSucceeds(alice.collection('groupInvites').doc('CAP999').set(validInvite('grp_cap', 'alice')));

    // Bob joins group
    await assertSucceeds(
      bob.collection('groups').doc('grp_cap').update({
        memberUids: ['alice', 'bob'],
        'memberNames.bob': 'سارا',
        'memberAvatars.bob': 4,
        updatedAt: nowTimestamp(),
      })
    );

    // Owner Alice can update monthlyBudget; non-owner Bob cannot; negative budget is rejected
    await assertSucceeds(
      alice.collection('groups').doc('grp_cap').update({
        monthlyBudget: 25000000,
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(
      bob.collection('groups').doc('grp_cap').update({
        monthlyBudget: 99999999,
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(
      alice.collection('groups').doc('grp_cap').update({
        monthlyBudget: -100,
        updatedAt: nowTimestamp(),
      })
    );

    // Non-owner Bob cannot transfer ownership to himself
    await assertFails(
      bob.collection('groups').doc('grp_cap').update({
        ownerId: 'bob',
        updatedAt: nowTimestamp(),
      })
    );

    // Owner Alice cannot transfer ownership to non-member Charlie
    await assertFails(
      alice.collection('groups').doc('grp_cap').update({
        ownerId: 'charlie',
        updatedAt: nowTimestamp(),
      })
    );

    // Owner Alice transfers group & invite ownership to existing member Bob
    await assertSucceeds(
      alice.collection('groups').doc('grp_cap').update({
        ownerId: 'bob',
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(
      alice.collection('groupInvites').doc('CAP999').update({
        ownerId: 'bob',
      })
    );

    // Former owner Alice can no longer rename, change monthlyBudget, or delete the group
    await assertFails(
      alice.collection('groups').doc('grp_cap').update({
        monthlyBudget: 5000000,
        updatedAt: nowTimestamp(),
      })
    );
    await assertFails(alice.collection('groups').doc('grp_cap').delete());

    // Former owner Alice CAN now voluntarily leave the group
    await assertSucceeds(
      alice.collection('groups').doc('grp_cap').update({
        memberUids: ['bob'],
        memberNames: { bob: 'سارا' },
        memberAvatars: { bob: 4 },
        updatedAt: nowTimestamp(),
      })
    );

    // New owner Bob CAN update group info/budget and delete group & invite
    await assertSucceeds(
      bob.collection('groups').doc('grp_cap').update({
        name: 'گروه سارا',
        monthlyBudget: 18000000,
        updatedAt: nowTimestamp(),
      })
    );
    await assertSucceeds(bob.collection('groupInvites').doc('CAP999').delete());
    await assertSucceeds(bob.collection('groups').doc('grp_cap').delete());
  });
});

