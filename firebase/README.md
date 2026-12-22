# Member 1 — Firebase foundation

Firebase project: `padel-management-system-70f81` (Spark). Android application: `com.padel.management`.
The existing Kotlin/XML UI and all other members' screens are unchanged.

## Connect the Android app

1. Firebase Console > Project settings > Your apps > Padel Management Android.
2. Download the existing Android configuration and place it at `app/google-services.json`.
3. Sync Gradle. The existing application Gradle file applies the Google Services plugin when the file exists. Existing Firebase Auth and Firestore dependencies are already in Gradle.
4. Use `FirebaseProvider.auth` and `FirebaseProvider.firestore` in feature repositories. Do not create a second Firebase project or hard-code service account credentials.

The project configuration is intentionally ignored by Git; each teammate should obtain the same configuration through the project owner. No service account keys belong in Git.

## Firestore schema

| Collection/document ID | Fields |
| --- | --- |
| users/{auth uid} | uid, name, email, phone, birthdate (epoch milliseconds), role (player/owner) |
| categories/{id} | id, name, imageUrl |
| equipment/{id} | id, name, nameLower, categoryId, pricePerDay (EGP), availableQuantity, barcode, imageUrl, optional lastRentalId and lastRentalItemIndex |
| rentals/{id} | id, userId, items (list of equipmentId/name/qty/pricePerDay maps), days, totalCost, status (rented/returned), rentDate (epoch milliseconds), returnDate (null or epoch milliseconds) |

Firestore is schemaless: collections appear when documents are written. Signup creates users/{uid}; a successful checkout creates rentals/{id}. Do not create fake accounts or store passwords in Firestore.

## Role and security rules

- New accounts can only create their own profile with role=player. Existing profiles cannot change their own role. The Firebase project administrator assigns an owner role to a verified account in the Firestore console; never expose an owner role picker at signup.
- Signed-in users read the catalog. Only owners create/edit/delete catalog documents.
- Players read their own rentals only (query must use whereEqualTo("userId", uid)). Owners can view all rentals and mark them returned.
- Checkout writes the new rental and reduces inventory atomically using the data-layer helper `RentalTransactions.submitRental(quantities, days)`. It recalculates prices using live product records; rules validate each quantity, product, price, total, and matching stock mutation. Repeated items are consolidated in a map; limit four distinct products per checkout to stay inside Firestore rules access limits. Each product is limited to four units per checkout. Larger carts need server-side validation or a different data model.
- Owner calls `RentalTransactions.markReturned(id)` to restore stock and set returnDate within one transaction; do not delete equipment with outstanding rentals. Owners are trusted inventory managers.
- Report date filtering: query rentDate and returnDate separately with inclusive start and exclusive end epoch milliseconds for the selected local day; combine results, distinguishing rental/return events.
- Storage is optional on Spark; use bundled placeholders or image URLs. Firebase Cloud Storage currently requires Blaze. Storage rules are prepared but must only be deployed if the team explicitly enables billing.

## Deploy rules/indexes

From the project root, after authenticating Firebase CLI to the correct project:

```sh
firebase deploy --only firestore:rules,firestore:indexes --project padel-management-system-70f81
```

Do not deploy to an unrelated project. Never use test mode or allow all client writes.

## Seed sample catalog

The included sample-data.json has five categories and five products. Seed is insert-only and preserves existing documents. To seed using an administrator's Application Default Credentials:

```sh
cd firebase
npm install
CONFIRM_LIVE_SEED=padel-management-system-70f81 npm run seed -- padel-management-system-70f81
```

Alternatively set FIRESTORE_EMULATOR_HOST=127.0.0.1:8080 and use a demo project ID for local-only test data. Never commit service account credentials.

## Member handoff

M2: create user document at UID immediately after Firebase email/password signup; use default player role. M3: use the checkout transaction helper and filter history by UID. M4: query nameLower for prefix search or barcode for exact match. M5: build catalog CRUD and call the return helper; create date reports. Use the existing model classes.
