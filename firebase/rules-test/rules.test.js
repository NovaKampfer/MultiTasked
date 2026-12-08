// Firestore rules tests. Each case mirrors a call in FirebaseDataSource.kt.
// Run from this folder: npm install && npm test   (needs the Firebase CLI + Java)
import { readFileSync } from "node:fs";
import { after, before, beforeEach, describe, test } from "node:test";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import {
  arrayRemove,
  arrayUnion,
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  increment,
  query,
  setDoc,
  updateDoc,
  where,
} from "firebase/firestore";

const [host, port] = (process.env.FIRESTORE_EMULATOR_HOST ?? "127.0.0.1:8080").split(":");

let env;
const db = (uid) => env.authenticatedContext(uid).firestore();
const anon = () => env.unauthenticatedContext().firestore();

const board = (id, owner, members = [owner]) => ({
  id,
  name: "Groceries",
  description: "weekly",
  ownerId: owner,
  memberIds: members,
  type: "GROCERY",
  taskCount: 0,
});

const task = (id, boardId, createdBy) => ({
  id,
  boardId,
  title: "Milk",
  isDone: false,
  createdBy,
  price: 0,
  createdAt: Date.now(),
  notes: "",
  dueDate: null,
  priority: "NONE",
  assignedTo: null,
});

// Seed data bypassing rules.
async function seed(fn) {
  await env.withSecurityRulesDisabled(async (ctx) => fn(ctx.firestore()));
}

before(async () => {
  env = await initializeTestEnvironment({
    projectId: "demo-multitasked",
    firestore: {
      host,
      port: Number(port),
      rules: readFileSync(new URL("../firestore.rules", import.meta.url), "utf8"),
    },
  });
});

after(async () => env.cleanup());

beforeEach(async () => {
  await env.clearFirestore();
  await seed(async (f) => {
    await setDoc(doc(f, "users/alice"), { id: "alice", name: "alice", email: "alice@x.com" });
    await setDoc(doc(f, "users/bob"), { id: "bob", name: "bob", email: "bob@x.com" });
    await setDoc(doc(f, "boards/b1"), board("b1", "alice"));
    await setDoc(doc(f, "boards/b1/tasks/t1"), task("t1", "b1", "alice"));
    await setDoc(doc(f, "boards/b2"), board("b2", "bob"));
  });
});

describe("users", () => {
  test("register() creates own user doc", async () => {
    await assertSucceeds(
      setDoc(doc(db("carol"), "users/carol"), { id: "carol", name: "carol", email: "carol@x.com" })
    );
  });

  test("cannot create someone else's user doc", async () => {
    await assertFails(
      setDoc(doc(db("carol"), "users/dave"), { id: "dave", name: "dave", email: "d@x.com" })
    );
    await assertFails(
      setDoc(doc(db("carol"), "users/carol"), { id: "dave", name: "carol", email: "c@x.com" })
    );
  });

  test("login() / getCurrentUser() read own doc", async () => {
    await assertSucceeds(getDoc(doc(db("alice"), "users/alice")));
  });

  test("updateUserName() on own doc", async () => {
    await assertSucceeds(updateDoc(doc(db("alice"), "users/alice"), "name", "Alice A"));
  });

  test("cannot rename someone else or change own email/id", async () => {
    await assertFails(updateDoc(doc(db("alice"), "users/bob"), "name", "hacked"));
    await assertFails(updateDoc(doc(db("alice"), "users/alice"), "email", "x@y.com"));
    await assertFails(updateDoc(doc(db("alice"), "users/alice"), "id", "bob"));
  });

  test("add/remove FCM token on own doc", async () => {
    const ref = doc(db("alice"), "users/alice");
    await assertSucceeds(updateDoc(ref, "fcmTokens", arrayUnion("tok")));
    await assertSucceeds(updateDoc(ref, "fcmTokens", arrayRemove("tok")));
  });

  test("getBoardMembers() whereIn query on users", async () => {
    await assertSucceeds(
      getDocs(query(collection(db("alice"), "users"), where("id", "in", ["alice", "bob"])))
    );
  });

  test("signed-out users cannot read user docs", async () => {
    await assertFails(getDoc(doc(anon(), "users/alice")));
  });
});

describe("boards", () => {
  test("getBoardsForCurrentUser() list query", async () => {
    const snap = await assertSucceeds(
      getDocs(query(collection(db("alice"), "boards"), where("memberIds", "array-contains", "alice")))
    );
    if (snap.size !== 1 || snap.docs[0].id !== "b1") throw new Error(`unexpected result ${snap.size}`);
  });

  test("unfiltered boards query is denied", async () => {
    await assertFails(getDocs(collection(db("alice"), "boards")));
  });

  test("querying for another user's boards is denied", async () => {
    await assertFails(
      getDocs(query(collection(db("alice"), "boards"), where("memberIds", "array-contains", "bob")))
    );
  });

  test("createBoard()", async () => {
    await assertSucceeds(setDoc(doc(db("alice"), "boards/b3"), board("b3", "alice")));
  });

  test("cannot create a board owned by someone else or with extra members", async () => {
    await assertFails(setDoc(doc(db("alice"), "boards/b3"), board("b3", "bob")));
    await assertFails(setDoc(doc(db("alice"), "boards/b3"), board("b3", "alice", ["alice", "bob"])));
  });

  test("getBoard() by a member", async () => {
    await assertSucceeds(getDoc(doc(db("alice"), "boards/b1")));
  });

  test("non-member cannot read another user's board", async () => {
    await assertFails(getDoc(doc(db("alice"), "boards/b2")));
    await assertFails(getDoc(doc(anon(), "boards/b1")));
  });

  test("updateBoard() by owner", async () => {
    await assertSucceeds(
      updateDoc(doc(db("alice"), "boards/b1"), { name: "New", description: "desc" })
    );
  });

  test("non-member cannot edit a board", async () => {
    await assertFails(updateDoc(doc(db("bob"), "boards/b1"), { name: "pwned", description: "" }));
  });

  test("members cannot change owner, type or member list directly", async () => {
    const ref = doc(db("alice"), "boards/b1");
    await assertFails(updateDoc(ref, "ownerId", "bob"));
    await assertFails(updateDoc(ref, "type", "DEFAULT"));
    await assertFails(updateDoc(ref, "memberIds", arrayUnion("bob")));
  });

  test("joinBoardById() adds only the caller", async () => {
    await assertSucceeds(updateDoc(doc(db("bob"), "boards/b1"), "memberIds", arrayUnion("bob")));
    // Joined: bob now sees it in his list and can edit it.
    const snap = await getDocs(
      query(collection(db("bob"), "boards"), where("memberIds", "array-contains", "bob"))
    );
    if (snap.size !== 2) throw new Error(`expected 2 boards, got ${snap.size}`);
    await assertSucceeds(updateDoc(doc(db("bob"), "boards/b1"), { name: "Shared", description: "" }));
  });

  test("join cannot add someone else, remove members or change other fields", async () => {
    const ref = doc(db("bob"), "boards/b1");
    await assertFails(updateDoc(ref, "memberIds", arrayUnion("carol")));
    await assertFails(updateDoc(ref, "memberIds", ["bob"]));
    await assertFails(updateDoc(ref, { memberIds: arrayUnion("bob"), ownerId: "bob" }));
    await assertFails(updateDoc(ref, { memberIds: arrayUnion("bob"), name: "x" }));
  });

  test("deleteBoard() by owner (tasks first, then board)", async () => {
    const f = db("alice");
    const tasks = await assertSucceeds(getDocs(collection(f, "boards/b1/tasks")));
    for (const t of tasks.docs) await assertSucceeds(deleteDoc(t.ref));
    await assertSucceeds(deleteDoc(doc(f, "boards/b1")));
  });

  test("non-owner member cannot delete the board", async () => {
    await seed((f) => updateDoc(doc(f, "boards/b1"), "memberIds", arrayUnion("bob")));
    await assertFails(deleteDoc(doc(db("bob"), "boards/b1")));
  });

  test("non-member cannot delete the board", async () => {
    await assertFails(deleteDoc(doc(db("bob"), "boards/b1")));
  });
});

describe("tasks", () => {
  test("getTasksForBoard() by member", async () => {
    await assertSucceeds(getDocs(collection(db("alice"), "boards/b1/tasks")));
  });

  test("addTask() then taskCount increment", async () => {
    const f = db("alice");
    await assertSucceeds(setDoc(doc(f, "boards/b1/tasks/t2"), task("t2", "b1", "alice")));
    await assertSucceeds(updateDoc(doc(f, "boards/b1"), "taskCount", increment(1)));
  });

  test("task updates: toggle, price, details, assign", async () => {
    const ref = doc(db("alice"), "boards/b1/tasks/t1");
    await assertSucceeds(updateDoc(ref, "isDone", true));
    await assertSucceeds(updateDoc(ref, "price", 2.5));
    await assertSucceeds(updateDoc(ref, { notes: "2%", dueDate: 123, priority: "HIGH" }));
    await assertSucceeds(updateDoc(ref, "assignedTo", "alice"));
  });

  test("deleteTask() then taskCount decrement", async () => {
    const f = db("alice");
    await assertSucceeds(deleteDoc(doc(f, "boards/b1/tasks/t1")));
    await assertSucceeds(updateDoc(doc(f, "boards/b1"), "taskCount", increment(-1)));
  });

  test("joined member has full task access", async () => {
    await seed((f) => updateDoc(doc(f, "boards/b1"), "memberIds", arrayUnion("bob")));
    const f = db("bob");
    await assertSucceeds(getDocs(collection(f, "boards/b1/tasks")));
    await assertSucceeds(setDoc(doc(f, "boards/b1/tasks/t3"), task("t3", "b1", "bob")));
    await assertSucceeds(updateDoc(doc(f, "boards/b1/tasks/t1"), "isDone", true));
    await assertSucceeds(deleteDoc(doc(f, "boards/b1/tasks/t1")));
  });

  test("cannot create a task as someone else", async () => {
    await assertFails(setDoc(doc(db("alice"), "boards/b1/tasks/t9"), task("t9", "b1", "bob")));
  });

  test("non-member is blocked from tasks", async () => {
    const f = db("bob");
    await assertFails(getDocs(collection(f, "boards/b1/tasks")));
    await assertFails(getDoc(doc(f, "boards/b1/tasks/t1")));
    await assertFails(setDoc(doc(f, "boards/b1/tasks/t9"), task("t9", "b1", "bob")));
    await assertFails(updateDoc(doc(f, "boards/b1/tasks/t1"), "isDone", true));
    await assertFails(deleteDoc(doc(f, "boards/b1/tasks/t1")));
    await assertFails(updateDoc(doc(f, "boards/b1"), "taskCount", increment(1)));
  });
});
