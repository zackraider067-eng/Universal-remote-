# Third-party IR catalog

The manually triggered GitHub Actions workflow downloads the public `Lucaslhm/Flipper-IRDB` repository (branch `main`) and bundles its `.ir` signal files into a compressed offline archive inside the APK.

- Upstream repository: https://github.com/Lucaslhm/Flipper-IRDB
- Upstream license: Creative Commons CC0 1.0 Universal
- The exact upstream license is copied into `app/src/main/assets/ir_catalog/UPSTREAM_LICENSE.txt` during the workflow build.
- The archive and searchable index are generated during the workflow run; running it again refreshes the bundled catalog.
- Imported profiles remain unverified until a user tests the code on the target device.

The database is community contributed. The presence of a brand/model file is not a guarantee that every command works on every hardware revision.
