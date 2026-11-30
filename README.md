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
