# The debug signing key

`debug.keystore` is the key every debug build of Pantry Loop is signed with. It is
committed on purpose: three different machines produced three different keys, and
an update signed with a new key cannot install over the old one. Android refuses
it with a signature mismatch, and the only way in is to uninstall, which takes the
database with it.

| | |
| --- | --- |
| File | `signing/debug.keystore` |
| Store password | `android` |
| Key alias | `androiddebugkey` |
| Key password | `android` |
| Certificate SHA-256 | `4E:02:05:5B:D3:E4:FE:04:38:DD:49:A5:F8:5D:6A:53:FC:BA:47:D5:49:03:B5:49:6D:4A:F8:6B:5B:4D:59:33` |

**This is a debug key, not a release key.** It is not a secret: anyone with this
repository can sign an update that installs over the app on a phone that has it.
For a sideloaded, local-only pantry app that is the trade the owner chose - the
alternative is an app that cannot be updated in place from a new machine. A
published build would use a different key, kept out of the repository, and that
key must never be this one.

`app/build.gradle.kts` points the debug signing config at this file, so a build on
any machine signs with the same certificate. If the certificate ever changes,
every installed copy has to be uninstalled to update, so check the digest before
committing a replacement.
