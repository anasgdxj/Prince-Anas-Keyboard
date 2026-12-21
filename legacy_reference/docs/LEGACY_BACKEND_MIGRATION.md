# Legacy backend endpoint inventory — Prince Anas Keyboard

Audit date: 2026-12-18. Source: decoded Smali from the successful phase-1 build artifact. These are service endpoints, not ordinary social-profile links.

## Previous-host API dependencies

| Endpoint | Observed use | Request |
|---|---|---|
| `https://princefahdapp.com/DataBase/Kyeboards/GetApps.php` | `ViresonActivity`: fetches the remote app/catalogue list | GET |
| `https://princefahdapp.com/DataBase/Kyeboards/isertRai.php` | `OpinionActivity`: submits the rating form and its name/email/message fields | POST |
| `https://princefahdapp.com/DataBase/Kyeboards/updataDownTheme.php` | `ThemesHomeActivity`: sends the selected theme ID when its download action is used | POST |
| `https://princefahdapp.com/DataBase/Kyeboards/getRef.php` | `HomeActivity`: first home-screen remote request | GET |
| `https://princefahdapp.com/DataBase/Kyeboards/getRefy.php` | `HomeActivity`: second home-screen remote request | GET |
| `https://princefahdapp.com/DataBase/Kyeboards/GetThemeApp.php` | `HomeActivity`: theme/app destination passed through the home navigation flow | URL payload |
| `https://princefahdapp.com/DataBase/Kyeboards/GetTheme.php` | `HomeActivity`: theme destination passed through the home navigation flow | URL payload |

The final two URLs are passed as navigation data; do not assume they are REST JSON endpoints until their receiving activity and server response are migrated together.

## SheetDB dependencies

| Endpoint | Observed use | Request |
|---|---|---|
| `https://sheetdb.io/api/v1/4dw3w4dcgu6vf` | `ThemesActivity`: fetches theme catalogue data | GET |
| `https://sheetdb.io/api/v1/5pgi28suqzi7r` | `CommentActivity`: reads comments and submits new comments | GET / write request |

## Migration decision

These endpoints were discovered in executable Smali, including AES-encrypted strings. They are not replaced by the owner's social accounts because their callers expect API data and/or request processing. No replacement backend URL or schema has been provided yet.

Before removing them, provision a new API and migrate each contract:

1. Preserve the current JSON fields, status codes, request parameters, and response semantics used by each callback.
2. Move rating/comment submissions to a controlled endpoint with server-side validation and abuse protection.
3. Move theme/app catalogue data and download counters to the new host.
4. Test every caller against the new service before deleting the old host references.
5. Add a CI scan that decrypts known endpoint constants and fails if an old host remains after migration.

Until then, keep the API dependencies clearly identified as pending migration. Do not blank these URLs or point them to social pages: that would silently break those features.
