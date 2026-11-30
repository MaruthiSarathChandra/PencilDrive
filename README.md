<<<<<<< HEAD
## PencilDrive — Group Drive Foundation

This development branch establishes PencilDrive's collaborative file-storage foundation using Java, Spring Boot, Spring Security, MySQL, and vanilla JavaScript.

### Implemented
- Authenticated file upload, preview, download, and metadata management.
- Group creation, member management, and server-backed file listings.
- Paginated groups and member discovery with reduced redundant frontend requests.
- Group-aware file retrieval with backend authorization.
- Group-file permission updates and unsharing.
- Updated workspace interface with floating member panels, file actions, and permission management.

### Current limitations
Persistent nested folders, server-backed file moves, and complete integration/security testing remain unfinished. Group upload requires a final end-to-end regression check.

### Next milestone
Implement persistent folder hierarchy, reliable file placement and movement, and automated ownership and group-access tests.

**Status:** Development checkpoint — not a production release.
=======
# PencilDrive

**A self-hosted cloud drive growing into a programmable personal workspace.**

PencilDrive is an ongoing software-engineering project built with **Java, Spring Boot, Spring Security, JWT, JPA/Hibernate, MySQL, and HTML/CSS/vanilla JavaScript**. It began as an attempt to build affordable, controllable personal storage instead of relying entirely on commercial cloud services or expensive network-attached storage. It has since evolved into a backend-driven file platform with authentication, group membership, controlled sharing, file preview/download, performance testing, and a CI pipeline.

The long-term goal is larger than a file browser: a self-hosted workspace where users can store files, collaborate, and eventually work with documents, code, terminals, machine-learning tools, and AI-assisted workflows in one environment.

> **Project status — November 29, 2026:** Active development. Personal and group file workflows are implemented to varying degrees; group permissions and unsharing are implemented in the backend, while cross-account regression tests and persistent nested folders are next. The latest dashboard iteration is **V7.15**; that is a **frontend revision**, not a claim that the entire application has been released as version 7.15. This project is not presented as production-ready.

---

## 1. The story: why PencilDrive exists

The idea started with an ordinary constraint: limited space on a personal computer and the cost of expanding storage through external drives, NAS equipment, or paid cloud subscriptions. The initial question was simple:

**Could I build and control my own cloud drive, using the hardware and software I already understand?**

Instead of building only a file-upload page, I chose to work through the engineering problems behind a storage system: how to identify a file, store its bytes, track metadata, authenticate its owner, retrieve it safely, share it with others, and keep the application reliable when many requests arrive together.

The design then grew in stages:

1. **Personal storage:** accept files, persist metadata, and return the original content.
2. **A secure drive:** associate data with authenticated users and make authorization a backend responsibility.
3. **Groups and collaboration:** let users organize shared workspaces and manage membership.
4. **Durable group sharing:** record file-to-group relationships and permission bits in the database instead of pretending a file was shared merely because it appeared in the browser.
5. **Engineering for scale:** test concurrent writes, uniqueness constraints, pagination, SQL behavior, and retrieval latency.
6. **Delivery discipline:** add GitHub Actions so builds and tests run on pushes and pull requests.
7. **Next step:** build a database-backed folder hierarchy and file-movement model that survives refreshes, browser changes, and multiple users.

The guiding principle has become:

> **One deployable system today, with clear boundaries that can become independent services tomorrow.**

PencilDrive is currently developed as a Spring Boot application with separated domain, repository, service, security, and controller responsibilities. Kafka, independent services, and an integrated AI development environment are future directions—not features claimed to be running today.

---

## 2. Development journey

The phases below describe the project's evolution rather than promising that every feature from an earlier prototype remains finished in the current branch. The concept appears in project work dating back to **2025**; the security, storage, concurrency and group-collaboration phases continued through **2026**, with the CI and latest group-file integration work documented in **November 2026**.

### Phase 1 — From a storage idea to a Spring Boot application

The earliest work established a Java/Spring Boot backend, MySQL persistence, REST endpoints, domain entities, and a browser interface. The important architectural decision was to **separate file bytes from database metadata**. MySQL tracks ownership, file identity, storage location, MIME type, size, lifecycle status, and checksum; a storage service manages the actual bytes.

This separation lets the application reason about users and permissions without treating the database as a large binary-file store. It also leaves room for a different storage backend later, although the current implementation uses managed filesystem storage rather than a finished S3 migration.

### Phase 2 — Authentication and an actual personal drive

The project introduced Spring Security and JWT-based authentication, with a stateless security model and a protected drive. The frontend was connected to authenticated endpoints for My Drive, upload, file listings, and retrieval.

During integration, cookie/token handling and refresh navigation exposed real issues: a missing or null JWT cookie, protected pages redirected unexpectedly, and JavaScript-rendered screens could look correct until the user reloaded a deep URL. These were treated as security and routing problems, not reasons to make protected resources public. Deep-link handling still deserves further regression testing.

### Phase 3 — Groups, membership, and domain consistency

PencilDrive grew from owner-only files into a collaborative model with **groups, group members, and file-to-group permission records**. A group has an internal database identifier and a public UUID; members can have roles such as `OWNER`, `ADMIN`, `MEMBER`, and `DELETED` (where `DELETED` represents a removed/inactive membership in the existing model).

The group implementation also forced decisions about entity design. For example, a domain factory such as `Groups.createGroup(...)` can establish valid initial state while a protected no-argument constructor remains available to JPA. Unique constraints on group ownership/names and concurrency-aware persistence prevent duplicate logical groups.

Initially, reading a group together with all of its members produced challenging Hibernate queries and DTO mapping. The frontend and backend later moved toward paginated reads and more deliberate calls rather than fetching every member every time the user opened a group.

### Phase 4 — Concurrency testing and performance work

The system was exercised under concurrent group creation and member operations. Duplicate requests exposed the difference between checking for a row in application code and **enforcing uniqueness in the database**. The project used transactional operations, database uniqueness constraints, and handling for expected duplicate-key failures.

Additional testing with **k6** and HTTP load tests measured throughput and tail latency instead of relying only on whether endpoints returned a successful response. Pagination, SQL logs, and indexes became recurring design considerations. The results below are local test observations, not production-capacity guarantees.

### Phase 5 — GitHub Actions and repeatable verification

A GitHub Actions workflow was added at `.github/workflows/ci.yml`. Its configured triggers include pushes to `main`, `release/**`, and `feature/**`; pull requests into `main` and `release/**`; and manual runs (`workflow_dispatch`). The CI setup uses an Ubuntu runner, Java 21, Maven, and a MySQL service for build/test execution.

The workflow provides a repeatable build and test gate. **CI does not yet mean continuous deployment**: an automated production deployment pipeline has not been established, and the depth of automated application/security tests remains an active improvement area.

### Phase 6 — Group file management and access control

The newest phase connected group workspaces to **server-backed file records**. A group file is not a duplicated copy merely because multiple members can see it: its membership in a group is represented by a file-to-group association with permission bits.

The current workflow includes group-file listings, permission updates, removal of a group association without deleting the original file, and a multipart group-upload path. The file viewer and downloader share a backend retrieval service; the frontend supplies group context only when a file is being accessed through a group.

This integration exposed a useful sequence of bugs:

- A `multipart/form-data` request received **415 Unsupported Media Type** while the controller still expected an incompatible request-body format.
- Changing to a simple form field exposed a conversion error when the backend tried to bind a string such as `"3"` to an `UpdatePermissionRequest` DTO; the multipart endpoint needed an `Integer` parameter.
- Group file retrieval initially sent `groupPublicId` from JavaScript while the Spring controller expected `publicGroupId`. The V7.15 dashboard corrected that query-key mismatch.

The lesson was to treat the **HTTP contract**—parameter names, content types, DTO shapes, and authorization rules—as part of the system architecture, not as a frontend implementation detail.

---

## 3. Technology stack

| Layer | Technology | Purpose |
|---|---|---|
| Language and runtime | Java 21 | Backend implementation |
| Backend | Spring Boot 3.5.x, Spring MVC | REST APIs and application orchestration |
| Authentication/authorization | Spring Security, JWT | Protected endpoints and authenticated identities |
| Persistence | Spring Data JPA, Hibernate | Domain persistence and SQL access |
| Database | MySQL | Users, groups, membership, file metadata, sharing and permissions |
| File storage | Managed server filesystem | Upload, staging/finalization, and binary retrieval |
| Browser UI | Thymeleaf templates, HTML, CSS, vanilla JavaScript | Personal drive and group-workspace interface |
| Testing/performance | Spring Boot tests, JUnit, k6, HTTP load testing | Functional checks, concurrency, and response-time measurement |
| Build and CI | Maven, Git, GitHub Actions | Builds, tests, and branch checks |
| Local development | Windows, Docker/WSL2 for supporting infrastructure | Development and service setup |

**Explored or planned, not current production dependencies:** Kafka/event-driven processing, AWS S3 or S3-compatible storage, NAS/low-cost home-server hardware, document editing, a browser IDE, and local LLM/RAG workflows. Some of these technologies have been prototyped or discussed in related work; they should not be interpreted as completed PencilDrive integrations.

---

## 4. Architecture today

```mermaid
flowchart LR
    B[Browser dashboard] -->|Authenticated HTTPS/HTTP requests| C[Spring MVC controllers]
    C --> S[Spring Security / JWT]
    C --> D[Application services]
    D --> R[Spring Data repositories]
    R --> M[(MySQL metadata)]
    D --> F[File storage service]
    F --> X[(Managed file storage)]
```

The browser is a client of the backend: it renders data, manages interactions, and sends requests; it is **not the source of truth** for file placement, membership, or permission decisions.

Examples of current backend responsibilities include:

- `DriveFileService`: personal and group upload orchestration.
- `FileStorageService`: physical storage and retrieval operations.
- `FileViewAndDownloadService`: file viewing/downloading and response construction.
- `GroupService` and `GroupMemberService`: group lifecycle and membership operations.
- `GroupFilesService`: group-file operations and listings.
- `PermissionService`: file-sharing rules and permission changes.
- Repository classes: persistence, filtering, indexes/joins, and permission queries.

These are **logical responsibilities**, not a claim that the code already runs as separate deployable services.

### Main data relationships

```mermaid
erDiagram
    USERS ||--o{ FILES : owns
    USERS ||--o{ FILES_GROUPS : creates
    FILES_GROUPS ||--o{ GROUP_MEMBERS : contains
    USERS ||--o{ GROUP_MEMBERS : joins
    FILES ||--o{ FILE_GROUP_PERMISSIONS : shared_through
    FILES_GROUPS ||--o{ FILE_GROUP_PERMISSIONS : receives
```

The application distinguishes **internal database IDs** from **public UUIDs** used in REST requests. UUIDs make resource references usable across clients, but **a UUID is not proof of authorization**.

---

## 5. File lifecycle: upload to retrieval

PencilDrive's file-processing design has several deliberate stages:

1. **Authenticate the request** and validate the intended owner or group.
2. **Validate upload input**, such as presence of file data and allowed metadata.
3. **Create/track file metadata** in MySQL with an in-progress state.
4. **Write file bytes to managed storage**, using temporary/staging storage (including `.part` files in the implemented storage path).
5. **Finalize the stored object** and record its storage key, MIME type, size, and SHA-256 checksum; transition metadata to `READY` on success.
6. **Create group association if requested**, with the selected permission bits.
7. **Retrieve the file** only after checking status and the caller's authorized access path.

### Why `storageKey` and `checksum` are different

- **`storageKey`** tells the storage service **where** the file's bytes live. It is the identifier used to locate the physical file.
- **`checksum`** describes **what bytes** were stored, enabling integrity checks and potential future deduplication strategies. It is not the location to read from.
- **`publicFileId`** is the externally referenced identity used by APIs. It resolves to a metadata record before the storage service uses the storage key.

This design also exposes a remaining reliability concern: metadata creation, filesystem finalization, and group sharing are not one single database transaction. Failure recovery, orphan cleanup, and idempotent retries must be explicitly tested and improved.

### Preview and download

The same retrieval service serves a file with a suitable media type and a content disposition determined by `download`:

- `download=false`: request inline/view behavior where the format and browser support it.
- `download=true`: request attachment/download behavior.

The UI contains preview handling for compatible media and a separate DOCX preview approach. Browser support varies by file type; the project does not yet include a full Office editing suite.

---

## 6. Group collaboration and permission model

Groups allow files to be shared without losing their underlying personal-file identity. `file_group_permissions` links a file to a group and stores its access mask. Removing that association should remove group visibility without deleting the original owner's stored file.

### Permission levels used by the dashboard

| Value | Bits | UI meaning | READ bit enabled? |
|---:|---|---|---|
| `0` | `0000` | Hide from group | No |
| `1` | `0001` | Read only | Yes |
| `3` | `0011` | Read + Write/Update | Yes |
| `7` | `0111` | Read + Write + Delete | Yes |
| `15` | `1111` | Full access, including Share | Yes |

The permission levels above describe the current interface and bitmask contract. **Showing a permission option does not mean every corresponding write/delete/share action is fully implemented.** Each mutation still requires its own backend authorization checks.

The correct bitwise check for group READ is:

```sql
(fgp.permission_bits & 1) = 1
```

Using `permission_bits > 0` or `permission_bits >= 1` would not correctly represent READ if additional bit combinations are introduced.

A group member should receive file bytes only if the backend confirms that:

- the file exists and is `READY`;
- the file is actually shared with that group;
- the caller belongs to the group with an active membership (not `DELETED`);
- the permission mask includes the READ bit; and
- the request passes any further owner/role restrictions applicable to that operation.

Owner access is handled separately where allowed by the service's rules. Permission changes should be restricted to authorized file owners/administrators and enforced in Java, not only by hiding a menu in the UI.

---

## 7. API contract snapshot

The following routes reflect the recent integration work. Confirm exact signatures against the checked-out backend branch before publishing this section as an external API specification.

**Base path:** `/api/drive/data`

| Method | Route | Purpose |
|---|---|---|
| `GET` | `/files/my-drive?page=0` | Paginated personal-file metadata |
| `POST` | `/files/upload` | Personal upload (`multipart/form-data`, `file`) |
| `GET` | `/groups?page=0&pageSize=25` | Paginated groups |
| `POST` | `/create-group` | Create a group |
| `GET` | `/{publicGroupId}/group-members?page=0&pageSize=25` | Group-member pagination |
| `POST` | `/add-member` | Add a member |
| `DELETE` | `/remove-group-member` | Remove/deactivate membership |
| `GET` | `/groups/{publicGroupId}/files?page=0` | Paginated files shared with a group |
| `POST` | `/groups/{publicGroupId}/files/upload` | Group upload with `file` and numeric `permissionBits` multipart form fields |
| `GET` | `/files/{publicFileId}` | Preview/retrieve personal file |
| `GET` | `/files/{publicFileId}?download=true` | Download personal file |
| `GET` | `/files/{publicFileId}?publicGroupId={publicGroupId}` | Preview/retrieve file in group context |
| `GET` | `/files/{publicFileId}?publicGroupId={publicGroupId}&download=true` | Download file in group context |
| `PUT` | `/groups/{publicGroupId}/files/{publicFileId}/permissions` | Update group-file permissions (successful update: `204`) |

**Group unsharing:** Supported in the backend per the latest development checklist; its final REST signature and complete UI integration should be confirmed in the current source before documenting a fixed route.

### A critical naming detail

For group-context binary retrieval, the Spring controller accepts:

```java
@GetMapping("/files/{publicFileId}")
public ResponseEntity<Resource> getFile(
        @PathVariable UUID publicFileId,
        @RequestParam(value = "publicGroupId", required = false) UUID publicGroupId,
        @RequestParam(defaultValue = "false") boolean download
) {
    return fileDownloadService.getFile(publicFileId, download, publicGroupId);
}
```

*The snippet matches the retrieval contract shared during development; use the service field name in your actual controller.*

The exact query-string key is **`publicGroupId`**, not `groupPublicId`. My Drive omits it altogether. An absent optional UUID binds as `null`; `defaultValue="false"` is not valid for a UUID.

For group upload, `permissionBits` is a numeric **multipart form field**, not a JSON `@RequestBody` object:

```text
Content-Type: multipart/form-data
file: <binary>
permissionBits: 3
```

The browser should construct the multipart boundary automatically rather than manually setting the `Content-Type` header.

---

## 8. Frontend evolution

The browser UI started as an integrated HTML/CSS/JavaScript dashboard and grew into a more structured personal/group workspace. The frontend remains intentionally light on frameworks: **vanilla JavaScript** sends authenticated requests and renders server responses. During the latest cleanup, the dashboard template was being consolidated under `PencilDrive.html` and older experimental templates were being removed; Spring MVC route return values must match the surviving template.

Notable UI/integration milestones include:

- Personal drive, group gallery, group workspace, and file-list views.
- Compact group cards and hover-based member avatars.
- Floating member/permissions panels and a separate invitation interface.
- Confirmation dialogs and three-dot file menus.
- Group/member pagination with fewer redundant requests; opening a group does not need to re-fetch member page zero when it is already available.
- Server-backed group-file listings instead of pretending that local browser state is persistent storage.
- Preview and download behavior that remembers whether the file came from My Drive or a group.
- Group-upload dialog with permission selection and a `multipart/form-data` request.
- **V7.15:** corrected the group-context file request parameter to `publicGroupId`.

Temporary folder visuals and other prototypes are **not** the same as working server-side folders. Persistent nested folders, move/rename/trash behavior, and broader workspace components remain future work.

---

## 9. Testing and performance observations

Performance figures below came from different local test scenarios and should **not** be combined into one benchmark or used as promises for cloud production traffic. Workloads, payloads, hardware, and query versions changed between runs.

| Scenario | Observed result | What it demonstrated |
|---|---|---|
| Concurrent group creation (100 requests for the same logical group) | 1 group created; 99 duplicate requests rejected | Database uniqueness under a race; no duplicate group record |
| Large group/member workload (earlier k6 run) | ~26,976 iterations; ~134,255 member operations; 0 server 5xx reported; latency varied by test revision | Concurrency testing and service behavior under repeated group/member actions |
| Authenticated file retrieval, 50 virtual users (earlier local test) | 228,708 requests over ~100 seconds; 0% reported failures; p95 ~24.96 ms | High-throughput baseline for that specific retrieval path/test environment |
| Later group listing, 100 virtual users | ~1,200 requests; average ~2.67 s; p95 ~6.85 s | Group read queries needed further optimization under load |
| Later file viewing, 50 virtual users | ~4,530 requests; average ~262 ms; p95 ~782 ms; 0% reported errors | A different, slower file-view scenario that needs separate analysis |

### Lessons from these tests

- **Database constraints** protect data consistency when application-level checks race.
- **Pagination must be applied to the intended entity.** Paginating joined group-member rows can accidentally limit member rows rather than groups.
- **N+1 queries matter.** Hibernate logs revealed repeated user/member queries and motivated closer attention to DTO projections and batch retrieval.
- **Tail latency matters.** p95 and p99 expose slow requests that averages can hide.
- **Correctness and throughput are different goals.** Zero HTTP failures in one test does not mean authorization, recovery, or all concurrency paths are fully tested.

A central next step is to measure group endpoints after query refactoring and add automated tests that reproduce permission and membership edge cases.

---

## 10. Continuous integration

The repository includes a GitHub Actions workflow intended to validate changes before integration:

```text
.github/workflows/ci.yml
  ├─ push: main, release/**, feature/**
  ├─ pull_request: main, release/**
  └─ workflow_dispatch
       └─ Ubuntu + Java 21 + Maven + MySQL service
          └─ Build and test (Maven verify)
```

This is **CI**, not a complete CI/CD deployment system. Deployment automation, coverage enforcement, more representative integration fixtures, and performance regression checks remain potential improvements.

### Git workflow at this checkpoint

The active branch shown in the latest local Git status was `feature/github-actions-ci`, with additional group-drive source changes staged and unstaged. A dedicated checkpoint branch such as `feature/group-drive-foundation` is a sensible next step, but it should only be described as pushed or merged after the Git commands have actually succeeded.

---

## 11. Running locally

These are general development steps; adapt connection values and application profiles to the **actual** configuration in your checkout. No real credentials are provided in this README.

### Prerequisites

- JDK **21**
- Maven (or the Maven wrapper if included in the checkout)
- A running MySQL instance/database
- An application-configured writable file-storage directory
- Git; Docker is optional for local supporting services

### Build and test

```bash
mvn clean verify
```

### Start the application

```bash
mvn spring-boot:run
```

By default during local development, Spring Boot may be reached at `http://localhost:8080` when configured with its standard port. Your actual port, database connection, storage path, active Spring profile, and login route depend on project configuration.

**Security:** do not commit real database passwords, JWT signing secrets, user tokens, local uploads, or `application-local.properties`/`.env` files containing credentials. Prefer environment variables or ignored local configuration. Before exposing a self-hosted instance publicly, complete security testing and enable HTTPS.

---

## 12. Current capability and unfinished work

The distinction between **implemented** and **verified end to end** is important at this point in the project.

### Implemented or integrated

- [x] Spring Boot application structure with MySQL/JPA persistence
- [x] JWT-based authentication and protected drive routes
- [x] Personal file upload, metadata listing, preview, and download
- [x] Group creation, group membership, and role-based group model
- [x] Paginated group/file/member retrieval paths
- [x] Group-file association and backend permission-bit updates
- [x] Backend support for removing a file from a group without deleting its original
- [x] Group-aware file retrieval interface using optional `publicGroupId`
- [x] GitHub Actions CI workflow
- [x] Local concurrency and performance testing

### Needs verification or completion

- [ ] Confirm group multipart upload **all the way through storage finalization and permission persistence**
- [ ] Verify preview/download for the owner **and a second authorized account**
- [ ] Verify Hide (`0`) prevents group read while READ-enabled masks allow access
- [ ] Verify a removed/`DELETED` member cannot retrieve group files
- [ ] Verify unsharing via the frontend does not remove the owner's original bytes
- [ ] Add integration tests covering ownership, membership, role changes, and file permissions
- [ ] Implement persistent nested folders and backend folder hierarchy
- [ ] Implement server-backed file-to-folder placement and move operations
- [ ] Improve slow group queries and check for join-pagination/N+1 behavior
- [ ] Make file-write/group-share failure recovery and cleanup robust

### Longer-term vision — not implemented yet

- A richer personal workspace (projects, reusable templates, document creation/editing)
- Sharing beyond current groups and file-level policies where appropriate
- Search, indexing, storage usage/quotas, retention, trash, and recovery
- Browser-based code editor/IDE and managed development terminals
- Background jobs and event-driven processing (Kafka considered for this)
- Pluggable storage, home-server hardware, and optional remote object storage
- Machine-learning workflows, a user-controlled model, and retrieval-augmented AI features

---

## 13. Next milestone: persistent folders with tested access control

**Milestone objective:** make PencilDrive behave like a durable file system for both personal and group contexts, without weakening the permission model already built.

### Release gate — finish the security checks first

1. Upload one file as Account A and confirm the stored file is `READY`.
2. Share it with a group that contains Account B.
3. Verify B can preview/download the same bytes while READ permission is present.
4. Set permission to Hide (`0`) and confirm B can no longer access the file.
5. Restore READ, then remove B from the group and verify access is revoked.
6. Unshare the file from the group and confirm Account A retains the original in My Drive.
7. Automate these behaviors as integration tests.

### Folder implementation sequence

1. **Model folders:** public UUID, owner/group scope, nullable parent folder, name, lifecycle status, timestamps, uniqueness constraints, and indexes.
2. **Enforce folder invariants:** prevent cycles; scope all reads/writes to an authorized drive or group; handle duplicate names and concurrent moves.
3. **Create backend endpoints:** create/list/rename folders, list children, place files in folders, and move files between folders.
4. **Integrate the UI:** backend-driven breadcrumbs and navigation; refresh should not lose folder state.
5. **Test across users and devices:** nested paths, cross-group isolation, moves, unsharing, and pagination.

**Definition of done:** an authorized user's nested folders and file placement persist in MySQL, survive refresh/device changes, respect group access rules, and pass automated integration tests.

---

## 14. What this project has taught me

PencilDrive has been more useful than implementing a collection of CRUD endpoints. It has repeatedly forced practical choices:

- **System boundaries:** the controller should map HTTP requests; services should orchestrate behavior; repositories should query data; storage code should manage bytes.
- **Domain integrity:** entity factories and database constraints are more reliable than allowing arbitrary invalid states or relying only on a pre-insert `exists` check.
- **Access control:** hiding a button is UX, not security; a valid UUID is not permission; the backend must enforce membership, ownership, and bitmasks.
- **Persistence:** a browser can display a folder or shared file without having saved anything. Real collaboration requires server-side metadata.
- **Operational thinking:** correctness under concurrency, expected failure handling, SQL behavior, and measurable latency are essential to backend engineering.
- **Integration contracts:** small mismatches—`@RequestBody` versus multipart parameters, or `groupPublicId` versus `publicGroupId`—can break an otherwise sound feature.
- **Incremental delivery:** keep one working application, measure its weaknesses, and extend it deliberately instead of building every future feature at once.

PencilDrive remains a work in progress. Its current value is the foundation already built and the engineering evidence gathered while building it. The next chapters are durable folders, repeatable authorization tests, more reliable storage recovery, and eventually the broader programmable workspace the project was conceived to become.

---

## Development notes

- **Project:** PencilDrive
- **Status:** Active personal engineering project; development checkpoint, not a production release
- **Checkpoint documented:** November 29, 2026
- **Backend:** Java 21 / Spring Boot / MySQL
- **Frontend snapshot:** V7.15
- **Next milestone:** Persistent folders and cross-account access verification

*This README documents the history and intended architecture from development notes and reviewed artifacts. It is not an automatically generated audit of every class in the current repository. Update the API table, configuration instructions, and feature checkboxes whenever the implementation changes.*
>>>>>>> cfae5d2 (docs: document PencilDrive architecture and development journey)
