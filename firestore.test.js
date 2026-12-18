const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_citizen_1";
const BOB_UID = "bob_citizen_2";
const ADMIN_UID = "admin_gp_1";
const ADMIN_EMAIL = "jeevitha.kmys1312@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validComplaint(uid, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    userId: uid,
    registrationId: "GC-2026-482910",
    fullName: "Ravi Kumar",
    mobileNumber: "9876543210",
    village: "Hebbale",
    gramPanchayat: "Hebbale GP",
    district: "Kodagu",
    taluk: "Somwarpet",
    category: "Water Supply",
    description: "Drinking water pipe leakage near main school road for three days.",
    status: "Submitted",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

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

test("Unauthenticated user cannot read or create complaints", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("complaints").get());
  await assertFails(unauthDb.collection("complaints").doc("cmp_1").set(validComplaint(ALICE_UID)));
});

test("Citizen can register a valid complaint and query own complaints", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("complaints").doc("cmp_alice_1").set(validComplaint(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("complaints").where("userId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb
      .collection("complaints")
      .where("userId", "==", ALICE_UID)
      .where("registrationId", "==", "GC-2026-482910")
      .where("mobileNumber", "==", "9876543210")
      .get()
  );
  // Unfiltered query must fail for non-admin citizen
  await assertFails(aliceDb.collection("complaints").get());
});

test("Rejects invalid mobile, future timestamps, @DocumentId id key, or spoofed userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("complaints").doc("cmp_bad_mobile").set(
      validComplaint(ALICE_UID, { mobileNumber: "12345" })
    )
  );
  await assertFails(
    aliceDb.collection("complaints").doc("cmp_bad_id_key").set(
      validComplaint(ALICE_UID, { id: "cmp_bad_id_key" })
    )
  );
  await assertFails(
    aliceDb.collection("complaints").doc("cmp_spoof_uid").set(
      validComplaint(BOB_UID)
    )
  );
  await assertFails(
    aliceDb.collection("complaints").doc("cmp_bad_status").set(
      validComplaint(ALICE_UID, { status: "Resolved" })
    )
  );
  await assertFails(
    aliceDb.collection("complaints").doc("cmp_future_ts").set(
      validComplaint(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );
});

test("Citizen cannot read or update another citizen's complaint or escalate status", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("complaints").doc("cmp_bob_1").set(validComplaint(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("complaints").doc("cmp_bob_1").get());
  await assertFails(
    aliceDb.collection("complaints").doc("cmp_bob_1").update({
      status: "Resolved",
      adminRemarks: "Fake approval",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Verified admin can list all complaints and update status/remarks; unverified email fails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("complaints").doc("cmp_1").set(validComplaint(ALICE_UID));
  });

  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofedAdminDb.collection("complaints").get());

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  await assertSucceeds(adminDb.collection("complaints").get());
  await assertSucceeds(
    adminDb.collection("complaints").doc("cmp_1").update({
      status: "In Progress",
      adminRemarks: "Junior engineer dispatched for inspection.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Shadow update on disallowed field must fail
  await assertFails(
    adminDb.collection("complaints").doc("cmp_1").update({
      mobileNumber: "0000000000",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
