#include <jni.h>
#include <stdint.h>
#include <cstring>
#include <cmath>
#include "core_api.h"

static constexpr int TOP_W = 400;
static constexpr int TOP_H = 240;
static constexpr int BOT_W = 320;
static constexpr int BOT_H = 240;
static constexpr uint32_t BATTLE_FLAG_ADDR = 0x08001000u;

static uint32_t g_top[TOP_W * TOP_H];
static uint32_t g_bot[BOT_W * BOT_H];

static int g_frame = 0;
static int g_in_battle = 1;
static int g_menu_state = 0; // 0 = principal, 1 = ataques, 2 = mensaje
static int g_msg_timer = 0;
static int g_enemy_hp = 100;
static int g_player_hp = 100;
static int g_flash_enemy = 0;
static int g_prev_touch = 0;
static const char *g_msg_text = "QUE HACER";

static inline uint32_t rgba(uint8_t r, uint8_t g, uint8_t b, uint8_t a = 255) {
    return (uint32_t)r | ((uint32_t)g << 8) | ((uint32_t)b << 16) | ((uint32_t)a << 24);
}

static void fill_rect(uint32_t *buf, int bw, int bh, int x, int y, int w, int h, uint32_t col) {
    int x0 = x < 0 ? 0 : x;
    int y0 = y < 0 ? 0 : y;
    int x1 = x + w > bw ? bw : x + w;
    int y1 = y + h > bh ? bh : y + h;
    for (int py = y0; py < y1; py++) {
        for (int px = x0; px < x1; px++) {
            buf[py * bw + px] = col;
        }
    }
}

static void draw_border(uint32_t *buf, int bw, int bh, int x, int y, int w, int h, int t, uint32_t col) {
    fill_rect(buf, bw, bh, x, y, w, t, col);
    fill_rect(buf, bw, bh, x, y + h - t, w, t, col);
    fill_rect(buf, bw, bh, x, y, t, h, col);
    fill_rect(buf, bw, bh, x + w - t, y, t, h, col);
}

// Fuente bitmap compacta 5x7 (mayusculas y numeros)
static const uint8_t *glyph_5x7(char c) {
    static const uint8_t G_SP[7] = {0,0,0,0,0,0,0};
    static const uint8_t G_A[7]  = {14,17,17,31,17,17,17};
    static const uint8_t G_B[7]  = {30,17,17,30,17,17,30};
    static const uint8_t G_C[7]  = {14,17,16,16,16,17,14};
    static const uint8_t G_D[7]  = {28,18,17,17,17,18,28};
    static const uint8_t G_E[7]  = {31,16,16,30,16,16,31};
    static const uint8_t G_F[7]  = {31,16,16,30,16,16,16};
    static const uint8_t G_G[7]  = {14,17,16,23,17,17,15};
    static const uint8_t G_H[7]  = {17,17,17,31,17,17,17};
    static const uint8_t G_I[7]  = {14,4,4,4,4,4,14};
    static const uint8_t G_J[7]  = {7,2,2,2,18,18,12};
    static const uint8_t G_K[7]  = {17,18,20,24,20,18,17};
    static const uint8_t G_L[7]  = {16,16,16,16,16,16,31};
    static const uint8_t G_M[7]  = {17,27,21,21,17,17,17};
    static const uint8_t G_N[7]  = {17,25,21,19,17,17,17};
    static const uint8_t G_O[7]  = {14,17,17,17,17,17,14};
    static const uint8_t G_P[7]  = {30,17,17,30,16,16,16};
    static const uint8_t G_Q[7]  = {14,17,17,17,21,18,13};
    static const uint8_t G_R[7]  = {30,17,17,30,20,18,17};
    static const uint8_t G_S[7]  = {15,16,16,14,1,1,30};
    static const uint8_t G_T[7]  = {31,4,4,4,4,4,4};
    static const uint8_t G_U[7]  = {17,17,17,17,17,17,14};
    static const uint8_t G_V[7]  = {17,17,17,17,17,10,4};
    static const uint8_t G_W[7]  = {17,17,17,21,21,27,17};
    static const uint8_t G_X[7]  = {17,17,10,4,10,17,17};
    static const uint8_t G_Y[7]  = {17,17,10,4,4,4,4};
    static const uint8_t G_Z[7]  = {31,1,2,4,8,16,31};
    static const uint8_t G_0[7]  = {14,17,19,21,25,17,14};
    static const uint8_t G_1[7]  = {4,12,4,4,4,4,14};
    static const uint8_t G_2[7]  = {14,17,1,6,8,16,31};
    static const uint8_t G_3[7]  = {30,1,1,14,1,1,30};
    static const uint8_t G_4[7]  = {2,6,10,18,31,2,2};
    static const uint8_t G_5[7]  = {31,16,30,1,1,17,14};
    static const uint8_t G_6[7]  = {14,16,30,17,17,17,14};
    static const uint8_t G_7[7]  = {31,1,2,4,8,8,8};
    static const uint8_t G_8[7]  = {14,17,17,14,17,17,14};
    static const uint8_t G_9[7]  = {14,17,17,15,1,2,12};

    switch (c) {
        case 'A': return G_A; case 'B': return G_B; case 'C': return G_C;
        case 'D': return G_D; case 'E': return G_E; case 'F': return G_F;
        case 'G': return G_G; case 'H': return G_H; case 'I': return G_I;
        case 'J': return G_J; case 'K': return G_K; case 'L': return G_L;
        case 'M': return G_M; case 'N': return G_N; case 'O': return G_O;
        case 'P': return G_P; case 'Q': return G_Q; case 'R': return G_R;
        case 'S': return G_S; case 'T': return G_T; case 'U': return G_U;
        case 'V': return G_V; case 'W': return G_W; case 'X': return G_X;
        case 'Y': return G_Y; case 'Z': return G_Z;
        case '0': return G_0; case '1': return G_1; case '2': return G_2;
        case '3': return G_3; case '4': return G_4; case '5': return G_5;
        case '6': return G_6; case '7': return G_7; case '8': return G_8;
        case '9': return G_9;
        default:  return G_SP;
    }
}

static void draw_text(uint32_t *buf, int bw, int bh, int x, int y, const char *txt, int scale, uint32_t col) {
    int cx = x;
    for (int i = 0; txt[i]; i++) {
        const uint8_t *g = glyph_5x7(txt[i]);
        for (int r = 0; r < 7; r++) {
            for (int c = 0; c < 5; c++) {
                if ((g[r] >> (4 - c)) & 1) {
                    fill_rect(buf, bw, bh, cx + c * scale, y + r * scale, scale, scale, col);
                }
            }
        }
        cx += 6 * scale;
    }
}

static void draw_button(int x, int y, int w, int h, uint32_t bg, uint32_t border, const char *label) {
    fill_rect(g_bot, BOT_W, BOT_H, x, y, w, h, bg);
    draw_border(g_bot, BOT_W, BOT_H, x, y, w, h, 3, border);
    int tw = (int)strlen(label) * 12;
    draw_text(g_bot, BOT_W, BOT_H, x + (w - tw) / 2, y + (h - 14) / 2, label, 2, rgba(255, 255, 255));
}

static void render_top_screen() {
    // Fondo cielo degradado
    for (int y = 0; y < TOP_H; y++) {
        uint32_t col;
        if (y < 140) {
            uint8_t r = (uint8_t)(28 + y / 4);
            uint8_t g = (uint8_t)(55 + y / 2);
            uint8_t b = (uint8_t)(120 + y / 2);
            col = rgba(r, g, b);
        } else {
            uint8_t g = (uint8_t)(95 - (y - 140) / 3);
            col = rgba(34, g, 48);
        }
        for (int x = 0; x < TOP_W; x++) g_top[y * TOP_W + x] = col;
    }

    int bob_enemy = (int)(std::sin(g_frame * 0.08) * 4.0);
    int bob_player = (int)(std::sin(g_frame * 0.1 + 1.5) * 3.0);

    if (g_in_battle) {
        // Plataformas de batalla
        fill_rect(g_top, TOP_W, TOP_H, 230, 118, 128, 22, rgba(64, 155, 92));
        fill_rect(g_top, TOP_W, TOP_H, 240, 114, 108, 10, rgba(95, 190, 115));
        fill_rect(g_top, TOP_W, TOP_H, 25, 188, 155, 28, rgba(58, 145, 86));

        // Rival (estilizado tipo dragon/fuego)
        uint32_t e_col = (g_flash_enemy > 0 && (g_flash_enemy & 2)) ? rgba(255, 255, 255) : rgba(242, 102, 48);
        fill_rect(g_top, TOP_W, TOP_H, 268, 52 + bob_enemy, 52, 62, e_col);
        fill_rect(g_top, TOP_W, TOP_H, 280, 34 + bob_enemy, 28, 22, e_col);
        fill_rect(g_top, TOP_W, TOP_H, 276, 86 + bob_enemy, 36, 22, rgba(252, 220, 130));
        fill_rect(g_top, TOP_W, TOP_H, 284, 42 + bob_enemy, 6, 5, rgba(20, 20, 30));
        fill_rect(g_top, TOP_W, TOP_H, 298, 42 + bob_enemy, 6, 5, rgba(20, 20, 30));

        // Aliado (espalda, azul agua)
        fill_rect(g_top, TOP_W, TOP_H, 68, 120 + bob_player, 68, 72, rgba(46, 168, 235));
        fill_rect(g_top, TOP_W, TOP_H, 84, 104 + bob_player, 40, 28, rgba(72, 192, 250));
        fill_rect(g_top, TOP_W, TOP_H, 54, 146 + bob_player, 20, 24, rgba(35, 132, 196));

        // Barra HP rival
        fill_rect(g_top, TOP_W, TOP_H, 20, 18, 168, 42, rgba(20, 24, 38, 235));
        draw_border(g_top, TOP_W, TOP_H, 20, 18, 168, 42, 2, rgba(230, 235, 250));
        draw_text(g_top, TOP_W, TOP_H, 30, 25, "RIVAL LV50", 1, rgba(255, 255, 255));
        fill_rect(g_top, TOP_W, TOP_H, 30, 42, 144, 10, rgba(50, 56, 75));
        int ehp_w = (g_enemy_hp * 144) / 100;
        uint32_t ehp_col = g_enemy_hp > 50 ? rgba(62, 224, 118) : (g_enemy_hp > 20 ? rgba(248, 205, 58) : rgba(245, 72, 72));
        fill_rect(g_top, TOP_W, TOP_H, 30, 42, ehp_w, 10, ehp_col);

        // Barra HP jugador
        fill_rect(g_top, TOP_W, TOP_H, 212, 86, 168, 42, rgba(20, 24, 38, 235));
        draw_border(g_top, TOP_W, TOP_H, 212, 86, 168, 42, 2, rgba(230, 235, 250));
        draw_text(g_top, TOP_W, TOP_H, 222, 93, "ALIADO LV50", 1, rgba(255, 255, 255));
        fill_rect(g_top, TOP_W, TOP_H, 222, 110, 144, 10, rgba(50, 56, 75));
        int php_w = (g_player_hp * 144) / 100;
        fill_rect(g_top, TOP_W, TOP_H, 222, 110, php_w, 10, rgba(62, 224, 118));
    } else {
        // Modo exploracion simulado
        for (int gx = 0; gx < 10; gx++) {
            fill_rect(g_top, TOP_W, TOP_H, gx * 42, 145, 36, 95, rgba(46, 132, 68));
        }
        fill_rect(g_top, TOP_W, TOP_H, 160, 162 + bob_player, 26, 36, rgba(230, 62, 62));
        fill_rect(g_top, TOP_W, TOP_H, 164, 146 + bob_player, 18, 18, rgba(248, 216, 184));
        fill_rect(g_top, TOP_W, TOP_H, 18, 18, 240, 32, rgba(16, 20, 34, 220));
        draw_border(g_top, TOP_W, TOP_H, 18, 18, 240, 32, 2, rgba(110, 210, 255));
        draw_text(g_top, TOP_W, TOP_H, 28, 27, "EXPLORACION FULLSCREEN", 1, rgba(220, 245, 255));
    }
}

static void render_bot_screen() {
    // Fondo plano oscuro (ideal para probar el recorte chromaCut!)
    const uint32_t bg = rgba(18, 22, 34);
    for (int i = 0; i < BOT_W * BOT_H; i++) g_bot[i] = bg;

    if (!g_in_battle) {
        draw_button(20, 70, 280, 100, rgba(35, 86, 140), rgba(110, 200, 255), "DEX MAPA");
        return;
    }

    if (g_menu_state == 0) {
        draw_button(14, 18, 292, 108, rgba(212, 54, 58), rgba(255, 160, 140), "LUCHAR");
        draw_button(14, 142, 92, 78, rgba(224, 152, 28), rgba(255, 230, 140), "BOLSA");
        draw_button(114, 142, 92, 78, rgba(42, 156, 78), rgba(145, 245, 165), "TEAM");
        draw_button(214, 142, 92, 78, rgba(44, 110, 208), rgba(145, 200, 255), "HUIR");
    } else if (g_menu_state == 1) {
        draw_button(12, 16, 142, 82, rgba(210, 88, 36), rgba(255, 200, 120), "BRASAS");
        draw_button(166, 16, 142, 82, rgba(56, 132, 215), rgba(150, 215, 255), "HIDRO");
        draw_button(12, 110, 142, 82, rgba(215, 178, 24), rgba(255, 240, 130), "RAYO");
        draw_button(166, 110, 142, 82, rgba(135, 145, 160), rgba(235, 240, 245), "PLACAJE");
        draw_button(90, 200, 140, 32, rgba(64, 72, 96), rgba(200, 210, 230), "ATRAS");
    } else {
        draw_button(24, 65, 272, 110, rgba(32, 42, 68), rgba(255, 215, 80), g_msg_text);
    }
}

static void handle_touch(int touching, float tx, float ty) {
    int just_pressed = touching && !g_prev_touch;
    g_prev_touch = touching;
    if (!just_pressed || !g_in_battle) return;

    int x = (int)(tx * BOT_W);
    int y = (int)(ty * BOT_H);

    if (g_menu_state == 0) {
        if (x >= 14 && x <= 306 && y >= 18 && y <= 126) {
            g_menu_state = 1;
        } else if (x >= 14 && x <= 106 && y >= 142 && y <= 220) {
            g_player_hp = 100;
            g_msg_text = "CURADO";
            g_menu_state = 2;
            g_msg_timer = 45;
        } else if (x >= 214 && x <= 306 && y >= 142 && y <= 220) {
            g_in_battle = 0;
        }
    } else if (g_menu_state == 1) {
        if (y >= 200 && y <= 232) {
            g_menu_state = 0;
        } else if (y >= 16 && y <= 192) {
            g_enemy_hp -= 22;
            g_flash_enemy = 18;
            if (g_enemy_hp <= 0) {
                g_enemy_hp = 100;
                g_msg_text = "VICTORIA";
            } else {
                g_msg_text = "GOLPE";
            }
            g_menu_state = 2;
            g_msg_timer = 42;
        }
    }
}

static int demo_read_mem_u32(uint32_t addr, uint32_t *out_val) {
    if (addr == BATTLE_FLAG_ADDR) {
        *out_val = (uint32_t)(g_in_battle ? 1u : 0u);
        return 1;
    }
    return 0;
}

extern "C" {

JNIEXPORT jboolean JNICALL
Java_com_fulldex_launcher_NativeCore_initCore(JNIEnv *, jobject) {
    g_frame = 0;
    g_in_battle = 1;
    g_menu_state = 0;
    g_enemy_hp = 100;
    g_player_hp = 100;
    g_prev_touch = 0;
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_fulldex_launcher_NativeCore_stepFrame(JNIEnv *, jobject, jboolean touching, jfloat tx, jfloat ty) {
    g_frame++;
    if (g_flash_enemy > 0) g_flash_enemy--;
    if (g_msg_timer > 0) {
        g_msg_timer--;
        if (g_msg_timer == 0) g_menu_state = 0;
    }
    handle_touch(touching ? 1 : 0, tx, ty);
    render_top_screen();
    render_bot_screen();
}

JNIEXPORT void JNICALL
Java_com_fulldex_launcher_NativeCore_copyTopRgba(JNIEnv *env, jobject, jobject dst) {
    void *ptr = env->GetDirectBufferAddress(dst);
    if (ptr) std::memcpy(ptr, g_top, sizeof(g_top));
}

JNIEXPORT void JNICALL
Java_com_fulldex_launcher_NativeCore_copyBotRgba(JNIEnv *env, jobject, jobject dst) {
    void *ptr = env->GetDirectBufferAddress(dst);
    if (ptr) std::memcpy(ptr, g_bot, sizeof(g_bot));
}

JNIEXPORT jint JNICALL
Java_com_fulldex_launcher_NativeCore_readBattleFlag(JNIEnv *, jobject) {
    uint32_t val = 0u;
    demo_read_mem_u32(BATTLE_FLAG_ADDR, &val);
    return (jint)val;
}

JNIEXPORT void JNICALL
Java_com_fulldex_launcher_NativeCore_toggleSimulatedBattle(JNIEnv *, jobject) {
    g_in_battle = !g_in_battle;
    g_menu_state = 0;
}

} // extern "C"
