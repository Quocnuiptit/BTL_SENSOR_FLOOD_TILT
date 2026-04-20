/**
 * @file buzzer.c
 * @brief Triển khai điều khiển còi báo động GPIO25 với toggle.
 */

#include "buzzer.h"

#include "driver/gpio.h"
#include "esp_log.h"

static const char *TAG = "BUZZER";
static bool s_buzzer_state = false;  /* false = tắt, true = bật */

/* ══════════════════════════════════════════════════════════════════════ */
/*                           API công khai                              */
/* ══════════════════════════════════════════════════════════════════════ */

void buzzer_init(void)
{
    gpio_config_t io_conf = {
        .pin_bit_mask = (1ULL << BUZZER_GPIO),
        .mode         = GPIO_MODE_OUTPUT,
        .pull_up_en   = GPIO_PULLUP_DISABLE,
        .pull_down_en = GPIO_PULLDOWN_DISABLE,
        .intr_type    = GPIO_INTR_DISABLE,
    };
    gpio_config(&io_conf);

    gpio_set_level(BUZZER_GPIO, 0);
    s_buzzer_state = false;

    ESP_LOGI(TAG, "Buzzer initialized on GPIO%d", BUZZER_GPIO);
}

void buzzer_on(void)
{
    gpio_set_level(BUZZER_GPIO, 1);
    s_buzzer_state = true;
}

void buzzer_off(void)
{
    gpio_set_level(BUZZER_GPIO, 0);
    s_buzzer_state = false;
}

void buzzer_toggle(void)
{
    s_buzzer_state = !s_buzzer_state;
    gpio_set_level(BUZZER_GPIO, s_buzzer_state ? 1 : 0);
}
