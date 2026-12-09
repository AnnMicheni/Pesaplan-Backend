# Transaction category ID update (backend steps 1–8)

This update switches transaction create, update, list, and response handling to the shared `categories` table while keeping the legacy `transactions.category` text column populated for the later V8 migration.

## API contract after this update

### Load categories

Use the shared endpoint:

- `GET /api/categories?type=EXPENSE`
- `GET /api/categories?type=INCOME`

Each category response contains `id`, `name`, `type`, and `builtIn`.

### Create or update a transaction

Send `categoryId`, not a category name:

```json
{
  "type": "EXPENSE",
  "amount": 1250.00,
  "categoryId": 1,
  "description": "Groceries",
  "transactionDate": "2026-11-27"
}
```

The category must be a built-in category or belong to the authenticated user. Its type must match the transaction type. Invalid or mismatched categories return HTTP 400 with a `categoryId` field error.

### List and filter transactions

Use `categoryId` as the optional filter:

`GET /api/transactions?type=EXPENSE&categoryId=1&fromDate=2026-11-01&toDate=2026-11-30`

Transaction response objects now contain `categoryId` and `categoryName` instead of the old `category` response property.

### Removed endpoint

`GET /api/transactions/categories` has been removed. Use `GET /api/categories` instead.

`GET /api/transactions/category-totals` remains available for existing reporting/dashboard consumers.

## Database compatibility

This update deliberately does **not** add V8 and does **not** drop `transactions.category`.

Until the separate V8 migration is approved and applied, the backend writes both:

- `transactions.category_id`
- `transactions.category` (legacy text column)

This keeps the current V7 database schema compatible and leaves the temporary spending-query fallback in place.

## Frontend coordination required

The current frontend must be updated before using this backend contract:

1. Load dropdown options from `assets/js/api/categories.js`.
2. Submit `categoryId: Number(selectedValue)` for create and update.
3. Display `categoryName` from transaction responses.
4. Filter transaction history using `categoryId`.
5. Remove the old transaction-specific category API from `assets/js/api/transactions.js`.

Do not deploy this backend change with the old frontend still submitting `category` strings; those requests will fail validation.

## Verification note

The automated tests were updated to cover category ID assignment, invalid category rejection, category/transaction type mismatch, and category ID filtering. They could not be executed in the packaging environment because Maven was unavailable and the Maven Wrapper could not download its Maven distribution. Run `mvnw.cmd test` from the project directory on the Windows development machine before committing or merging.

The separate V8 migration (drop legacy text column and remove the temporary `JdbcSpendingQuery` fallback) is intentionally out of scope for this update and must only be done after backend steps 1–8 are merged and running, as specified in the team handoff document.
