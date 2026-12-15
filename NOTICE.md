# Third-party components

DFRoot A36 packages work that is not MIT. The MIT license in LICENSE covers
the A36 port, the Compose UI and the persistence/service code added here.

## Bundled binaries

- `app/src/main/assets/ksud` sha256 `63046bf5a6409e5f394998604e859517465cd39764edda0125ea2eb873d5e561`
  KernelSU v3.3.0 (`932014a (uapi: 2)`) Samsung KDP/RKP/DEFEX late-load build
  for `a36xq-A366EXXSBCZG3`, taken from the DFRoot A36 asset set
  (`Root-My-Galaxy-Next`). KernelSU is GPL-2.0; see
  https://github.com/tiann/KernelSU and
  https://github.com/BuSung-dev/Root-My-Galaxy-Payloads. Pin the hash if you
  redistribute it.
- `app/src/main/assets/kgta_helper` sha256 `65d290b865674eab4fb556a2cfeaeb8f6b8811b47d6a49d94800137a90d92201`
  Built from `tools/kgta_helper.c` in this repo.

## CVE-2026-43499 GhostLock payload and helper

- `payload/src/` (Apache-2.0) is derived from BuSung-dev Root My Galaxy
  Payloads: the p0 physical-data/virtual-base oracle, `slide_app.c`, `fops.c`,
  `pipe.c`, `root.c`, `preload.c`, `util.c`, `kernelsnitch/` and the
  `su_daemon.c` root helper. The exact A366EXXSBCZG3 target profile
  (`payload/src/targets/a36xq-A366EXXSBCZG3/`) was generated for this repo
  from the recovered kernel Image, config, BTF and kallsyms.
- CI builds `libcve43499payload.so` and `libcve43499root.so` from `payload/src`
  with the Android NDK and packages them in the APK's native library directory.

## Source and ideas

- diabl0w, DFRoot: https://github.com/diabl0w/DFRoot
- LSPosed, LSPromise: https://github.com/LSPosed/LSPromise
- polygraphene, DFReroot (GPL-2.0): https://github.com/polygraphene/DFReroot
- combeng6th, DirtyInit: https://github.com/combeng6th/DirtyInit
- tiann, KernelSU (GPL-2.0): https://github.com/tiann/KernelSU
- rushiranpise, Root My Galaxy Next: https://github.com/rushiranpise/Root-My-Galaxy-Next
- BuSung-dev, Root My Galaxy Payloads (Apache-2.0): https://github.com/BuSung-dev/Root-My-Galaxy-Payloads
- marin-m, vmlinux-to-elf: https://github.com/marin-m/vmlinux-to-elf
- meticha, Material 3 Expressive Catalog: https://github.com/meticha/material-3-expressive-catalog
