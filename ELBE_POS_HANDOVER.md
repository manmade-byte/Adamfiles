# ELBE POS — Handover Notes

Everything needed to understand, update, back up and repair the ELBE Menswear till app.
Written 14 December 2026. Readable by any person or AI tool: start here.

Copies of this file are kept in three places:

| Where | What is there |
|---|---|
| This GitHub repository | This file + the app source code (no signing key — the repo is public) |
| The shop laptop, folder `ELBE POS Handover` | This file, the built app (APK), the **signing key**, code changes, database backups |
| The till tablet, `Internal storage/Documents/ELBE_POS_Handover/` | This file, the built app (APK), the **signing key**, a zip of the source code |

---

## 1. The app

| Item | Value |
|---|---|
| App name | ELBE POS v2.2.0 (built with Google AI Studio) |
| Android package | `com.aistudio.elbepos.k3m8zq` |
| Device | Samsung Galaxy Tab A9+ (the till) |
| Source code | this repository (`app/`), Kotlin + Jetpack Compose |
| Database | Room / SQLite, file `databases/elbe_pos_database` (version 14) |
| Product photos | `files/inventory_images/` inside the app's private storage |
| Settings | `shared_prefs/elbe_pos_session_prefs.xml` and `shared_prefs/elbe_printer_prefs.xml` |

Main database tables: `inventory_items` (products), `booking_orders` (sales and hires),
`customers`, `categories`, `service_items`, `users`, `store_locations`.

`inventory_items` columns: id, name, category, subcategory, hirePrice, retailPrice, stockLevel,
imageResName, customImageUri, availableSizes, sku, status, isFeaturedPackage, isAccessory,
isBestSeller, isMostHired, tags, color, description, originalPrice, isOnSale.
Product ids look like `item_<13-digit milliseconds>`, which is the time the product was added.

---

## 2. Signing key (important)

Since 14 Dec 2026 the app on the tablet is signed with **our own key** (`elbe_signing_debug.keystore`,
alias `androiddebugkey`, passwords `android`). It is NOT in this public repo. Copies: laptop handover
folder and the tablet handover folder.

* With this key, updates install **over the top** (`adb install -r app-debug.apk`) and keep all data
  and logins.
* Without it, Android refuses the update; you would have to uninstall (which deletes the till's data)
  and restore from backup (section 5).
* To build with it: copy the keystore into the project root as `debug.keystore`
  (it is listed in `.gitignore`, so it is never uploaded).

---

## 3. Building and installing

Needs: JDK 17+, Android SDK (platform 36 / 36.1, build-tools 36), USB debugging on the tablet.

```
# in the project root, with debug.keystore copied in (section 2)
echo sdk.dir=C:/Users/<you>/AppData/Local/Android/Sdk > local.properties
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Always back up the tablet's data first (section 5).

### Dangers in the code to know about

* `PosDatabase` uses `fallbackToDestructiveMigration()`. **Never change an `@Entity` class or the
  database version without writing a migration** — otherwise every product and order is wiped.
  The current schema identity hash is `fda606312fcd74071ff84451847a0054` and matches the tablet.
* On first start, `PosViewModel` deletes all orders unless the setting
  `key_sample_tx_purged_prod_v2 = true` exists. After a fresh install, restore the data
  **before** opening the app for the first time.
* `seedInitialDataIfEmpty` only adds the sample catalogue when the products table is empty.

---

## 4. Changes made on 14 Dec 2026 (on top of the AI Studio export)

1. **Retail items default to Retail.** `ItemTypeSelectionModal`: items with no hire price open on
   "Retail Sale" (they used to open on Hire and show £0.00). Barcode scans use the retail price
   (`PosViewModel.scanAndAddToCart`).
2. **One-tap printing to ordinary Wi-Fi printers (HP etc.)** — `wireless/DirectPrinters.kt`
   (`IppPrinter`). Prints straight over IPP (port 631, JPEG pages, A4). No Android print screen.
   If the printer's address changes, it is found again by name on the Wi-Fi.
3. **Phomemo / A4 portable thermal printers** — printed as a picture (ESC/POS raster `GS v 0`,
   1728 dots wide). Detected automatically by Bluetooth name (M83x, M08, M04, Phomemo).
4. **Shared docket layout** — `wireless/DocketRenderer.kt` draws the docket and the Conditions of
   Hire for every printer. Hire orders print 2 pages (docket + terms); retail sales print 1.
5. **Reconnects to the last printer** when the app starts (so auto-print on payment works).
6. **Honest connection errors** — removed the demo "virtual connected" mode that showed
   "Connected" when no printer was really there.
7. `usesCleartextTraffic` enabled in the manifest (needed for local IPP printing).

---

## 5. Backups and restoring

Back up everything (database, photos, settings) to the laptop:

```
adb exec-out "run-as com.aistudio.elbepos.k3m8zq tar -cf - databases files shared_prefs" > app_data.tar
```

Restore onto the tablet (app installed but NOT opened yet, or force-stopped):

```
adb shell am force-stop com.aistudio.elbepos.k3m8zq
adb push app_data.tar /data/local/tmp/elbe_restore.tar
adb shell "run-as com.aistudio.elbepos.k3m8zq sh -c 'cd /data/user/0/com.aistudio.elbepos.k3m8zq && tar -xf /data/local/tmp/elbe_restore.tar'"
adb shell rm /data/local/tmp/elbe_restore.tar
```

### Safe way to edit products directly in the database

1. `am force-stop` the app.
2. Pull `elbe_pos_database` plus its `-wal` and `-shm` files; keep a backup copy.
3. Edit with SQLite, then `PRAGMA wal_checkpoint(TRUNCATE)` and `PRAGMA journal_mode=DELETE`.
4. Push to `/data/local/tmp`, copy into `databases/` with `run-as`, delete the old `-wal`/`-shm`.
5. Open the app, close it, pull the database again and check counts and `PRAGMA integrity_check`.

The tablet is the source of truth — always start from a fresh pull, never an old copy.

New product photos: max 1600 px, JPEG quality 88, named `img_<ms>_<rand4>.jpg`, copied into
`files/inventory_images/`; set both `customImageUri` and `imageResName` to
`/data/user/0/com.aistudio.elbepos.k3m8zq/files/inventory_images/<file>`.

---

## 6. Printers

| Printer | How it connects | Notes |
|---|---|---|
| **Phomemo M834T** (main shop printer) | Bluetooth (classic SPP), paired in Android settings, then "Connect" in the till's printer window | Prints dockets as pictures. Test Print, receipts, 2-page hire dockets confirmed working 14 Dec 2026. |
| **HP DeskJet 4100 series** | Wi-Fi, till printer window → "Wi-Fi Printer (HP / office printer)" → IP → CONNECT | One-tap A4 printing confirmed. Supports JPEG/URF/PWG/PCLm. |
| 58/80 mm thermal receipt printers | Bluetooth or Wi-Fi port 9100 | Use the original text receipt (ESC/POS). |

* **Double-sided printing is not possible** on either printer: the HP reports one-sided only, and
  thermal paper is only coated on one side. Hire terms print as a second page instead.
* **Refund receipts** still only print on 58/80 mm thermal printers (not on the HP or Phomemo yet).
* "Wireless PDF Print" opens Android's normal print screen (any printer, slower).

---

## 7. Catalogue rules agreed with the owner

* **White / studio background photo = website product.** A shop-photo product that looks the same
  is a separate item — never merge them as duplicates.
* **Hire prices only in the "Suit Hire" category.** Retail products have hirePrice 0.
* **Sizes:** "1x M, 2x L" means quantities per size. stockLevel = total; availableSizes = the list.
  A product with stock 1 has one size; don't fill in the app's automatic size lists
  ("38R, 40R, 42R, 44R" etc.) unless they are real.
* About 160 products with SKUs like `SUIT-001`, `SHOE-…`, `ACC-…`, `TUX-…`, `HIRE-…` are AI Studio
  **sample products** with made-up stock and prices.
* `SKU-CUSTOM-<n>` means the code box was left empty when the product was added.

### Open items

* 24 suits added 13 Dec 2026 still have `SKU-CUSTOM` codes (real codes not found anywhere).
* The 4 "ELBE Half-Zip Polo Shirt" products have no sizes yet.
* The login screen shows the staff PINs at the bottom (owner chose to keep it for now).
