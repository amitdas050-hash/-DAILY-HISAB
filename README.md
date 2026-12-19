# DAILY HISAB

Offline Android income and expense tracker (INR).

## Build APK using GitHub from an Android phone (no Android Studio)
1. Create a new GitHub repository.
2. Upload all files and folders from this project ZIP to the repository. Make sure `.github/workflows/android.yml` is included.
3. Open the repository's **Actions** tab.
4. Select **Build DAILY HISAB APK** and tap **Run workflow** (or push to `main`/`master`).
5. When the workflow finishes successfully, open its run and download the **DAILY-HISAB-APK** artifact.
6. Extract the downloaded artifact ZIP to get `app-debug.apk`, then install it on your phone. Android may ask you to allow installation from that source.

## Included in version 1.0
- Dashboard: today's income and expense, total balance, current-month totals
- Add income and expense with category, note and date
- Transaction list filtered by all/income/expense
- Delete transaction
- SQLite local storage; no internet permission and no cloud account required

Application ID: `com.dailyhisab.app`

All records are stored in the app's private local database. Uninstalling the app or clearing its data removes stored records. Export/backup is planned for a later version.
