# Release builds and the signing key

The APK people install is signed with a release key that is not in this repository.
A key in a public repository is not a key: anyone could sign an update that Android
accepts as the real app, keep the data, and inherit the camera and network
permissions. The debug key in `signing/` stays for local builds only.

## The key

| | |
|---|---|
| File | `pantry-loop-release.jks` (PKCS12) |
| Alias | `pantry-loop-release` |
| Algorithm | RSA 4096, SHA256withRSA |
| Valid | 2026-12-25 to 2054-05-12 (10,000 days) |
| SHA-256 fingerprint | `F1:01:9E:14:75:05:9F:BE:E9:50:04:D7:15:75:E7:7E:2B:6E:8E:43:3B:86:71:79:A5:12:9C:88:FD:91:DB:45` |

The password is in the vault, in the login named **Pantry Loop release key**, with
the username `pantry-loop-release`. It is not written down anywhere in this
repository, and it must not be sent in a message.

**Custody.** Keep the `.jks` in two places you control: attached to your password
manager entry, and on a disk that is not the phone or the laptop you build on. Keep
the password in the vault and in the password manager. Check any copy with:

    keytool -list -v -keystore pantry-loop-release.jks -alias pantry-loop-release

The fingerprint above must match. If the key is lost, no future build can install
over an existing one: every user has to uninstall, and uninstalling takes the
database with it. That is why this is the last key change: the certificate changed
once, on 2026-12-25, and the builds before that date have to be uninstalled once to
move onto it.

## Building a signed release

Set the four values and build:

    export PANTRY_LOOP_KEYSTORE=/absolute/path/pantry-loop-release.jks
    export PANTRY_LOOP_KEYSTORE_PASSWORD=...      # from the vault
    export PANTRY_LOOP_KEY_ALIAS=pantry-loop-release
    export PANTRY_LOOP_KEY_PASSWORD=...           # same as the store password
    ./gradlew :app:assembleRelease

Or put the same four keys in `keystore.properties` at the repository root, which is
gitignored:

    storeFile=/absolute/path/pantry-loop-release.jks
    storePassword=...
    keyAlias=pantry-loop-release
    keyPassword=...

Without either, `assembleRelease` and `bundleRelease` stop before doing any work and
say what is missing. They do not produce an unsigned APK and they never fall back to
the debug key.

## Before handing a build to anyone

1. `versionCode` must be larger than every APK already out. The rule is in DEC-043.
2. The APK must be signed by the key above: `apksigner verify --print-certs` shows the
   fingerprint from the table.
3. Tag the commit with the version name, so a bug report naming a version points at
   the exact source.
