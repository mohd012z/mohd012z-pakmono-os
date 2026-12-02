/* Bare-metal test for QEMU virt: UART at 0x09000000, RAM at 0x40000000. */
.global _start
.section .text
_start:
    ldr x0, =0x41000000
    ldr x1, =0x123456789abcdef0
    str x1, [x0]
    dsb sy
    ldr x2, [x0]
    cmp x1, x2
    b.ne halt
    ldr x0, =0x09000000
    adr x1, success
loop:
    ldrb w2, [x1], #1
    cbz w2, halt
wait_uart:
    ldr w3, [x0, #0x18]
    tbnz w3, #5, wait_uart
    str w2, [x0]
    b loop
halt:
    wfe
    b halt
success:
    .asciz "PAKMONO_ARM64_RAM_OK\n"
