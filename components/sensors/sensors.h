#ifndef SENSORS_H
#define SENSORS_H

#include <stdbool.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

#define TILT_SENSOR_1_GPIO  12
#define TILT_SENSOR_2_GPIO  14
#define TILT_SENSOR_3_GPIO  27
#define WATER_SENSOR_GPIO   34

#define TILT_SCAN_PERIOD_MS          50
#define TILT_CONFIRM_COUNT           4
#define ADC_OVERSAMPLE_COUNT         10
#define WATER_WARN_THRESHOLD_DEFAULT 2000
#define WATER_FLOOD_THRESHOLD_DEFAULT 2500
#define EARTHQUAKE_MIN_SENSORS       2

void sensors_init(void);
void sensors_load_thresholds(void);
bool sensors_update_thresholds(int warning_threshold, int flood_threshold, bool save_to_nvs);
int sensors_get_warning_threshold(void);
int sensors_get_flood_threshold(void);
bool check_earthquake_status(void);
int read_water_level(void);

#ifdef __cplusplus
}
#endif

#endif
