# Third-party IR catalog

The Android CI build downloads the public `flipperdevices/IRDB` repository (branch `dev`) and bundles its `.ir` signal files into the APK so they can be searched offline.

- Upstream repository: https://github.com/flipperdevices/IRDB
- Upstream license: MIT
- The build copies the upstream `LICENSE` into `app/src/main/assets/ir_catalog/UPSTREAM_LICENSE.txt`.
- Each imported signal remains an unverified community database candidate. The app must not label it tested unless a user has verified it on the actual device.

The catalog is a snapshot of upstream data at build time. Updating the app build refreshes the bundled snapshot.
