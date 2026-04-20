/**
 * @file buzzer.h
 * @brief Module điều khiển còi báo động (Buzzer) trên GPIO25.
 *
 * Hỗ trợ toggle GPIO ngắt quãng theo nhịp để cảnh báo thiên tai.
 */

#ifndef BUZZER_H
#define BUZZER_H

#include <stdbool.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

/* ── Cấu hình chân GPIO ─────────────────────────────────────────────── */
#define BUZZER_GPIO  25

/* ── API ─────────────────────────────────────────────────────────────── */

/**
 * @brief Khởi tạo GPIO cho buzzer (output, mặc định tắt).
 */
void buzzer_init(void);

/**
 * @brief Bật còi.
 */
void buzzer_on(void);

/**
 * @brief Tắt còi.
 */
void buzzer_off(void);

/**
 * @brief Toggle trạng thái còi (bật↔tắt).
 *        Gọi liên tục trong vòng lặp task để tạo nhịp ngắt quãng.
 */
void buzzer_toggle(void);

#ifdef __cplusplus
}
#endif

#endif /* BUZZER_H */
