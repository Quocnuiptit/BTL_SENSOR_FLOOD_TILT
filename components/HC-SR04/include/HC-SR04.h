#ifndef HC_SR04_H
#define HC_SR04_H

#include "driver/gpio.h"
#include <stdint.h> // Thêm thư viện này

#define TRIG_PIN GPIO_NUM_33
#define ECHO_PIN GPIO_NUM_32

void hcsr04_init(void);
float hcsr04_read_distance(void);

// Thêm hàm mới: Đo, in kết quả và delay
void hcsr04_measure_and_print(uint32_t delay_ms);

#endif // HC_SR04_H