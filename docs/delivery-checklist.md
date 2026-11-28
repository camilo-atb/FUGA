# Delivery checklist

- [x] Release build type prepared: signing read from outside the repository, unsigned when no data (`docs/release-signing.md`).
- [ ] Keystore created by the owner, outside the repository (pending owner).
- [ ] Decide the demo build: debug (data kept) or clean install of the signed release (owner approves data cleanup first, `docs/demo-data-cleanup.md`).
- [ ] Signed APK verified with `apksigner verify --print-certs`.
- [ ] GitHub Release created with the chosen APK.
