# Third-party components

DFRoot A36 packages work that is not MIT. The MIT license in LICENSE covers
the A36 port, the Compose UI and the persistence/service code added here.

## Bundled binaries

- `app/src/main/assets/ksud` sha256 `8650cbec017e2e147e3e7b527fcbb789688fa756dc4a3d45e3ce13e1c64afd30`
  Samsung KDP/RKP/DEFEX KernelSU late-load build for `a36xq-A366EXXSBCZG3`
  (KernelSU v3.2.5 with `KernelSU-v3.2.5-samsung-kdp-rkp-defex.patch`,
  embedding the exact A366EXXSBCZG3 module). KernelSU is GPL-2.0; see
  https://github.com/tiann/KernelSU and
  https://github.com/BuSung-dev/Root-My-Galaxy-Payloads. Pin the hash if you
  redistribute it.
- `app/src/main/assets/kgta_helper` sha256 `65d290b865674eab4fb556a2cfeaeb8f6b8811b47d6a49d94800137a90d92201`
  Built from `tools/kgta_helper.c` in this repo.

## Kernel module images

- `app/src/main/jni/ko/dfroot-android15-6.6.ko` is built in CI from
  `lkm/dfroot.c` (GPL-2.0, derived from diabl0w/DFRoot) with the Samsung DDK
  image `ghcr.io/ylarod/ddk-min:android15-6.6-20260828`; pin the Docker image
  by digest for reproducible builds.
- Native exploit sources `exp.c`, `libcxx.S`, `bootstrap.c`, `elf_parser.c`,
  `splicehelper.c`, `aes256.h` and `include.inc` are derived from
  diabl0w/DFRoot and its upstream credits.

## Source and ideas

- diabl0w, DFRoot: https://github.com/diabl0w/DFRoot
- LSPosed, LSPromise: https://github.com/LSPosed/LSPromise
- polygraphene, DFReroot (GPL-2.0): https://github.com/polygraphene/DFReroot
- combeng6th, DirtyInit: https://github.com/combeng6th/DirtyInit
- tiann, KernelSU (GPL-2.0): https://github.com/tiann/KernelSU
- rushiranpise, Root My Galaxy Next: https://github.com/rushiranpise/Root-My-Galaxy-Next
- BuSung-dev, Root My Galaxy Payloads: https://github.com/BuSung-dev/Root-My-Galaxy-Payloads
- marin-m, vmlinux-to-elf: https://github.com/marin-m/vmlinux-to-elf
- meticha, Material 3 Expressive Catalog: https://github.com/meticha/material-3-expressive-catalog
- `app/src/main/jni/include.inc` carries the Odzhan BSD 3-clause header.
