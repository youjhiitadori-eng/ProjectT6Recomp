# Runtime integration status

Phase 0 uses an EXTERNAL Winlator installation, not an embedded runtime.
The official installer button opens https://github.com/brunodev85/winlator/releases . Install and initialize Winlator separately. Enter its exact Android package ID in ProjectT6Recomp to open it. No game is automatically launched or shared between apps.

Embedded runtime remains unimplemented: upstream app source https://github.com/brunodev85/winlator-app and distribution https://github.com/brunodev85/winlator (including LGPL-2.1 license and third-party component terms). Before embedding: pin and review source and submodules, inventory Wine/Box86/Box64/Mesa licenses and notices, preserve source and license obligations, integrate image filesystem, Wine prefix, guest launcher, display and input, and test on actual devices. Do not assume Android storage permissions or package visibility provide cross-app game access. Validate a harmless Windows executable first. BO2 compatibility and performance are not established.
