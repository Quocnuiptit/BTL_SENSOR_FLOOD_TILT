#include "sensors.h"

#include "driver/adc.h"
#include "driver/gpio.h"
#include "esp_log.h"
#include "freertos/FreeRTOS.h"
#include "freertos/timers.h"
#include "nvs.h"

static const char *TAG = "SENSORS";
static const char *NVS_NAMESPACE = "sensor_cfg";
static const char *NVS_KEY_WARNING = "warn_th";
static const char *NVS_KEY_FLOOD = "flood_th";

typedef struct {
    gpio_num_t gpio;
    uint8_t low_count;
    bool shaking;
} tilt_state_t;

static tilt_state_t s_tilt[3];
static TimerHandle_t s_scan_timer = NULL;
static volatile int s_warning_threshold = WATER_WARN_THRESHOLD_DEFAULT;
static volatile int s_flood_threshold = WATER_FLOOD_THRESHOLD_DEFAULT;

static int sanitize_warning_threshold(int value)
{
    return (value < 0) ? 0 : value;
}

static int sanitize_flood_threshold(int value, int warning_threshold)
{
    return (value <= warning_threshold) ? (warning_threshold + 1) : value;
}

static void log_thresholds(const char *prefix)
{
    ESP_LOGI(TAG, "%s warning=%d flood=%d",
             prefix,
             s_warning_threshold,
             s_flood_threshold);
}

static void tilt_scan_callback(TimerHandle_t xTimer)
{
    (void)xTimer;

    for (int i = 0; i < 3; i++) {
        int level = gpio_get_level(s_tilt[i].gpio);

        if (level == 0) {
            if (s_tilt[i].low_count < TILT_CONFIRM_COUNT) {
                s_tilt[i].low_count++;
            }
            if (s_tilt[i].low_count >= TILT_CONFIRM_COUNT) {
                s_tilt[i].shaking = true;
            }
        } else {
            s_tilt[i].low_count = 0;
            s_tilt[i].shaking = false;
        }
    }
}

void sensors_init(void)
{
    const gpio_num_t tilt_pins[] = {
        TILT_SENSOR_1_GPIO,
        TILT_SENSOR_2_GPIO,
        TILT_SENSOR_3_GPIO,
    };

    gpio_config_t io_conf = {
        .mode = GPIO_MODE_INPUT,
        .pull_up_en = GPIO_PULLUP_ENABLE,
        .pull_down_en = GPIO_PULLDOWN_DISABLE,
        .intr_type = GPIO_INTR_DISABLE,
        .pin_bit_mask = 0,
    };

    for (int i = 0; i < 3; i++) {
        io_conf.pin_bit_mask = (1ULL << tilt_pins[i]);
        gpio_config(&io_conf);

        s_tilt[i].gpio = tilt_pins[i];
        s_tilt[i].low_count = 0;
        s_tilt[i].shaking = false;
    }

    adc1_config_width(ADC_WIDTH_BIT_12);
    adc1_config_channel_atten(ADC1_CHANNEL_6, ADC_ATTEN_DB_11);

    s_scan_timer = xTimerCreate(
        "tilt_scan",
        pdMS_TO_TICKS(TILT_SCAN_PERIOD_MS),
        pdTRUE,
        NULL,
        tilt_scan_callback);

    if (s_scan_timer != NULL) {
        xTimerStart(s_scan_timer, 0);
    } else {
        ESP_LOGE(TAG, "Failed to create tilt scan timer");
    }

    log_thresholds("Default thresholds");
}

void sensors_load_thresholds(void)
{
    nvs_handle_t nvs_handle;
    esp_err_t err = nvs_open(NVS_NAMESPACE, NVS_READONLY, &nvs_handle);
    if (err != ESP_OK) {
        ESP_LOGW(TAG, "No saved thresholds in NVS yet (%s)", esp_err_to_name(err));
        log_thresholds("Using runtime thresholds");
        return;
    }

    int32_t warning_threshold = s_warning_threshold;
    int32_t flood_threshold = s_flood_threshold;

    err = nvs_get_i32(nvs_handle, NVS_KEY_WARNING, &warning_threshold);
    if (err != ESP_OK && err != ESP_ERR_NVS_NOT_FOUND) {
        ESP_LOGW(TAG, "Failed to read warning threshold: %s", esp_err_to_name(err));
    }

    err = nvs_get_i32(nvs_handle, NVS_KEY_FLOOD, &flood_threshold);
    if (err != ESP_OK && err != ESP_ERR_NVS_NOT_FOUND) {
        ESP_LOGW(TAG, "Failed to read flood threshold: %s", esp_err_to_name(err));
    }

    nvs_close(nvs_handle);
    sensors_update_thresholds((int)warning_threshold, (int)flood_threshold, false);
    log_thresholds("Loaded thresholds from NVS");
}

bool sensors_update_thresholds(int warning_threshold, int flood_threshold, bool save_to_nvs)
{
    nvs_handle_t nvs_handle;
    esp_err_t err;

    warning_threshold = sanitize_warning_threshold(warning_threshold);
    flood_threshold = sanitize_flood_threshold(flood_threshold, warning_threshold);

    s_warning_threshold = warning_threshold;
    s_flood_threshold = flood_threshold;
    log_thresholds("Applied thresholds");

    if (!save_to_nvs) {
        return true;
    }

    err = nvs_open(NVS_NAMESPACE, NVS_READWRITE, &nvs_handle);
    if (err != ESP_OK) {
        ESP_LOGE(TAG, "Failed to open NVS for thresholds: %s", esp_err_to_name(err));
        return false;
    }

    err = nvs_set_i32(nvs_handle, NVS_KEY_WARNING, warning_threshold);
    if (err == ESP_OK) {
        err = nvs_set_i32(nvs_handle, NVS_KEY_FLOOD, flood_threshold);
    }
    if (err == ESP_OK) {
        err = nvs_commit(nvs_handle);
    }

    nvs_close(nvs_handle);

    if (err != ESP_OK) {
        ESP_LOGE(TAG, "Failed to persist thresholds: %s", esp_err_to_name(err));
        return false;
    }

    ESP_LOGI(TAG, "Thresholds saved to NVS");
    return true;
}

int sensors_get_warning_threshold(void)
{
    return s_warning_threshold;
}

int sensors_get_flood_threshold(void)
{
    return s_flood_threshold;
}

bool check_earthquake_status(void)
{
    int active_count = 0;

    for (int i = 0; i < 3; i++) {
        if (s_tilt[i].shaking) {
            active_count++;
        }
    }

    if (active_count >= EARTHQUAKE_MIN_SENSORS) {
        ESP_LOGW(TAG, "EARTHQUAKE detected! (%d/3 sensors shaking)", active_count);
        return true;
    }

    return false;
}

int read_water_level(void)
{
    int32_t sum = 0;

    for (int i = 0; i < ADC_OVERSAMPLE_COUNT; i++) {
        sum += adc1_get_raw(ADC1_CHANNEL_6);
    }

    int avg = (int)(sum / ADC_OVERSAMPLE_COUNT);

    if (avg > s_warning_threshold) {
        ESP_LOGW(TAG, "HIGH WATER LEVEL: %d (warning threshold: %d)", avg, s_warning_threshold);
    }

    return avg;
}
