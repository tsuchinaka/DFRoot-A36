#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <fcntl.h>
#include <sys/stat.h>
#include <linux/elf.h>

#define MAX_PHNUM 1024
#define MAX_SHNUM 4096
#define MAX_SHSTR (4u * 1024u * 1024u)
#define MAX_DYN (16u * 1024u * 1024u)

static int read_full(int fd, void *buf, size_t len, off_t off) {
    unsigned char *p = (unsigned char *)buf;
    size_t done = 0;
    while (done < len) {
        ssize_t n = pread(fd, p + done, len - done, off + (off_t)done);
        if (n <= 0) return -1;
        done += (size_t)n;
    }
    return 0;
}

static int name_eq(const char *base, size_t size, uint32_t off, const char *want) {
    if (off >= size) {
        return 0;
    }
    const char *p = base + off;
    size_t max = size - off;
    size_t i = 0;
    while (i < max && p[i] != '\0') {
        if (want[i] == '\0' || p[i] != want[i]) {
            return 0;
        }
        i++;
    }
    return i < max && p[i] == '\0' && want[i] == '\0';
}

int find_hook_target(const char *lib, const char *symname, uint64_t *hook_target,
                     uint64_t *payload_target, uint32_t *first_instruction) {
    Elf64_Ehdr hdr;
    *hook_target = 0;
    *payload_target = 0;

    int fd = open(lib, O_RDONLY);
    if (fd < 0) {
        fprintf(stderr, "elf_parser: open %s failed\n", lib);
        return 1;
    }

    struct stat st;
    if (fstat(fd, &st) != 0 || st.st_size < (off_t)sizeof(hdr)) {
        fprintf(stderr, "elf_parser: %s too small\n", lib);
        close(fd);
        return 1;
    }
    uint64_t fsize = (uint64_t)st.st_size;

    if (read_full(fd, &hdr, sizeof(hdr), 0) != 0) {
        fprintf(stderr, "elf_parser: read header %s failed\n", lib);
        close(fd);
        return 1;
    }
    if (memcmp(hdr.e_ident, "\x7f" "ELF", 4) != 0 || hdr.e_ident[EI_CLASS] != ELFCLASS64) {
        fprintf(stderr, "elf_parser: %s is not ELF64\n", lib);
        close(fd);
        return 1;
    }
    if (hdr.e_phentsize != sizeof(Elf64_Phdr) || hdr.e_phnum == 0
            || hdr.e_phnum > MAX_PHNUM
            || hdr.e_phoff > fsize
            || (uint64_t)hdr.e_phnum * sizeof(Elf64_Phdr) > fsize - hdr.e_phoff) {
        fprintf(stderr, "elf_parser: %s bad program headers\n", lib);
        close(fd);
        return 1;
    }
    if (hdr.e_shentsize != sizeof(Elf64_Shdr) || hdr.e_shnum == 0
            || hdr.e_shnum > MAX_SHNUM || hdr.e_shstrndx >= hdr.e_shnum
            || hdr.e_shoff > fsize
            || (uint64_t)hdr.e_shnum * sizeof(Elf64_Shdr) > fsize - hdr.e_shoff) {
        fprintf(stderr, "elf_parser: %s bad section headers\n", lib);
        close(fd);
        return 1;
    }

    int rc = 1;
    Elf64_Phdr *phdrs = NULL;
    Elf64_Shdr *shdrs = NULL;
    char *shstr = NULL;
    char *dynstr = NULL;
    char *dynsym = NULL;

    phdrs = malloc((size_t)hdr.e_phnum * sizeof(Elf64_Phdr));
    if (phdrs == NULL || read_full(fd, phdrs, (size_t)hdr.e_phnum * sizeof(Elf64_Phdr),
                                   (off_t)hdr.e_phoff) != 0) {
        fprintf(stderr, "elf_parser: %s program headers unreadable\n", lib);
        goto out;
    }

    uint64_t executable_off = 0;
    uint64_t executable_vaddr = 0;
    for (int i = 0; i < hdr.e_phnum; i++) {
        if (phdrs[i].p_type == PT_LOAD && (phdrs[i].p_flags & PF_X)) {
            *payload_target = phdrs[i].p_offset + phdrs[i].p_filesz;
            executable_off = phdrs[i].p_offset;
            executable_vaddr = phdrs[i].p_vaddr;
            break;
        }
    }
    if (executable_off == 0) {
        fprintf(stderr, "elf_parser: %s has no executable PT_LOAD\n", lib);
        goto out;
    }

    shdrs = malloc((size_t)hdr.e_shnum * sizeof(Elf64_Shdr));
    if (shdrs == NULL || read_full(fd, shdrs, (size_t)hdr.e_shnum * sizeof(Elf64_Shdr),
                                   (off_t)hdr.e_shoff) != 0) {
        fprintf(stderr, "elf_parser: %s section headers unreadable\n", lib);
        goto out;
    }

    Elf64_Shdr *shstr_hdr = &shdrs[hdr.e_shstrndx];
    if (shstr_hdr->sh_offset > fsize || shstr_hdr->sh_size > fsize - shstr_hdr->sh_offset
            || shstr_hdr->sh_size == 0 || shstr_hdr->sh_size > MAX_SHSTR) {
        fprintf(stderr, "elf_parser: %s shstrtab out of range\n", lib);
        goto out;
    }
    shstr = malloc((size_t)shstr_hdr->sh_size);
    if (shstr == NULL || read_full(fd, shstr, (size_t)shstr_hdr->sh_size,
                                   (off_t)shstr_hdr->sh_offset) != 0) {
        fprintf(stderr, "elf_parser: %s shstrtab unreadable\n", lib);
        goto out;
    }

    uint64_t dynstr_off = 0, dynstr_size = 0;
    uint64_t dynsym_off = 0, dynsym_size = 0;
    for (int i = 0; i < hdr.e_shnum; i++) {
        if (name_eq(shstr, (size_t)shstr_hdr->sh_size, shdrs[i].sh_name, ".dynstr")) {
            dynstr_off = shdrs[i].sh_offset;
            dynstr_size = shdrs[i].sh_size;
        } else if (name_eq(shstr, (size_t)shstr_hdr->sh_size, shdrs[i].sh_name, ".dynsym")) {
            dynsym_off = shdrs[i].sh_offset;
            dynsym_size = shdrs[i].sh_size;
        }
    }

    if (dynstr_off == 0 || dynsym_off == 0 || dynstr_size == 0 || dynsym_size == 0
            || dynstr_off > fsize || dynstr_size > fsize - dynstr_off
            || dynsym_off > fsize || dynsym_size > fsize - dynsym_off
            || dynstr_size > MAX_DYN || dynsym_size > MAX_DYN) {
        fprintf(stderr, "elf_parser: %s .dynstr/.dynsym missing or out of range\n", lib);
        goto out;
    }

    dynstr = malloc((size_t)dynstr_size);
    dynsym = malloc((size_t)dynsym_size);
    if (dynstr == NULL || dynsym == NULL
            || read_full(fd, dynstr, (size_t)dynstr_size, (off_t)dynstr_off) != 0
            || read_full(fd, dynsym, (size_t)dynsym_size, (off_t)dynsym_off) != 0) {
        fprintf(stderr, "elf_parser: %s .dynstr/.dynsym unreadable\n", lib);
        goto out;
    }

    size_t symbols = (size_t)(dynsym_size / sizeof(Elf64_Sym));
    for (size_t i = 0; i < symbols; i++) {
        Elf64_Sym *sym = &((Elf64_Sym *)dynsym)[i];
        if (!name_eq(dynstr, (size_t)dynstr_size, sym->st_name, symname)) {
            continue;
        }
        if (sym->st_value < executable_vaddr) {
            fprintf(stderr, "elf_parser: %s symbol %s outside executable segment\n",
                    lib, symname);
            goto out;
        }
        *hook_target = sym->st_value - executable_vaddr + executable_off;
        break;
    }
    if (*hook_target == 0) {
        fprintf(stderr, "elf_parser: %s symbol %s not found\n", lib, symname);
        goto out;
    }
    if (*hook_target + 4 > fsize) {
        fprintf(stderr, "elf_parser: %s hook target out of range\n", lib);
        goto out;
    }
    if (read_full(fd, first_instruction, sizeof(*first_instruction),
                  (off_t)*hook_target) != 0) {
        fprintf(stderr, "elf_parser: %s first instruction unreadable\n", lib);
        goto out;
    }
    if (*first_instruction == 0xd503233fU || *first_instruction == 0xd503245fU) {
        /* PACIASP or BTI: hook the next instruction. */
        *hook_target += 4UL;
        if (*hook_target + 4 > fsize
                || read_full(fd, first_instruction, sizeof(*first_instruction),
                             (off_t)*hook_target) != 0) {
            fprintf(stderr, "elf_parser: %s next instruction unreadable\n", lib);
            goto out;
        }
    }
    rc = 0;

out:
    free(phdrs);
    free(shdrs);
    free(shstr);
    free(dynstr);
    free(dynsym);
    close(fd);
    return rc;
}
