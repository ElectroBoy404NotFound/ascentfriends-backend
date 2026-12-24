## API Reference

API reference for the backend

### Public Endpoints

#### Get all projects and poems as thumbnails

```http
GET /public/home/getHome
```

#### Get all poem thumbnails

```http
GET /public/poems/getAllPoems
```

#### Get specific poem by id

```http
GET /public/poems/getPoemById?id={id}
```

URL Fields:
| Parameter | Type   | Description                          |
| :-------- | :----- | :----------------------------------- |
| `id`      | `long` | **Required**. Id of poem to fetch    |

#### Get all project thumbnails

```http
GET /public/projects/getAllProjects
```

#### Get specific project by id

```http
GET /public/projects/getProjectById?id={id}
```

URL Fields:
| Parameter | Type   | Description                             |
| :-------- | :----- | :-------------------------------------- |
| `id`      | `long` | **Required**. Id of project to fetch    |

---

### Authentication

#### Register a new user

```http
POST /userauth/signup
```

Body Fields:
| Parameter  | Type     | Description                              |
| :--------- | :------- | :--------------------------------------- |
| `email`    | `String` | **Required**. Email of the new user      |
| `password` | `String` | **Required**. Password for the new user  |
| `fullname` | `String` | **Required**. Full name of the new user  |
| `username` | `String` | **Required**. Username of the new user   |

#### Login user

```http
POST /userauth/login
```

Body Fields:
| Parameter  | Type     | Description                           |
| :--------- | :------- | :------------------------------------ |
| `email`    | `String` | **Required**. Email of user to login  |
| `password` | `String` | **Required**. Password of user to login |

#### Logout user

```http
POST /userauth/logout
```

Body Fields:
| Parameter      | Type     | Description                          |
| :------------- | :------- | :----------------------------------- |
| `jwtToken`     | `String` | **Required**. JWT of the user        |
| `refreshToken` | `String` | **Required**. Refresh token of the user |

#### Refresh JWT token

```http
POST /userauth/refresh
```

Body Fields:
| Parameter      | Type     | Description                             |
| :------------- | :------- | :-------------------------------------- |
| `refreshToken` | `String` | **Required**. Refresh token of the user |

#### Get JWT token info

```http
POST /userauth/jwtInfo
```

Body Fields:
| Parameter | Type     | Description                     |
| :-------- | :------- | :------------------------------ |
| `token`   | `String` | **Required**. JWT to inspect    |

#### Request password reset OTP

```http
GET /userauth/resetPassword?email={email}
```

URL Fields:
| Parameter | Type     | Description                                    |
| :-------- | :------- | :--------------------------------------------- |
| `email`   | `String` | **Required**. Email to send the OTP to         |

#### Submit password reset

```http
POST /userauth/resetPassword
```

Body Fields:
| Parameter     | Type     | Description                              |
| :------------ | :------- | :--------------------------------------- |
| `email`       | `String` | **Required**. Email of the user          |
| `otp`         | `String` | **Required**. OTP received via email     |
| `newpassword` | `String` | **Required**. New password to set        |

---

### User Info
> Requires authentication.

#### Get current user info

```http
GET /info/users/me
```

#### Get current user privilege level

```http
GET /info/users/me/privilage_level
```

#### Get user by id
> Requires `ADMIN` privilege.

```http
GET /info/users/getById/{id}
```

Path Fields:
| Parameter | Type   | Description                        |
| :-------- | :----- | :--------------------------------- |
| `id`      | `long` | **Required**. Id of user to fetch  |

---

### Admin — Poems
> All endpoints require `ADMIN` privilege.

#### Add a poem

```http
POST /admin/poems/put
```

Body Fields:
| Parameter         | Type                     | Description                              |
| :---------------- | :----------------------- | :--------------------------------------- |
| `title`           | `String`                 | **Required**. Title of the poem          |
| `poem`            | `List<List<String>>`     | **Required**. Poem content (nested list) |
| `date`            | `String`                 | **Required**. Date of the poem           |
| `signature`       | `String`                 | **Required**. Signature text             |
| `signatureLength` | `int`                    | **Required**. Length of the signature    |

#### Edit a poem

```http
POST /admin/poems/edit
```

Body Fields:
| Parameter         | Type                     | Description                                 |
| :---------------- | :----------------------- | :------------------------------------------ |
| `id`              | `long`                   | **Required**. Id of the poem to edit        |
| `title`           | `String`                 | **Required**. Updated title                 |
| `poem`            | `List<List<String>>`     | **Required**. Updated poem content          |
| `date`            | `String`                 | **Required**. Updated date                  |
| `signature`       | `String`                 | **Required**. Updated signature             |
| `signatureLength` | `int`                    | **Required**. Updated signature length      |

#### Delete a poem

```http
DELETE /admin/poems/delete/{id}
```

Path Fields:
| Parameter | Type   | Description                          |
| :-------- | :----- | :----------------------------------- |
| `id`      | `long` | **Required**. Id of poem to delete   |

---

### Admin — Projects
> All endpoints require `ADMIN` privilege.

#### Add a project

```http
POST /admin/projects/put
```

Body Fields:
| Parameter     | Type           | Description                               |
| :------------ | :------------- | :---------------------------------------- |
| `title`       | `String`       | **Required**. Title of the project        |
| `description` | `String`       | **Required**. Short description           |
| `explanation` | `String`       | **Required**. Full explanation            |
| `date`        | `String`       | **Required**. Date of the project         |
| `timeperiod`  | `String`       | **Required**. Time period worked on       |
| `languages`   | `List<String>` | **Required**. Languages/technologies used |
| `thumbnail`   | `String`       | **Required**. Thumbnail URL               |
| `github`      | `String`       | GitHub repository URL                     |
| `liveDemo`    | `String`       | Live demo URL                             |
| `youtube`     | `String`       | YouTube video URL                         |

#### Upload a project image

```http
POST /admin/projects/uploadImage
```

Form Fields:
| Parameter | Type   | Description                           |
| :-------- | :----- | :------------------------------------ |
| `file`    | `File` | **Required**. Image file to upload    |

Returns the URL path to the uploaded image.

#### Delete a project

```http
DELETE /admin/projects/delete/{id}
```

Path Fields:
| Parameter | Type   | Description                             |
| :-------- | :----- | :-------------------------------------- |
| `id`      | `long` | **Required**. Id of project to delete   |

---

### Admin — Users
> All endpoints require `ADMIN` privilege.

#### List all users

```http
GET /admin/users/list
```

#### Update a user

```http
POST /admin/users/update
```

Body Fields:
| Parameter        | Type     | Description                                           |
| :--------------- | :------- | :---------------------------------------------------- |
| `userid`         | `long`   | **Required**. Id of the user to update               |
| `email`          | `String` | Updated email                                         |
| `password`       | `String` | Updated password (will be encoded)                    |
| `fullname`       | `String` | Updated full name                                     |
| `username`       | `String` | Updated username                                      |
| `privilegeLevel` | `String` | Updated privilege level                               |
| `enabled`        | `boolean`| Set to `true` to enable the user account             |

#### Delete a user

```http
DELETE /admin/users/delete/{id}
```

Path Fields:
| Parameter | Type   | Description                           |
| :-------- | :----- | :------------------------------------ |
| `id`      | `long` | **Required**. Id of user to delete    |

---

## Study Hub (subjects, notes, test papers, drawings, audit log)

> Everything below requires authentication (`Authorization: Bearer <jwt>`).
> Any enabled user can create content. Editing/deleting is limited to the creator or an `ADMIN` (exceptions noted).
> Paged endpoints take `page` (0-based) and `size` and return
> `{ items, page, size, totalElements, totalPages }`.
> Errors use the usual `{ error, message, timestamp }` shape (`1008` invalid request, `1007` not allowed, `1013` not found, `1014` upload too large).

### Subjects & chapters

| Method | Path | Notes |
| :----- | :--- | :---- |
| GET    | `/subjects` | All subjects with chapter / test-paper counts |
| GET    | `/subjects/{id}` | One subject including its `chapters` |
| POST   | `/subjects` | Body `{ name, description? }` |
| PUT    | `/subjects/{id}` | Same body. Creator/admin |
| DELETE | `/subjects/{id}` | Admin: deletes **everything inside**. Creator: only if the subject is empty |
| GET    | `/subjects/{subjectId}/chapters` | Ordered by chapter number |
| POST   | `/subjects/{subjectId}/chapters` | Body `{ chapterNumber?, title, description? }` (number defaults to next free one) |
| GET    | `/chapters/{id}` | |
| PUT    | `/chapters/{id}` | Same body. Creator/admin |
| DELETE | `/chapters/{id}` | Admin: deletes its materials too. Creator: only if it has no materials |

### Study materials (notes, sums, ...)

`category` is one of `NOTES`, `SUMS`, `REFERENCE`, `OTHER`.

| Method | Path | Notes |
| :----- | :--- | :---- |
| GET    | `/materials?subjectId&chapterId&category&q&page&size` | Browse/search, all filters optional. List items don't contain `textContent` (see `hasText`) |
| GET    | `/chapters/{chapterId}/materials?category&q&page&size` | |
| POST   | `/chapters/{chapterId}/materials` | `multipart/form-data`: `title`, `description?`, `textContent?`, `category?` (default `NOTES`), `files` (0..20). Needs at least one file or some text |
| GET    | `/materials/{id}` | Includes `textContent` |
| PUT    | `/materials/{id}` | JSON `{ title, description?, textContent?, category }`. Uploader/admin |
| DELETE | `/materials/{id}` | Uploader/admin |
| POST   | `/materials/{id}/files` | `multipart/form-data`: `files`. Uploader/admin |
| DELETE | `/materials/{id}/files/{fileId}` | Uploader/admin |

Allowed file types: `jpg jpeg png webp gif pdf txt md csv doc docx ppt pptx xls xlsx`.
Max 15 MB per image, 25 MB per document. The file content is checked against its extension.

### Test papers + solution keys (images)

`examType`: `UNIT_TEST`, `MIDTERM`, `PRELIM`, `FINAL`, `PRACTICE`, `OTHER`. `kind`: `QUESTION_PAPER`, `SOLUTION_KEY`.
Only images are accepted here (`jpg png webp gif`, max 15 MB each) - a photo taken in the browser camera is just another image file.

| Method | Path | Notes |
| :----- | :--- | :---- |
| GET    | `/testpapers?subjectId&examType&academicYear&q&page&size` | |
| GET    | `/subjects/{subjectId}/testpapers?...` | Same filters |
| POST   | `/subjects/{subjectId}/testpapers` | `multipart/form-data`: `title`, `examType?`, `academicYear?` (e.g. `2025-26`), `examDate?` (`yyyy-MM-dd`), `maxMarks?`, `description?`, `paperImages` (0..), `solutionImages` (0..). At least one image overall. Order of images = page order |
| POST   | `/subjects/{subjectId}/testpapers` | `application/json`: same fields plus `paperFileIds[]`, `solutionFileIds[]` (ids from `POST /uploads`, in page order) |
|        | (coverage) | The JSON create and `PUT /testpapers/{id}` also take `subjectIds[]` and `chapterIds[]`. Responses include `subjects[]` and `chapters[]`; `subjectId`/`subjectName` are the primary subject |
| POST   | `/uploads` | `multipart/form-data`: `image` (one). Returns the file's `id`. Unsaved uploads are purged after 24 h |
| DELETE | `/uploads/{id}` | Removes your own unsaved upload |
| POST   | `/testpapers/{id}/pages` | `application/json`: `{ kind, fileIds[] }` |
| GET    | `/testpapers/{id}` | Returns `questionPaperPages[]` and `solutionKeyPages[]` |
| PUT    | `/testpapers/{id}` | JSON `{ title, examType, academicYear?, examDate?, maxMarks?, description? }`. Uploader/admin |
| DELETE | `/testpapers/{id}` | Uploader/admin |
| POST   | `/testpapers/{id}/pages` | `multipart/form-data`: `kind`, `images`. **Any user** (e.g. a friend adds the solution key later) |
| DELETE | `/testpapers/{id}/pages/{pageId}` | Paper owner, the person who uploaded that page, or admin |

### Drawings

`visibility`: `PRIVATE` (default) or `SHARED` (everyone can see it). Private drawings are invisible to others (404).

| Method | Path | Notes |
| :----- | :--- | :---- |
| GET    | `/drawings?scope=MINE\|SHARED\|ALL&page&size` | Default `ALL` = mine + shared. List items don't contain `canvasData` |
| GET    | `/drawings/{id}` | Includes `canvasData` |
| POST   | `/drawings` | JSON `{ title, canvasData, width?, height?, visibility?, previewImage? }` |
| PUT    | `/drawings/{id}` | Same body, owner/admin. Omit `previewImage` to keep the old one |
| DELETE | `/drawings/{id}` | Owner/admin |

`canvasData` is a **string containing JSON** (e.g. `JSON.stringify({ strokes: [...] })`) - the backend stores it as-is.
`previewImage` is an optional PNG as base64 or a data URL (`canvas.toDataURL('image/png')`), max 5 MB.

### Files

```http
GET /files/{id}            # inline for images/pdf/text
GET /files/{id}?download=true
```

Every `files[]` / `file` / `preview` object in the responses has a `url` like `/files/12`.
Requires the `Authorization` header, so in the browser fetch it and use `URL.createObjectURL(blob)` (a plain `<img src>` can't send the header).

### Audit log

Append-only: there is no endpoint to edit or delete entries.

| Method | Path | Notes |
| :----- | :--- | :---- |
| GET    | `/admin/audit?userId&username&action&entityType&entityId&from&to&page&size` | **Admin only.** `from`/`to` are ISO date-times (`2026-12-01T00:00:00`). Newest first |
| GET    | `/audit/me?action&from&to&page&size` | The current user's own activity |

Each entry: `{ id, userId, username, action, entityType, entityId, details, ipAddress, userAgent, createdAt }`.

Recorded actions: `USER_SIGNUP USER_LOGIN USER_LOGIN_FAILED USER_LOGOUT TOKEN_REFRESHED PASSWORD_RESET_REQUESTED
PASSWORD_RESET_COMPLETED ADMIN_USER_UPDATED ADMIN_USER_DELETED SUBJECT_* CHAPTER_* MATERIAL_* MATERIAL_FILE_ADDED
MATERIAL_FILE_REMOVED TESTPAPER_* TESTPAPER_PAGES_ADDED TESTPAPER_PAGE_REMOVED DRAWING_*` (`*` = `CREATED`, `UPDATED`, `DELETED`).
Passwords/OTPs are never written to the log. Plain reads/downloads are not logged.

## Messages

| Method | Path | Notes |
|---|---|---|
| GET    | `/messages?page&size` | Newest first, paged (max 100) |
| POST   | `/messages` | `{ content }`, up to 1000 characters |
| DELETE | `/messages/{id}` | Author or admin |

## Materials from uploads

`POST /uploads?kind=material` (field `file`) accepts documents and images. `POST /chapters/{id}/materials` and `POST /materials/{id}/files` also take JSON with `fileIds[]` (max 100 files per material). Create and `PUT /materials/{id}` take `chapterIds[]`; responses include `chapters[]`.
