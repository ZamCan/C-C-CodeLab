#include <stdio.h>
int main(void) {
    double points = 500.0;
    const double target = 850.0, factor = 1.2;
    int round = 0;
    while (points <= target) {
        ++round;
        points *= factor;
        printf("Round %d: %.2f\n", round, points);
    }
    return 0;
}
