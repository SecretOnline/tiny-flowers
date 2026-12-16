import type { FormState } from "./types/state";

const DB_NAME = "tiny-flowers-mod-generator";
const STORE_NAME = "autosave";
const KEY = "form";

function openDatabase(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(DB_NAME, 1);
    request.onupgradeneeded = () => {
      request.result.createObjectStore(STORE_NAME);
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

let database: Promise<IDBDatabase> | undefined;

async function run<T>(
  mode: IDBTransactionMode,
  operation: (store: IDBObjectStore) => IDBRequest<T>,
): Promise<T> {
  database ??= openDatabase();
  const db = await database;
  return new Promise((resolve, reject) => {
    const transaction = db.transaction(STORE_NAME, mode);
    const request = operation(transaction.objectStore(STORE_NAME));
    transaction.oncomplete = () => resolve(request.result);
    transaction.onerror = () => reject(transaction.error);
    transaction.onabort = () => reject(transaction.error);
  });
}

export async function loadAutosave(): Promise<FormState | undefined> {
  const value = await run<FormState | undefined>("readonly", (store) =>
    store.get(KEY),
  );
  return value?.stateVersion === 1 ? value : undefined;
}

export async function writeAutosave(state: FormState): Promise<void> {
  await run("readwrite", (store) => store.put(state, KEY));
}
