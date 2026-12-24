# Postman Collection

Manual tests for the Kakum Lodge booking API, for demonstration and exploration. They do not replace the automated suite
described in [TESTPLAN.md](../TESTPLAN.md).

| File | Imports as |
|---|---|
| `kakum-lodge.postman_collection.json` | **Kakum Lodge API — Manual Testing** |
| `kakum-lodge-local.postman_environment.json` | **Kakum Lodge — Local** |

> **Use a dedicated test API with its own database.** The requests create, change and delete data. Never select a
> production or development instance.

## Set up

1. Start the API with a dedicated, empty database on port 18080. TESTPLAN.md section 6 lists the settings.
2. In Postman, select **Import** and choose both files.
3. Select **Kakum Lodge — Local** in the environment list at the top right.
4. If your API runs elsewhere, open the environment and change the value of `baseUrl`. Leave out `/api/v1` and the final
   slash.

The default is `http://localhost:18080`. The API's own default port, 8080, is avoided because it is normally a development
instance.

## Run

**Run each folder from top to bottom.** Every folder works on its own: the first requests create a cabin and save its ID,
and the last ones clean up. To run a whole folder, open its menu and select **Run**. The folders can be run in any order.

| Folder | Requests | Shows |
|---|---|---|
| 1. Cabins | 8 | Create, list, get, update, delete, and errors |
| 2. Availability | 8 | Searching before and after a booking, party too large, missing date |
| 3. Bookings | 16 | Create, list, filter, get, update, cancel, capacity and stay-length limits, and other errors |
| 4. Booking history | 7 | Created, updated and cancelled events, with masked phone numbers |
| 5. Retry safety | 9 | The same request and key twice gives one booking; a changed body or a new key is refused |
| 6. Booking conflicts | 15 | Overlaps refused; back-to-back stays and other cabins allowed |

- Requests named **Error** are meant to be refused. They pass when the API refuses them correctly.
- Requests that use DELETE say **Deletes data** in their description. They only touch records the folder created.
- Results are in the **Test Results** tab. Each request also has a saved example response.

## Variables

You only ever set `baseUrl`. The requests fill in the others and clear them at the end of each folder.

| Variable | Filled by |
|---|---|
| `cabinId`, `otherCabinId` | Creating a cabin |
| `bookingId`, `laterBookingId`, `otherCabinBookingId` | Creating a booking |
| `idempotencyKey` | Generated in folder 5 before a request that needs a new key |

Folder 5 also keeps the first response in two collection variables, to compare it with the replay.

If a request reports **No value for …**, no environment is selected or an earlier request in the folder was skipped. Start
the folder again from its first request.

## Known limitations

- If a folder is stopped halfway, its cabin and bookings stay in the test database. The next run creates new ones, so it is
  not affected.
- Simultaneous requests and key expiry are not covered. Postman sends requests one at a time; the automated suite covers
  these.
- The defects in TESTPLAN.md section 14 have no requests here. The automated suite covers them.
- The IDs in the saved examples come from one test run. Yours will differ.
