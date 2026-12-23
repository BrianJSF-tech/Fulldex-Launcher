#pragma once
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef enum {
    SYS_GBA = 0,
    SYS_NDS = 1,
    SYS_3DS = 2
} ConsoleSystem;

typedef struct {
    ConsoleSystem system;
    uint32_t top_w, top_h;
    uint32_t bot_w, bot_h;
    const uint8_t *top_rgba;
    const uint8_t *bot_rgba;
} CoreFrame;

typedef struct {
    uint32_t buttons;
    int touching;
    float touch_x;
    float touch_y;
} CoreInput;

typedef struct {
    const char *title_id;
    int  (*init)(const char *rom_path, const char *save_dir);
    void (*run_frame)(const CoreInput *input, CoreFrame *out_frame);
    int  (*read_mem_u32)(uint32_t guest_addr, uint32_t *out_val);
    void (*shutdown)(void);
} CorePlugin;

#ifdef __cplusplus
}
#endif
