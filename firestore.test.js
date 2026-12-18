const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_ALICE = "alice_cust_1";
const CUSTOMER_BOB = "bob_cust_2";
const ADMIN_LORETO = "admin_loreto_1";
const ADMIN_BUNAWAN = "admin_bunawan_1";
const OWNER_UID = "owner_zach_1";
const OWNER_EMAIL = "zachkerytian@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastTs() {
  return new Date(Date.now() - 2000);
}

async function seedRoles() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ADMIN_LORETO).set({
      uid: ADMIN_LORETO,
      fullName: "Loreto Admin",
      email: "loreto@lifetimecafe.ph",
      phone: "09170000001",
      role: "branch_admin",
      branchId: "loreto",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("users").doc(ADMIN_BUNAWAN).set({
      uid: ADMIN_BUNAWAN,
      fullName: "Bunawan Admin",
      email: "bunawan@lifetimecafe.ph",
      phone: "09170000002",
      role: "branch_admin",
      branchId: "bunawan",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("users").doc(OWNER_UID).set({
      uid: OWNER_UID,
      fullName: "Owner",
      email: OWNER_EMAIL,
      phone: "09170000000",
      role: "super_admin",
      branchId: "",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });
}

function validBookingPayload(uid, branchId, branchName, eventEpochMillis) {
  return {
    bookingReference: "LC-BUN-123456",
    customerId: uid,
    customerName: "Alice Santos",
    contactNumber: "+639171234567",
    email: "alice@example.com",
    branchId,
    branchName,
    packageId: `seed_${branchId}_intimate_brew`,
    packageName: `${branchName} Intimate Celebration`,
    eventType: "Birthday",
    eventDate: "2026-12-28",
    eventTime: "03:00 PM",
    eventEpochMillis,
    guestCount: 20,
    selectedAddOns: [],
    totalAmount: 6500,
    requiredDownpayment: 500,
    downpaymentPaid: 0,
    remainingBalance: 6500,
    paymentStatus: "unpaid",
    bookingStatus: "Pending Payment",
    specialRequests: "Warm gold centerpiece",
    modificationDeadlineMillis: eventEpochMillis - 172800000,
    lockId: `${branchId}_2026-12-28_0300_pm`,
    createdAt: pastTs(),
    updatedAt: pastTs(),
  };
}

test("Unauthenticated users are denied reads and writes across collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("branches").get());
  await assertFails(unauth.collection("packages").get());
  await assertFails(unauth.collection("bookings").get());
  await assertFails(unauth.collection("payments").get());
});

test("Role escalation guard: customer cannot self-assign admin or owner role", async () => {
  const alice = testEnv.authenticatedContext(CUSTOMER_ALICE, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  await assertFails(
    alice.collection("users").doc(CUSTOMER_ALICE).set({
      uid: CUSTOMER_ALICE,
      fullName: "Alice",
      email: "alice@example.com",
      phone: "",
      role: "branch_admin",
      branchId: "loreto",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(CUSTOMER_ALICE).set({
      uid: CUSTOMER_ALICE,
      fullName: "Alice",
      email: "alice@example.com",
      phone: "",
      role: "customer",
      branchId: "",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Customer cannot escalate own role on update
  await assertFails(
    alice.collection("users").doc(CUSTOMER_ALICE).update({
      role: "super_admin",
      updatedAt: pastTs(),
    })
  );
});

test("Customer booking create enforces Pending Payment & 0 paid downpayment; rejects self-confirmation", async () => {
  const alice = testEnv.authenticatedContext(CUSTOMER_ALICE).firestore();
  const future72h = Date.now() + 72 * 3600 * 1000;

  // Attempt to create pre-confirmed booking -> MUST FAIL
  const badPayload = validBookingPayload(CUSTOMER_ALICE, "bunawan", "Bunawan", future72h);
  badPayload.bookingStatus = "Confirmed";
  badPayload.downpaymentPaid = 500;
  badPayload.paymentStatus = "verified";
  await assertFails(alice.collection("bookings").doc("bk_bad").set(badPayload));

  // Valid Pending Payment booking -> MUST SUCCEED
  const goodPayload = validBookingPayload(CUSTOMER_ALICE, "bunawan", "Bunawan", future72h);
  await assertSucceeds(alice.collection("bookings").doc("bk_good").set(goodPayload));
});

test("48-Hour Booking Modification Policy enforced by Firestore rules", async () => {
  const alice = testEnv.authenticatedContext(CUSTOMER_ALICE).firestore();
  const future72h = Date.now() + 72 * 3600 * 1000;
  const future24h = Date.now() + 24 * 3600 * 1000;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("bookings").doc("bk_editable").set(
      validBookingPayload(CUSTOMER_ALICE, "loreto", "Loreto", future72h)
    );
    await db.collection("bookings").doc("bk_locked").set(
      validBookingPayload(CUSTOMER_ALICE, "loreto", "Loreto", future24h)
    );
  });

  // > 48h away: edit allowed
  const newEpoch = Date.now() + 96 * 3600 * 1000;
  await assertSucceeds(
    alice.collection("bookings").doc("bk_editable").update({
      guestCount: 25,
      totalAmount: 7900,
      remainingBalance: 7900,
      eventEpochMillis: newEpoch,
      modificationDeadlineMillis: newEpoch - 172800000,
      updatedAt: pastTs(),
    })
  );

  // < 48h away: edit REJECTED by server rules
  await assertFails(
    alice.collection("bookings").doc("bk_locked").update({
      guestCount: 30,
      totalAmount: 9000,
      remainingBalance: 9000,
      updatedAt: pastTs(),
    })
  );
});

test("Branch Admin isolation: Loreto admin cannot view or verify Bunawan bookings/payments; Bunawan admin & Owner can", async () => {
  await seedRoles();
  const future72h = Date.now() + 72 * 3600 * 1000;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("bookings").doc("bk_bunawan_1").set({
      ...validBookingPayload(CUSTOMER_ALICE, "bunawan", "Bunawan", future72h),
      paymentStatus: "pending_verification",
      bookingStatus: "Payment Verification",
    });
    await db.collection("payments").doc("pay_bunawan_1").set({
      bookingId: "bk_bunawan_1",
      bookingReference: "LC-BUN-123456",
      customerId: CUSTOMER_ALICE,
      customerName: "Alice Santos",
      branchId: "bunawan",
      branchName: "Bunawan",
      amount: 500,
      paymentMethod: "GCash",
      receiptImageData: "",
      transactionReference: "GC-998877",
      paymentStatus: "pending_verification",
      rejectionReason: "",
      verifiedBy: "",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const loretoAdmin = testEnv.authenticatedContext(ADMIN_LORETO).firestore();
  const bunawanAdmin = testEnv.authenticatedContext(ADMIN_BUNAWAN).firestore();
  const owner = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const alice = testEnv.authenticatedContext(CUSTOMER_ALICE).firestore();

  // Loreto admin CANNOT read or list Bunawan booking or payment
  await assertFails(loretoAdmin.collection("bookings").doc("bk_bunawan_1").get());
  await assertFails(loretoAdmin.collection("bookings").where("branchId", "==", "bunawan").get());
  await assertFails(loretoAdmin.collection("payments").doc("pay_bunawan_1").get());

  // Customer CANNOT self-verify payment or alter payment record
  await assertFails(
    alice.collection("payments").doc("pay_bunawan_1").update({
      paymentStatus: "verified",
      verifiedBy: CUSTOMER_ALICE,
      updatedAt: pastTs(),
    })
  );

  // Bunawan admin CAN list Bunawan bookings & verify Bunawan payment
  await assertSucceeds(bunawanAdmin.collection("bookings").where("branchId", "==", "bunawan").get());
  await assertSucceeds(
    bunawanAdmin.collection("payments").doc("pay_bunawan_1").update({
      paymentStatus: "verified",
      verifiedBy: ADMIN_BUNAWAN,
      verifiedAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    bunawanAdmin.collection("bookings").doc("bk_bunawan_1").update({
      downpaymentPaid: 500,
      remainingBalance: 6000,
      paymentStatus: "verified",
      bookingStatus: "Confirmed",
      updatedAt: pastTs(),
    })
  );

  // Owner / Management CAN list all bookings across all branches
  await assertSucceeds(owner.collection("bookings").get());
  await assertSucceeds(owner.collection("payments").get());

  // Customer query alignment: scoped works, unscoped fails
  await assertSucceeds(alice.collection("bookings").where("customerId", "==", CUSTOMER_ALICE).get());
  await assertFails(alice.collection("bookings").get());
});
